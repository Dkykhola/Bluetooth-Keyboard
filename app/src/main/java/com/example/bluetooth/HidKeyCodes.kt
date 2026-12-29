package com.example.bluetooth

/**
 * Standard USB HID Usage Tables for Keyboard/Keypad Page (0x07)
 * and Consumer Devices Page (0x0C).
 */
object HidKeyCodes {

    // --- Keyboard Modifiers (Bitmask for Byte 0 of Report 1) ---
    const val MOD_NONE: Byte = 0x00
    const val MOD_LEFT_CTRL: Byte = 0x01
    const val MOD_LEFT_SHIFT: Byte = 0x02
    const val MOD_LEFT_ALT: Byte = 0x04
    const val MOD_LEFT_GUI: Byte = 0x08   // Windows / Command key
    const val MOD_RIGHT_CTRL: Byte = 0x10
    const val MOD_RIGHT_SHIFT: Byte = 0x20
    const val MOD_RIGHT_ALT: Byte = 0x40  // AltGr
    const val MOD_RIGHT_GUI: Byte = 0x80.toByte()

    // --- Keyboard Keycodes (Usage Page 0x07) ---
    const val KEY_NONE: Byte = 0x00
    const val KEY_A: Byte = 0x04
    const val KEY_B: Byte = 0x05
    const val KEY_C: Byte = 0x06
    const val KEY_D: Byte = 0x07
    const val KEY_E: Byte = 0x08
    const val KEY_F: Byte = 0x09
    const val KEY_G: Byte = 0x0A
    const val KEY_H: Byte = 0x0B
    const val KEY_I: Byte = 0x0C
    const val KEY_J: Byte = 0x0D
    const val KEY_K: Byte = 0x0E
    const val KEY_L: Byte = 0x0F
    const val KEY_M: Byte = 0x10
    const val KEY_N: Byte = 0x11
    const val KEY_O: Byte = 0x12
    const val KEY_P: Byte = 0x13
    const val KEY_Q: Byte = 0x14
    const val KEY_R: Byte = 0x15
    const val KEY_S: Byte = 0x16
    const val KEY_T: Byte = 0x17
    const val KEY_U: Byte = 0x18
    const val KEY_V: Byte = 0x19
    const val KEY_W: Byte = 0x1A
    const val KEY_X: Byte = 0x1B
    const val KEY_Y: Byte = 0x1C
    const val KEY_Z: Byte = 0x1D

    const val KEY_1: Byte = 0x1E
    const val KEY_2: Byte = 0x1F
    const val KEY_3: Byte = 0x20
    const val KEY_4: Byte = 0x21
    const val KEY_5: Byte = 0x22
    const val KEY_6: Byte = 0x23
    const val KEY_7: Byte = 0x24
    const val KEY_8: Byte = 0x25
    const val KEY_9: Byte = 0x26
    const val KEY_0: Byte = 0x27

    const val KEY_ENTER: Byte = 0x28
    const val KEY_ESC: Byte = 0x29
    const val KEY_BACKSPACE: Byte = 0x2A
    const val KEY_TAB: Byte = 0x2B
    const val KEY_SPACE: Byte = 0x2C
    const val KEY_MINUS: Byte = 0x2D        // - and _
    const val KEY_EQUAL: Byte = 0x2E        // = and +
    const val KEY_LEFT_BRACKET: Byte = 0x2F // [ and {
    const val KEY_RIGHT_BRACKET: Byte = 0x30// ] and }
    const val KEY_BACKSLASH: Byte = 0x31    // \ and |
    const val KEY_SEMICOLON: Byte = 0x33    // ; and :
    const val KEY_APOSTROPHE: Byte = 0x34   // ' and "
    const val KEY_GRAVE: Byte = 0x35        // ` and ~
    const val KEY_COMMA: Byte = 0x36        // , and <
    const val KEY_DOT: Byte = 0x37          // . and >
    const val KEY_SLASH: Byte = 0x38        // / and ?
    const val KEY_CAPS_LOCK: Byte = 0x39

