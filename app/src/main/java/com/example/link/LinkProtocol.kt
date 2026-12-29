package com.example.link

import java.nio.charset.StandardCharsets

/**
 * Zero-dependency, pure-Kotlin wire protocol for Phone ↔ Tablet text & key delivery.
 *
 * Every text payload is Base64URL-encoded UTF-8 on a single newline-terminated line, so
 * symbols (#, @, $, %, &, *, +, (, ), !, ", ', :, ;, /, ?, =, _, ~, <, >, [, ], {, }, \, |),
 * newlines, quotes, and emojis are transmitted verbatim with ZERO Shift modifiers.
 */
object LinkProtocol {

    const val APP_UUID_STRING = "8e3b7a10-4f2d-4c8e-9b11-6a5c7e8d9f01"
    const val DEFAULT_TCP_PORT = 48621
    const val MAX_LINE_LENGTH = 65_536

    sealed class Message {
        data class Text(val seq: Long, val text: String) : Message()
        data class Key(val seq: Long, val action: RemoteKeyAction) : Message()
        data class Edit(val seq: Long, val action: RemoteEditAction) : Message()
        data class Hello(val deviceName: String, val role: String) : Message()
        data class Ack(val seq: Long) : Message()
        data class Ping(val ts: Long) : Message()
        data class Pong(val ts: Long) : Message()
    }

    fun encode(msg: Message): String {
        return when (msg) {
            is Message.Text -> "TXT:${msg.seq}:${base64UrlEncode(msg.text.toByteArray(StandardCharsets.UTF_8))}"
            is Message.Key -> "KEY:${msg.seq}:${msg.action.name}"
            is Message.Edit -> "EDIT:${msg.seq}:${msg.action.name}"
            is Message.Hello -> "HELLO:${base64UrlEncode(msg.deviceName.toByteArray(StandardCharsets.UTF_8))}:${msg.role}"
            is Message.Ack -> "ACK:${msg.seq}"
            is Message.Ping -> "PING:${msg.ts}"
            is Message.Pong -> "PONG:${msg.ts}"
        }
    }

    fun decode(rawLine: String): Message? {
        if (rawLine.isEmpty() || rawLine.length > MAX_LINE_LENGTH) return null
        val line = rawLine.trimEnd('\r', '\n')
        if (line.isEmpty()) return null

        val parts = line.split(':', limit = 3)
        val cmd = parts[0]
        return try {
            when (cmd) {
                "TXT" -> {
                    if (parts.size < 3) return null
                    val seq = parts[1].toLongOrNull() ?: return null
                    val bytes = base64UrlDecode(parts[2]) ?: return null
                    Message.Text(seq, String(bytes, StandardCharsets.UTF_8))
                }

                "KEY" -> {
                    if (parts.size < 3) return null
                    val seq = parts[1].toLongOrNull() ?: return null
                    val action = RemoteKeyAction.entries.firstOrNull { it.name == parts[2] } ?: return null
                    Message.Key(seq, action)
                }

                "EDIT" -> {
                    if (parts.size < 3) return null
                    val seq = parts[1].toLongOrNull() ?: return null
                    val action = RemoteEditAction.entries.firstOrNull { it.name == parts[2] } ?: return null
                    Message.Edit(seq, action)
                }

                "HELLO" -> {
                    if (parts.size < 3) return null
                    val nameBytes = base64UrlDecode(parts[1]) ?: return null
                    val role = parts[2]
                    Message.Hello(String(nameBytes, StandardCharsets.UTF_8), role)
                }

                "ACK" -> {
                    if (parts.size < 2) return null
                    val seq = parts[1].toLongOrNull() ?: return null
                    Message.Ack(seq)
                }

                "PING" -> {
                    if (parts.size < 2) return null
                    val ts = parts[1].toLongOrNull() ?: return null
                    Message.Ping(ts)
                }

                "PONG" -> {
                    if (parts.size < 2) return null
                    val ts = parts[1].toLongOrNull() ?: return null
                    Message.Pong(ts)
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val B64_DECODE_TABLE: IntArray = IntArray(128) { -1 }.apply {
        for (i in B64_ALPHABET.indices) {
            this[B64_ALPHABET[i].code] = i
        }
        // Accept standard '+'/'/' aliases safely just in case
        this['+'.code] = 62
        this['/'.code] = 63
    }

    fun base64UrlEncode(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val out = StringBuilder((input.size * 4 + 2) / 3)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(B64_ALPHABET[(triple shr 18) and 0x3F])
            out.append(B64_ALPHABET[(triple shr 12) and 0x3F])
            if (hasB1) out.append(B64_ALPHABET[(triple shr 6) and 0x3F])
            if (hasB2) out.append(B64_ALPHABET[triple and 0x3F])
            i += 3
        }
        return out.toString()
    }

    fun base64UrlDecode(input: String): ByteArray? {
        if (input.isEmpty()) return ByteArray(0)
        val cleaned = input.trimEnd('=')
        if (cleaned.length % 4 == 1) return null

        val outLen = (cleaned.length * 3) / 4
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0

        while (i < cleaned.length) {
            val c0 = decodeChar(cleaned[i]) ?: return null
            val c1 = if (i + 1 < cleaned.length) decodeChar(cleaned[i + 1]) ?: return null else return null
            val hasC2 = i + 2 < cleaned.length
            val hasC3 = i + 3 < cleaned.length
            val c2 = if (hasC2) decodeChar(cleaned[i + 2]) ?: return null else 0
            val c3 = if (hasC3) decodeChar(cleaned[i + 3]) ?: return null else 0

            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out[outIdx++] = ((triple shr 16) and 0xFF).toByte()
            if (hasC2 && outIdx < outLen) {
                out[outIdx++] = ((triple shr 8) and 0xFF).toByte()
            }
            if (hasC3 && outIdx < outLen) {
                out[outIdx++] = (triple and 0xFF).toByte()
            }
            i += 4
        }
        return out
    }

    private fun decodeChar(ch: Char): Int? {
        val code = ch.code
        if (code >= B64_DECODE_TABLE.size) return null
        val v = B64_DECODE_TABLE[code]
        return if (v >= 0) v else null
    }
}
