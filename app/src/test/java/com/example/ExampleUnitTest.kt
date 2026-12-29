package com.example

import com.example.bluetooth.HidDescriptorProfile
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.HidReportProtocol
import com.example.bluetooth.KeyDef
import com.example.bluetooth.KeyboardPlatform
import com.example.bluetooth.KeyboardScale
import com.example.bluetooth.ShiftReportMode
import com.example.link.KeyEventMapper
import com.example.link.LinkProtocol
import com.example.link.RemoteEditAction
import com.example.link.RemoteKeyAction
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testHidKeycodeMapping_alphabets() {
        val lowerA = HidKeyCodes.charToHid('a')
        assertNotNull(lowerA)
        assertEquals(HidKeyCodes.MOD_NONE, lowerA?.first)
        assertEquals(HidKeyCodes.KEY_A, lowerA?.second)

        val upperA = HidKeyCodes.charToHid('A')
        assertNotNull(upperA)
        assertEquals(HidKeyCodes.MOD_LEFT_SHIFT, upperA?.first)
        assertEquals(HidKeyCodes.KEY_A, upperA?.second)

        val lowerZ = HidKeyCodes.charToHid('z')
        assertNotNull(lowerZ)
        assertEquals(HidKeyCodes.KEY_Z, lowerZ?.second)
    }

    @Test
    fun testHidKeycodeMapping_specialChars() {
        val exclamation = HidKeyCodes.charToHid('!')
        assertNotNull(exclamation)
        assertEquals(HidKeyCodes.MOD_LEFT_SHIFT, exclamation?.first)
        assertEquals(HidKeyCodes.KEY_1, exclamation?.second)

        val hash = HidKeyCodes.charToHid('#')
        assertNotNull(hash)
        assertEquals(HidKeyCodes.MOD_LEFT_SHIFT, hash?.first)
        assertEquals(HidKeyCodes.KEY_3, hash?.second)

        val space = HidKeyCodes.charToHid(' ')
        assertNotNull(space)
        assertEquals(HidKeyCodes.KEY_SPACE, space?.second)

        val enter = HidKeyCodes.charToHid('\n')
        assertNotNull(enter)
        assertEquals(HidKeyCodes.KEY_ENTER, enter?.second)
    }

    @Test
    fun testKeyboardScaleMultipliers() {
        assertEquals(0.70f, KeyboardScale.ULTRA.multiplier, 0.01f)
        assertEquals(0.85f, KeyboardScale.COMPACT.multiplier, 0.01f)
        assertEquals(1.00f, KeyboardScale.BALANCED.multiplier, 0.01f)
        assertEquals(1.40f, KeyboardScale.LARGE.multiplier, 0.01f)
        assertEquals(1.80f, KeyboardScale.MAX.multiplier, 0.01f)
    }

    @Test
    fun testKeyboardPlatforms() {
        val platforms = KeyboardPlatform.entries
        assertTrue(platforms.contains(KeyboardPlatform.WINDOWS))
        assertTrue(platforms.contains(KeyboardPlatform.ANDROID))
    }

    @Test
    fun testAllShiftedSymbols_combinedMode_atomicTwoFrames() {
        val shiftedSymbols = listOf('@', '#', '$', '%', '&', '*', '+', '(', ')', '!', '"', ':', '?', '_', '~', '<', '>', '{', '}')
        shiftedSymbols.forEach { symbol ->
            val (mod, keyCode) = HidKeyCodes.charToHid(symbol)!!
            assertEquals("Expected Shift modifier for $symbol", HidKeyCodes.MOD_LEFT_SHIFT, mod)

            val seq = HidReportProtocol.buildKeyTapSequence(keyCode, mod, ShiftReportMode.COMBINED)
            assertEquals("Combined $symbol should emit 2 frames", 2, seq.size)
            assertArrayEquals(byteArrayOf(mod, 0, keyCode, 0, 0, 0, 0, 0), seq[0].payload)
            assertArrayEquals(byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0), seq[1].payload)
        }
    }

    @Test
    fun testAllShiftedSymbols_splitMode_modifierFirstAndLast() {
        val shiftedSymbols = listOf('@', '#', '$', '%', '&', '*', '+', '(', ')', '!', '"', ':', '?', '_', '~', '<', '>', '{', '}')
        shiftedSymbols.forEach { symbol ->
            val (mod, keyCode) = HidKeyCodes.charToHid(symbol)!!
            val seq = HidReportProtocol.buildKeyTapSequence(keyCode, mod, ShiftReportMode.SPLIT_MOD)
            assertEquals("Split $symbol should emit 4 frames", 4, seq.size)
            assertArrayEquals(byteArrayOf(mod, 0, 0, 0, 0, 0, 0, 0), seq[0].payload)
            assertArrayEquals(byteArrayOf(mod, 0, keyCode, 0, 0, 0, 0, 0), seq[1].payload)
            assertArrayEquals(byteArrayOf(mod, 0, 0, 0, 0, 0, 0, 0), seq[2].payload)
            assertArrayEquals(byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0), seq[3].payload)
        }
    }

    @Test
    fun testAllShiftedSymbols_keyArrayMode_uses0xE1AndZeroByte0() {
        val shiftedSymbols = listOf('@', '#', '$', '%', '&', '*', '+', '(', ')', '!', '"', ':', '?', '_', '~', '<', '>', '{', '}')
        shiftedSymbols.forEach { symbol ->
            val (mod, keyCode) = HidKeyCodes.charToHid(symbol)!!
            val seq = HidReportProtocol.buildKeyTapSequence(keyCode, mod, ShiftReportMode.KEY_ARRAY)
            assertEquals("KeyArray $symbol should emit 4 frames", 4, seq.size)
            assertArrayEquals(byteArrayOf(0, 0, HidReportProtocol.USAGE_LEFT_SHIFT, 0, 0, 0, 0, 0), seq[0].payload)
            assertArrayEquals(byteArrayOf(0, 0, HidReportProtocol.USAGE_LEFT_SHIFT, keyCode, 0, 0, 0, 0), seq[1].payload)
            assertArrayEquals(byteArrayOf(0, 0, HidReportProtocol.USAGE_LEFT_SHIFT, 0, 0, 0, 0, 0), seq[2].payload)
            assertArrayEquals(byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0), seq[3].payload)
        }
    }

    @Test
    fun testHashHashThreeThree_noShiftBleedAcrossAllModes() {
        val keys = listOf(
            HidKeyCodes.MOD_LEFT_SHIFT to HidKeyCodes.KEY_3,
            HidKeyCodes.MOD_LEFT_SHIFT to HidKeyCodes.KEY_3,
            HidKeyCodes.MOD_NONE to HidKeyCodes.KEY_3,
            HidKeyCodes.MOD_NONE to HidKeyCodes.KEY_3
        )
        for (mode in ShiftReportMode.entries) {
            val allFrames = keys.flatMap { (mod, code) ->
                HidReportProtocol.buildKeyTapSequence(code, mod, mode).map { it.payload }
            }
            // Every tap must end on a completely zeroed release report
            val releaseIndexes = keys.indices.map { idx ->
                if (idx == 0 || idx == 1) {
                    if (mode == ShiftReportMode.COMBINED) (idx + 1) * 2 - 1 else (idx + 1) * 4 - 1
                } else {
                    val shiftFrames = if (mode == ShiftReportMode.COMBINED) 4 else 8
                    shiftFrames + (idx - 2 + 1) * 2 - 1
                }
            }
            releaseIndexes.forEach { rIdx ->
                assertArrayEquals("Mode $mode frame $rIdx must clear all bits", ByteArray(8), allFrames[rIdx])
            }
            // Final two key-presses ('3', '3') must have zero Shift in byte 0 and no 0xE1 in key slots
            val lastFour = allFrames.takeLast(4)
            assertArrayEquals(byteArrayOf(0, 0, HidKeyCodes.KEY_3, 0, 0, 0, 0, 0), lastFour[0])
            assertArrayEquals(ByteArray(8), lastFour[1])
            assertArrayEquals(byteArrayOf(0, 0, HidKeyCodes.KEY_3, 0, 0, 0, 0, 0), lastFour[2])
            assertArrayEquals(ByteArray(8), lastFour[3])
        }
    }

    @Test
    fun testBootMode_forcesByte0EvenIfKeyArraySelected() {
        val seq = HidReportProtocol.buildKeyTapSequence(
            keyCode = HidKeyCodes.KEY_3,
            modifiers = HidKeyCodes.MOD_LEFT_SHIFT,
            mode = ShiftReportMode.KEY_ARRAY,
            isBootMode = true
        )
        assertEquals(2, seq.size)
        assertArrayEquals(byteArrayOf(HidKeyCodes.MOD_LEFT_SHIFT, 0, HidKeyCodes.KEY_3, 0, 0, 0, 0, 0), seq[0].payload)
        assertArrayEquals(ByteArray(8), seq[1].payload)
    }

    @Test
    fun testHidDescriptors_usbHid111CompliantPaddingAndMaxUsage() {
        for ((name, desc) in listOf(
            "COMBO" to HidReportProtocol.COMBO_DESCRIPTOR,
            "KEYBOARD_ONLY" to HidReportProtocol.KEYBOARD_ONLY_DESCRIPTOR
        )) {
            assertTrue("$name descriptor must contain 0x81,0x03 (Cnst,Var,Abs)", containsSubsequence(desc, byteArrayOf(0x81.toByte(), 0x03)))
            assertTrue("$name descriptor must contain 0x91,0x03 (Output Cnst,Var,Abs)", containsSubsequence(desc, byteArrayOf(0x91.toByte(), 0x03)))
            assertFalse("$name descriptor must NOT contain 0x81,0x01", containsSubsequence(desc, byteArrayOf(0x81.toByte(), 0x01)))
            assertFalse("$name descriptor must NOT contain 0x91,0x01", containsSubsequence(desc, byteArrayOf(0x91.toByte(), 0x01)))
            assertTrue("$name descriptor must allow 16-bit LOGICAL_MAXIMUM (255)", containsSubsequence(desc, byteArrayOf(0x26, 0xFF.toByte(), 0x00)))
            assertTrue("$name descriptor must allow 16-bit USAGE_MAXIMUM (255)", containsSubsequence(desc, byteArrayOf(0x2A, 0xFF.toByte(), 0x00)))
        }

        // Verify Report ID resolution
        assertEquals(0, HidReportProtocol.keyboardReportId(HidDescriptorProfile.KEYBOARD_ONLY, false))
        assertEquals(0, HidReportProtocol.keyboardReportId(HidDescriptorProfile.COMBO, true))
        assertEquals(1, HidReportProtocol.keyboardReportId(HidDescriptorProfile.COMBO, false))
    }

    @Test
    fun testUnshiftedSymbolReportSequence_twoFrames() {
        val unshifted = listOf('1', '2', '0', '-', '\'', ';', '/', '=', '[', ']', '\\')
        unshifted.forEach { ch ->
            val (mod, keyCode) = HidKeyCodes.charToHid(ch)!!
            assertEquals("Expected no modifier for $ch", HidKeyCodes.MOD_NONE, mod)

            val seq = HidReportProtocol.buildKeyTapSequence(keyCode, mod, ShiftReportMode.COMBINED)
            assertEquals("Unshifted $ch should emit 2 frames", 2, seq.size)
            assertArrayEquals(byteArrayOf(0, 0, keyCode, 0, 0, 0, 0, 0), seq[0].payload)
            assertArrayEquals(ByteArray(8), seq[1].payload)
        }
    }

    @Test
    fun testBase64UrlRoundTrip_edgeLengthsAndUtf8() {
        val samples = listOf(
            ByteArray(0),
            byteArrayOf(0x01),
            byteArrayOf(0x01, 0x02),
            byteArrayOf(0x01, 0x02, 0x03),
            byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0xFD.toByte(), 0xFC.toByte()),
            "@#\$%&*-+()!\"':;/?=_~<>[]{}\\|`^".toByteArray(Charsets.UTF_8),
            "Hello 世界 🚀✨##33".toByteArray(Charsets.UTF_8)
        )
        for (raw in samples) {
            val encoded = LinkProtocol.base64UrlEncode(raw)
            assertFalse("Base64URL must not contain '=' padding", encoded.contains('='))
            assertFalse("Base64URL must not contain '+'", encoded.contains('+'))
            assertFalse("Base64URL must not contain '/'", encoded.contains('/'))
            val decoded = LinkProtocol.base64UrlDecode(encoded)
            assertNotNull("Decode failed for '$encoded'", decoded)
            assertArrayEquals(raw, decoded)
        }
        assertNull(LinkProtocol.base64UrlDecode("a")) // length % 4 == 1 invalid
        assertNull(LinkProtocol.base64UrlDecode("ab!d")) // invalid char
    }

    @Test
    fun testLinkProtocol_allMessagesAndSymbolsRoundTrip() {
        val messages = listOf(
            LinkProtocol.Message.Text(1L, "##33"),
            LinkProtocol.Message.Text(2L, "@#\$%&*-+()!\"':;/?=_~<>[]{}\\|"),
            LinkProtocol.Message.Text(3L, "Line 1\nLine 2\r\nLine 3\t🚀"),
            LinkProtocol.Message.Text(4L, ""),
            LinkProtocol.Message.Key(5L, RemoteKeyAction.BACKSPACE),
            LinkProtocol.Message.Key(6L, RemoteKeyAction.ENTER),
            LinkProtocol.Message.Edit(7L, RemoteEditAction.PASTE),
            LinkProtocol.Message.Hello("Galaxy Tab S9:Ultra", "TABLET_RECEIVER"),
            LinkProtocol.Message.Ack(42L),
            LinkProtocol.Message.Ping(123456789L),
            LinkProtocol.Message.Pong(123456790L)
        )
        for (msg in messages) {
            val wire = LinkProtocol.encode(msg)
            assertFalse("Wire frame must be single-line", wire.contains('\n'))
            val decoded = LinkProtocol.decode(wire)
            assertEquals("Round-trip mismatch for $wire", msg, decoded)
            // Also accept trailing CRLF
            assertEquals(msg, LinkProtocol.decode("$wire\r\n"))
        }
    }

    @Test
    fun testLinkProtocol_malformedAndOversizedRejected() {
        assertNull(LinkProtocol.decode(""))
        assertNull(LinkProtocol.decode("\r\n"))
        assertNull(LinkProtocol.decode("UNKNOWN:1:abc"))
        assertNull(LinkProtocol.decode("TXT:notanumber:aGVsbG8"))
        assertNull(LinkProtocol.decode("TXT:1"))
        assertNull(LinkProtocol.decode("TXT:1:bad!base64"))
        assertNull(LinkProtocol.decode("KEY:1:NONEXISTENT_KEY"))
        assertNull(LinkProtocol.decode("EDIT:1:NONEXISTENT_EDIT"))
        assertNull(LinkProtocol.decode("ACK:bad"))
        assertNull(LinkProtocol.decode("PING"))
        assertNull(LinkProtocol.decode("TXT:1:" + "A".repeat(LinkProtocol.MAX_LINE_LENGTH + 1)))
    }

    @Test
    fun testKeyEventMapper_hashHashThreeThree_andAndroidSymbols() {
        val hashKey = KeyDef(label = "#", keyCode = HidKeyCodes.KEY_3)
        val threeKey = KeyDef(label = "3", keyCode = HidKeyCodes.KEY_3)

        val sequence = listOf(
            KeyEventMapper.mapKey(hashKey, HidKeyCodes.MOD_NONE, false),
            KeyEventMapper.mapKey(hashKey, HidKeyCodes.MOD_NONE, false),
            KeyEventMapper.mapKey(threeKey, HidKeyCodes.MOD_NONE, false),
            KeyEventMapper.mapKey(threeKey, HidKeyCodes.MOD_NONE, false)
        )
        val typed = sequence.joinToString("") { (it as KeyEventMapper.Command.Text).value }
        assertEquals("##33", typed)

        // Android ?123 symbols always emit their exact label regardless of Shift state
        val symbols = "@#\$%&*-+()!\"':;/?=_~<>[]{}\\|"
        for (ch in symbols) {
            val keyDef = KeyDef(label = ch.toString(), keyCode = HidKeyCodes.KEY_3)
            assertEquals(
                KeyEventMapper.Command.Text(ch.toString()),
                KeyEventMapper.mapKey(keyDef, HidKeyCodes.MOD_NONE, false)
            )
            assertEquals(
                KeyEventMapper.Command.Text(ch.toString()),
                KeyEventMapper.mapKey(keyDef, HidKeyCodes.MOD_LEFT_SHIFT, false)
            )
        }
    }

    @Test
    fun testKeyEventMapper_windowsDualLegendLettersCtrlAndNav() {
        // Windows dual-legend key "3" / "#"
        val win3 = KeyDef(label = "3", secondaryLabel = "#", keyCode = HidKeyCodes.KEY_3)
        assertEquals(KeyEventMapper.Command.Text("3"), KeyEventMapper.mapKey(win3, HidKeyCodes.MOD_NONE, false))
        assertEquals(KeyEventMapper.Command.Text("#"), KeyEventMapper.mapKey(win3, HidKeyCodes.MOD_LEFT_SHIFT, false))

        // Letters respect Shift XOR CapsLock
        val keyA = KeyDef(label = "a", keyCode = HidKeyCodes.KEY_A)
        assertEquals(KeyEventMapper.Command.Text("a"), KeyEventMapper.mapKey(keyA, HidKeyCodes.MOD_NONE, false))
        assertEquals(KeyEventMapper.Command.Text("A"), KeyEventMapper.mapKey(keyA, HidKeyCodes.MOD_LEFT_SHIFT, false))
        assertEquals(KeyEventMapper.Command.Text("A"), KeyEventMapper.mapKey(keyA, HidKeyCodes.MOD_NONE, true))
        assertEquals(KeyEventMapper.Command.Text("a"), KeyEventMapper.mapKey(keyA, HidKeyCodes.MOD_LEFT_SHIFT, true))

        // Ctrl edit shortcuts
        val ctrl = HidKeyCodes.MOD_LEFT_CTRL
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.COPY), KeyEventMapper.mapKey(KeyDef("C", keyCode = HidKeyCodes.KEY_C), ctrl, false))
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.PASTE), KeyEventMapper.mapKey(KeyDef("V", keyCode = HidKeyCodes.KEY_V), ctrl, false))
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.CUT), KeyEventMapper.mapKey(KeyDef("X", keyCode = HidKeyCodes.KEY_X), ctrl, false))
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.SELECT_ALL), KeyEventMapper.mapKey(KeyDef("A", keyCode = HidKeyCodes.KEY_A), ctrl, false))
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.UNDO), KeyEventMapper.mapKey(KeyDef("Z", keyCode = HidKeyCodes.KEY_Z), ctrl, false))
        assertEquals(
            KeyEventMapper.Command.Edit(RemoteEditAction.REDO),
            KeyEventMapper.mapKey(KeyDef("Z", keyCode = HidKeyCodes.KEY_Z), (ctrl.toInt() or HidKeyCodes.MOD_LEFT_SHIFT.toInt()).toByte(), false)
        )
        assertEquals(KeyEventMapper.Command.Edit(RemoteEditAction.REDO), KeyEventMapper.mapKey(KeyDef("Y", keyCode = HidKeyCodes.KEY_Y), ctrl, false))

        // Navigation, editing, space, and keypad operators
        assertEquals(KeyEventMapper.Command.Key(RemoteKeyAction.BACKSPACE), KeyEventMapper.mapKey(KeyDef("⌫", keyCode = HidKeyCodes.KEY_BACKSPACE), 0, false))
        assertEquals(KeyEventMapper.Command.Key(RemoteKeyAction.ENTER), KeyEventMapper.mapKey(KeyDef("↵", keyCode = HidKeyCodes.KEY_ENTER), 0, false))
        assertEquals(KeyEventMapper.Command.Key(RemoteKeyAction.LEFT), KeyEventMapper.mapKey(KeyDef("←", keyCode = HidKeyCodes.KEY_LEFT_ARROW), 0, false))
        assertEquals(KeyEventMapper.Command.Text(" "), KeyEventMapper.mapKey(KeyDef("Space", keyCode = HidKeyCodes.KEY_SPACE), 0, false))
        assertEquals(KeyEventMapper.Command.Text("*"), KeyEventMapper.mapKey(KeyDef("*", keyCode = HidKeyCodes.KEYPAD_ASTERISK), HidKeyCodes.MOD_LEFT_SHIFT, false))
        assertEquals(KeyEventMapper.Command.Text("+"), KeyEventMapper.mapKey(KeyDef("+", keyCode = HidKeyCodes.KEYPAD_PLUS), 0, false))
    }

    private fun containsSubsequence(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || needle.size > haystack.size) return false
        for (i in 0..haystack.size - needle.size) {
            var match = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    match = false
                    break
                }
            }
            if (match) return true
        }
        return false
    }
}