    const val KEY_F1: Byte = 0x3A
    const val KEY_F2: Byte = 0x3B
    const val KEY_F3: Byte = 0x3C
    const val KEY_F4: Byte = 0x3D
    const val KEY_F5: Byte = 0x3E
    const val KEY_F6: Byte = 0x3F
    const val KEY_F7: Byte = 0x40
    const val KEY_F8: Byte = 0x41
    const val KEY_F9: Byte = 0x42
    const val KEY_F10: Byte = 0x43
    const val KEY_F11: Byte = 0x44
    const val KEY_F12: Byte = 0x45

    const val KEY_PRINT_SCREEN: Byte = 0x46
    const val KEY_SCROLL_LOCK: Byte = 0x47
    const val KEY_PAUSE: Byte = 0x48
    const val KEY_INSERT: Byte = 0x49
    const val KEY_HOME: Byte = 0x4A
    const val KEY_PAGE_UP: Byte = 0x4B
    const val KEY_DELETE: Byte = 0x4C
    const val KEY_END: Byte = 0x4D
    const val KEY_PAGE_DOWN: Byte = 0x4E

    const val KEY_RIGHT_ARROW: Byte = 0x4F
    const val KEY_LEFT_ARROW: Byte = 0x50
    const val KEY_DOWN_ARROW: Byte = 0x51
    const val KEY_UP_ARROW: Byte = 0x52

    const val KEYPAD_NUM_LOCK: Byte = 0x53
    const val KEYPAD_SLASH: Byte = 0x54
    const val KEYPAD_ASTERISK: Byte = 0x55
    const val KEYPAD_MINUS: Byte = 0x56
    const val KEYPAD_PLUS: Byte = 0x57
    const val KEYPAD_ENTER: Byte = 0x58
    const val KEYPAD_1: Byte = 0x59
    const val KEYPAD_2: Byte = 0x5A
    const val KEYPAD_3: Byte = 0x5B
    const val KEYPAD_4: Byte = 0x5C
    const val KEYPAD_5: Byte = 0x5D
    const val KEYPAD_6: Byte = 0x5E
    const val KEYPAD_7: Byte = 0x5F
    const val KEYPAD_8: Byte = 0x60
    const val KEYPAD_9: Byte = 0x61
    const val KEYPAD_0: Byte = 0x62
    const val KEYPAD_DOT: Byte = 0x63

    // --- Consumer Control Usages (Page 0x0C) ---
    const val CONSUMER_PLAY_PAUSE: Short = 0x00CD
    const val CONSUMER_SCAN_NEXT: Short = 0x00B5
    const val CONSUMER_SCAN_PREV: Short = 0x00B6
    const val CONSUMER_STOP: Short = 0x00B7
    const val CONSUMER_VOLUME_MUTE: Short = 0x00E2
    const val CONSUMER_VOLUME_UP: Short = 0x00E9
    const val CONSUMER_VOLUME_DOWN: Short = 0x00EA
    const val CONSUMER_BRIGHTNESS_UP: Short = 0x006F
    const val CONSUMER_BRIGHTNESS_DOWN: Short = 0x0070

    // --- Mouse Button Flags ---
    const val MOUSE_BTN_NONE: Byte = 0x00
    const val MOUSE_BTN_LEFT: Byte = 0x01
    const val MOUSE_BTN_RIGHT: Byte = 0x02
    const val MOUSE_BTN_MIDDLE: Byte = 0x04

