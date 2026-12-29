package com.example.bluetooth

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING
}

enum class TypingSpeed(val delayMs: Long, val label: String) {
    INSTANT(8L, "Fast (8ms)"),
    FAST(20L, "Balanced (20ms)"),
    NATURAL(40L, "Safe (40ms)")
}

/**
 * Controls how modifier keys (especially Shift for symbols like #, @, $)
 * are encoded in 8-byte HID keyboard input reports.
 */
enum class ShiftReportMode(val label: String, val subtitle: String) {
    COMBINED(
        label = "Standard",
        subtitle = "Shift + key in one packet (like a real BT keyboard)"
    ),
    SPLIT_MOD(
        label = "Split",
        subtitle = "Send Shift down before key, release Shift after key"
    ),
    KEY_ARRAY(
        label = "Keycode 0xE1",
        subtitle = "Send Left Shift inside key slot (fixes tablet Shift lag)"
    )
}

/**
 * Controls the Bluetooth HID Report Descriptor registered with Android.
 * Changing this requires unpairing/re-pairing on the host tablet/PC.
 */
enum class HidDescriptorProfile(val label: String, val subtitle: String) {
    COMBO(
        label = "Keyboard + Mouse + Media",
        subtitle = "Full features (Report IDs 1, 2, 3)"
    ),
    KEYBOARD_ONLY(
        label = "Keyboard Only (Compat)",
        subtitle = "Simplest single-report HID descriptor (no Report ID)"
    )
}

enum class KeyboardTab {
    KEYBOARD,
    TEXT_STREAM,
    MEDIA_NUMPAD,
    TOUCHPAD,
    DEVICES
}

enum class KeyboardPlatform {
    WINDOWS,
    ANDROID
}

enum class KeyboardScale(val multiplier: Float, val label: String) {
    ULTRA(0.70f, "Ultra (70%)"),
    COMPACT(0.85f, "Compact (85%)"),
    BALANCED(1.0f, "Standard (100%)"),
    LARGE(1.40f, "Large (140%)"),
    MAX(1.80f, "Max (180%)")
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isConnected: Boolean = false,
    val isBonded: Boolean = true,
    val deviceType: String = "Device"
)

data class KeystrokeLogItem(
    val id: Long,
    val timeFormatted: String,
    val keyName: String,
    val hexReport: String,
    val latencyMs: Float,
    val isSuccess: Boolean,
    val meta: String = ""
)

data class MacroShortcut(
    val id: String,
    val title: String,
    val description: String,
    val modifierMask: Byte,
    val keyCode: Byte,
    val category: String
)