    /**
     * Converts a single character into an HID KeyCode and required modifier (e.g. Shift).
     */
    fun charToHid(c: Char): Pair<Byte, Byte>? {
        return when (c) {
            in 'a'..'z' -> Pair(MOD_NONE, (KEY_A + (c - 'a')).toByte())
            in 'A'..'Z' -> Pair(MOD_LEFT_SHIFT, (KEY_A + (c - 'A')).toByte())
            '1' -> Pair(MOD_NONE, KEY_1)
            '!' -> Pair(MOD_LEFT_SHIFT, KEY_1)
            '2' -> Pair(MOD_NONE, KEY_2)
            '@' -> Pair(MOD_LEFT_SHIFT, KEY_2)
            '3' -> Pair(MOD_NONE, KEY_3)
            '#' -> Pair(MOD_LEFT_SHIFT, KEY_3)
            '4' -> Pair(MOD_NONE, KEY_4)
            '$' -> Pair(MOD_LEFT_SHIFT, KEY_4)
            '5' -> Pair(MOD_NONE, KEY_5)
            '%' -> Pair(MOD_LEFT_SHIFT, KEY_5)
            '6' -> Pair(MOD_NONE, KEY_6)
            '^' -> Pair(MOD_LEFT_SHIFT, KEY_6)
            '7' -> Pair(MOD_NONE, KEY_7)
            '&' -> Pair(MOD_LEFT_SHIFT, KEY_7)
            '8' -> Pair(MOD_NONE, KEY_8)
            '*' -> Pair(MOD_LEFT_SHIFT, KEY_8)
            '9' -> Pair(MOD_NONE, KEY_9)
            '(' -> Pair(MOD_LEFT_SHIFT, KEY_9)
            '0' -> Pair(MOD_NONE, KEY_0)
            ')' -> Pair(MOD_LEFT_SHIFT, KEY_0)
            ' ' -> Pair(MOD_NONE, KEY_SPACE)
            '\n' -> Pair(MOD_NONE, KEY_ENTER)
            '\t' -> Pair(MOD_NONE, KEY_TAB)
            '\b' -> Pair(MOD_NONE, KEY_BACKSPACE)
            '-' -> Pair(MOD_NONE, KEY_MINUS)
            '_' -> Pair(MOD_LEFT_SHIFT, KEY_MINUS)
            '=' -> Pair(MOD_NONE, KEY_EQUAL)
            '+' -> Pair(MOD_LEFT_SHIFT, KEY_EQUAL)
            '[' -> Pair(MOD_NONE, KEY_LEFT_BRACKET)
            '{' -> Pair(MOD_LEFT_SHIFT, KEY_LEFT_BRACKET)
            ']' -> Pair(MOD_NONE, KEY_RIGHT_BRACKET)
            '}' -> Pair(MOD_LEFT_SHIFT, KEY_RIGHT_BRACKET)
            '\\' -> Pair(MOD_NONE, KEY_BACKSLASH)
            '|' -> Pair(MOD_LEFT_SHIFT, KEY_BACKSLASH)
            ';' -> Pair(MOD_NONE, KEY_SEMICOLON)
            ':' -> Pair(MOD_LEFT_SHIFT, KEY_SEMICOLON)
            '\'' -> Pair(MOD_NONE, KEY_APOSTROPHE)
            '"' -> Pair(MOD_LEFT_SHIFT, KEY_APOSTROPHE)
            '`' -> Pair(MOD_NONE, KEY_GRAVE)
            '~' -> Pair(MOD_LEFT_SHIFT, KEY_GRAVE)
            ',' -> Pair(MOD_NONE, KEY_COMMA)
            '<' -> Pair(MOD_LEFT_SHIFT, KEY_COMMA)
            '.' -> Pair(MOD_NONE, KEY_DOT)
            '>' -> Pair(MOD_LEFT_SHIFT, KEY_DOT)
            '/' -> Pair(MOD_NONE, KEY_SLASH)
            '?' -> Pair(MOD_LEFT_SHIFT, KEY_SLASH)
            else -> null
        }
    }
}

/**
 * UI Definition for a key button in our virtual mechanical keyboard.
 */
data class KeyDef(
    val label: String,
    val keyCode: Byte,
    val modifierFlag: Byte = HidKeyCodes.MOD_NONE,
    val secondaryLabel: String? = null,
    val widthWeight: Float = 1f,
    val isModifier: Boolean = false,
    val isSpecial: Boolean = false,
    val testTag: String = "key_${label.lowercase().replace(" ", "_")}"
)
