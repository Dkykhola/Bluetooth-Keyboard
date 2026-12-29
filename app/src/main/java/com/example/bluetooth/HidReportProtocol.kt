package com.example.bluetooth

/**
 * Pure, testable USB HID 1.11 Report Descriptor builder and report frame encoder.
 *
 * Uses strict USB HID 1.11 Appendix B.1 constant padding flags (`0x81, 0x03` and `0x91, 0x03`
 * for Cnst,Var,Abs) and 16-bit unsigned LOGICAL_MAX/USAGE_MAX (255) on the 6-key array so
 * both standard modifier-byte (Byte 0) and keycode-slot modifier usages (0xE0..0xE7) are legal.
 */
object HidReportProtocol {

    const val REPORT_ID_NONE = 0
    const val REPORT_ID_KEYBOARD = 1
    const val REPORT_ID_CONSUMER = 2
    const val REPORT_ID_MOUSE = 3

    const val USAGE_LEFT_CTRL: Byte = 0xE0.toByte()
    const val USAGE_LEFT_SHIFT: Byte = 0xE1.toByte()
    const val USAGE_LEFT_ALT: Byte = 0xE2.toByte()
    const val USAGE_LEFT_GUI: Byte = 0xE3.toByte()
    const val USAGE_RIGHT_CTRL: Byte = 0xE4.toByte()
    const val USAGE_RIGHT_SHIFT: Byte = 0xE5.toByte()
    const val USAGE_RIGHT_ALT: Byte = 0xE6.toByte()
    const val USAGE_RIGHT_GUI: Byte = 0xE7.toByte()

    val EMPTY_KEYBOARD_REPORT = byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)

    /**
     * Exact USB HID 1.11 Boot-compatible single-report Keyboard descriptor (no Report ID).
     * Report ID passed to sendReport() must be 0.
     */
    val KEYBOARD_ONLY_DESCRIPTOR: ByteArray = byteArrayOf(
        0x05.toByte(), 0x01.toByte(), // USAGE_PAGE (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // USAGE (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // COLLECTION (Application)
        0x05.toByte(), 0x07.toByte(), //   USAGE_PAGE (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(), //   USAGE_MINIMUM (Left Control)
        0x29.toByte(), 0xE7.toByte(), //   USAGE_MAXIMUM (Right GUI)
        0x15.toByte(), 0x00.toByte(), //   LOGICAL_MINIMUM (0)
        0x25.toByte(), 0x01.toByte(), //   LOGICAL_MAXIMUM (1)
        0x75.toByte(), 0x01.toByte(), //   REPORT_SIZE (1)
        0x95.toByte(), 0x08.toByte(), //   REPORT_COUNT (8)
        0x81.toByte(), 0x02.toByte(), //   INPUT (Data,Var,Abs) -> Byte 0: Modifier bitmask
        0x95.toByte(), 0x01.toByte(), //   REPORT_COUNT (1)
        0x75.toByte(), 0x08.toByte(), //   REPORT_SIZE (8)
        0x81.toByte(), 0x03.toByte(), //   INPUT (Cnst,Var,Abs) -> Byte 1: Reserved
        0x95.toByte(), 0x05.toByte(), //   REPORT_COUNT (5)
        0x75.toByte(), 0x01.toByte(), //   REPORT_SIZE (1)
        0x05.toByte(), 0x08.toByte(), //   USAGE_PAGE (LEDs)
        0x19.toByte(), 0x01.toByte(), //   USAGE_MINIMUM (Num Lock)
        0x29.toByte(), 0x05.toByte(), //   USAGE_MAXIMUM (Kana)
        0x91.toByte(), 0x02.toByte(), //   OUTPUT (Data,Var,Abs) -> LEDs
        0x95.toByte(), 0x01.toByte(), //   REPORT_COUNT (1)
        0x75.toByte(), 0x03.toByte(), //   REPORT_SIZE (3)
        0x91.toByte(), 0x03.toByte(), //   OUTPUT (Cnst,Var,Abs) -> LED padding
        0x95.toByte(), 0x06.toByte(), //   REPORT_COUNT (6)
        0x75.toByte(), 0x08.toByte(), //   REPORT_SIZE (8)
        0x15.toByte(), 0x00.toByte(), //   LOGICAL_MINIMUM (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // LOGICAL_MAXIMUM (255)
        0x05.toByte(), 0x07.toByte(), //   USAGE_PAGE (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(), //   USAGE_MINIMUM (0)
        0x2A.toByte(), 0xFF.toByte(), 0x00.toByte(), // USAGE_MAXIMUM (255)
        0x81.toByte(), 0x00.toByte(), //   INPUT (Data,Ary,Abs) -> Bytes 2..7: 6 key slots
        0xC0.toByte()                 // END_COLLECTION
    )

    /**
     * USB HID 1.11 compliant Composite Descriptor:
     *   Report ID 1: Keyboard (8 bytes)
     *   Report ID 2: Consumer Control / Media (2 bytes)
     *   Report ID 3: Mouse (4 bytes)
     */
    val COMBO_DESCRIPTOR: ByteArray = byteArrayOf(
        // Keyboard (Report ID 1)
        0x05.toByte(), 0x01.toByte(), // USAGE_PAGE (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // USAGE (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // COLLECTION (Application)
        0x85.toByte(), 0x01.toByte(), //   REPORT_ID (1)
        0x05.toByte(), 0x07.toByte(), //   USAGE_PAGE (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(), //   USAGE_MINIMUM (Left Control)
        0x29.toByte(), 0xE7.toByte(), //   USAGE_MAXIMUM (Right GUI)
        0x15.toByte(), 0x00.toByte(), //   LOGICAL_MINIMUM (0)
        0x25.toByte(), 0x01.toByte(), //   LOGICAL_MAXIMUM (1)
        0x75.toByte(), 0x01.toByte(), //   REPORT_SIZE (1)
        0x95.toByte(), 0x08.toByte(), //   REPORT_COUNT (8)
        0x81.toByte(), 0x02.toByte(), //   INPUT (Data,Var,Abs) -> Byte 0: Modifier bitmask
        0x95.toByte(), 0x01.toByte(), //   REPORT_COUNT (1)
        0x75.toByte(), 0x08.toByte(), //   REPORT_SIZE (8)
        0x81.toByte(), 0x03.toByte(), //   INPUT (Cnst,Var,Abs) -> Byte 1: Reserved
        0x95.toByte(), 0x05.toByte(), //   REPORT_COUNT (5)
        0x75.toByte(), 0x01.toByte(), //   REPORT_SIZE (1)
        0x05.toByte(), 0x08.toByte(), //   USAGE_PAGE (LEDs)
        0x19.toByte(), 0x01.toByte(), //   USAGE_MINIMUM (Num Lock)
        0x29.toByte(), 0x05.toByte(), //   USAGE_MAXIMUM (Kana)
        0x91.toByte(), 0x02.toByte(), //   OUTPUT (Data,Var,Abs) -> LEDs
        0x95.toByte(), 0x01.toByte(), //   REPORT_COUNT (1)
        0x75.toByte(), 0x03.toByte(), //   REPORT_SIZE (3)
        0x91.toByte(), 0x03.toByte(), //   OUTPUT (Cnst,Var,Abs) -> LED padding
        0x95.toByte(), 0x06.toByte(), //   REPORT_COUNT (6)
        0x75.toByte(), 0x08.toByte(), //   REPORT_SIZE (8)
        0x15.toByte(), 0x00.toByte(), //   LOGICAL_MINIMUM (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // LOGICAL_MAXIMUM (255)
        0x05.toByte(), 0x07.toByte(), //   USAGE_PAGE (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(), //   USAGE_MINIMUM (0)
        0x2A.toByte(), 0xFF.toByte(), 0x00.toByte(), // USAGE_MAXIMUM (255)
        0x81.toByte(), 0x00.toByte(), //   INPUT (Data,Ary,Abs) -> Bytes 2..7: 6 key slots
        0xC0.toByte(),                // END_COLLECTION

        // Consumer Controls / Media Keys (Report ID 2)
        0x05.toByte(), 0x0C.toByte(), // USAGE_PAGE (Consumer Devices)
        0x09.toByte(), 0x01.toByte(), // USAGE (Consumer Control)
        0xA1.toByte(), 0x01.toByte(), // COLLECTION (Application)
        0x85.toByte(), 0x02.toByte(), //   REPORT_ID (2)
        0x15.toByte(), 0x00.toByte(), //   LOGICAL_MINIMUM (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // LOGICAL_MAXIMUM (1023)
        0x19.toByte(), 0x00.toByte(), //   USAGE_MINIMUM (0)
        0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(), // USAGE_MAXIMUM (1023)
        0x75.toByte(), 0x10.toByte(), //   REPORT_SIZE (16)
        0x95.toByte(), 0x01.toByte(), //   REPORT_COUNT (1)
        0x81.toByte(), 0x00.toByte(), //   INPUT (Data,Ary,Abs)
        0xC0.toByte(),                // END_COLLECTION

        // Mouse (Report ID 3)
        0x05.toByte(), 0x01.toByte(), // USAGE_PAGE (Generic Desktop)
        0x09.toByte(), 0x02.toByte(), // USAGE (Mouse)
        0xA1.toByte(), 0x01.toByte(), // COLLECTION (Application)
        0x85.toByte(), 0x03.toByte(), //   REPORT_ID (3)
        0x09.toByte(), 0x01.toByte(), //   USAGE (Pointer)
        0xA1.toByte(), 0x00.toByte(), //   COLLECTION (Physical)
        0x05.toByte(), 0x09.toByte(), //     USAGE_PAGE (Button)
        0x19.toByte(), 0x01.toByte(), //     USAGE_MINIMUM (Button 1)
        0x29.toByte(), 0x03.toByte(), //     USAGE_MAXIMUM (Button 3)
        0x15.toByte(), 0x00.toByte(), //     LOGICAL_MINIMUM (0)
        0x25.toByte(), 0x01.toByte(), //     LOGICAL_MAXIMUM (1)
        0x75.toByte(), 0x01.toByte(), //     REPORT_SIZE (1)
        0x95.toByte(), 0x03.toByte(), //     REPORT_COUNT (3)
        0x81.toByte(), 0x02.toByte(), //     INPUT (Data,Var,Abs)
        0x75.toByte(), 0x05.toByte(), //     REPORT_SIZE (5)
        0x95.toByte(), 0x01.toByte(), //     REPORT_COUNT (1)
        0x81.toByte(), 0x03.toByte(), //     INPUT (Cnst,Var,Abs) -> 5 padding bits
        0x05.toByte(), 0x01.toByte(), //     USAGE_PAGE (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), //     USAGE (X)
        0x09.toByte(), 0x31.toByte(), //     USAGE (Y)
        0x09.toByte(), 0x38.toByte(), //     USAGE (Wheel)
        0x15.toByte(), 0x81.toByte(), //     LOGICAL_MINIMUM (-127)
        0x25.toByte(), 0x7F.toByte(), //     LOGICAL_MAXIMUM (127)
        0x75.toByte(), 0x08.toByte(), //     REPORT_SIZE (8)
        0x95.toByte(), 0x03.toByte(), //     REPORT_COUNT (3)
        0x81.toByte(), 0x06.toByte(), //     INPUT (Data,Var,Rel)
        0xC0.toByte(),                //   END_COLLECTION
        0xC0.toByte()                 // END_COLLECTION
    )

    data class ReportStep(
        val tag: String,
        val payload: ByteArray,
        val delayAfterMs: Long
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ReportStep) return false
            return tag == other.tag && payload.contentEquals(other.payload) && delayAfterMs == other.delayAfterMs
        }

        override fun hashCode(): Int {
            var result = tag.hashCode()
            result = 31 * result + payload.contentHashCode()
            result = 31 * result + delayAfterMs.hashCode()
            return result
        }
    }

    /**
     * Converts a modifier bitmask (Byte 0) into HID Keyboard/Keypad page usages (0xE0..0xE7).
     */
    fun modifierMaskToUsages(modifiers: Byte): List<Byte> {
        val m = modifiers.toInt() and 0xFF
        val usages = ArrayList<Byte>(4)
        if ((m and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0) usages.add(USAGE_LEFT_CTRL)
        if ((m and HidKeyCodes.MOD_LEFT_SHIFT.toInt()) != 0) usages.add(USAGE_LEFT_SHIFT)
        if ((m and HidKeyCodes.MOD_LEFT_ALT.toInt()) != 0) usages.add(USAGE_LEFT_ALT)
        if ((m and HidKeyCodes.MOD_LEFT_GUI.toInt()) != 0) usages.add(USAGE_LEFT_GUI)
        if ((m and HidKeyCodes.MOD_RIGHT_CTRL.toInt()) != 0) usages.add(USAGE_RIGHT_CTRL)
        if ((m and HidKeyCodes.MOD_RIGHT_SHIFT.toInt()) != 0) usages.add(USAGE_RIGHT_SHIFT)
        if ((m and HidKeyCodes.MOD_RIGHT_ALT.toInt()) != 0) usages.add(USAGE_RIGHT_ALT)
        if ((m and (HidKeyCodes.MOD_RIGHT_GUI.toInt() and 0xFF)) != 0) usages.add(USAGE_RIGHT_GUI)
        return usages
    }

    /**
     * Builds an 8-byte keyboard report encoding modifiers either in Byte 0 (standard)
     * or inside the 6-key array as usages 0xE0..0xE7 (key-array mode).
     */
    fun buildKeyboardReport(
        keyCode: Byte,
        modifiers: Byte,
        useKeyArrayModifiers: Boolean
    ): ByteArray {
        val report = ByteArray(8)
        if (useKeyArrayModifiers && modifiers != HidKeyCodes.MOD_NONE) {
            val slotUsages = ArrayList<Byte>(6)
            for (u in modifierMaskToUsages(modifiers)) {
                if (slotUsages.size < 5) slotUsages.add(u)
            }
            if (keyCode != HidKeyCodes.KEY_NONE && slotUsages.size < 6) {
                slotUsages.add(keyCode)
            }
            for (i in slotUsages.indices) {
                report[2 + i] = slotUsages[i]
            }
        } else {
            report[0] = modifiers
            report[1] = 0
            report[2] = keyCode
        }
        return report
    }

    /**
     * Generates the exact ordered sequence of HID keyboard reports for one key tap.
     * In Boot Mode, always forces standard Byte-0 modifier encoding.
     */
    fun buildKeyTapSequence(
        keyCode: Byte,
        modifiers: Byte,
        mode: ShiftReportMode,
        isBootMode: Boolean = false,
        holdMs: Long = 28L,
        modifierSettleMs: Long = 22L,
        gapMs: Long = 18L
    ): List<ReportStep> {
        val effectiveMode = if (isBootMode && mode == ShiftReportMode.KEY_ARRAY) {
            ShiftReportMode.COMBINED
        } else {
            mode
        }

        if (modifiers == HidKeyCodes.MOD_NONE) {
            return listOf(
                ReportStep("DOWN", buildKeyboardReport(keyCode, 0, false), holdMs),
                ReportStep("UP", EMPTY_KEYBOARD_REPORT.copyOf(), gapMs)
            )
        }

        return when (effectiveMode) {
            ShiftReportMode.COMBINED -> listOf(
                ReportStep("DOWN", buildKeyboardReport(keyCode, modifiers, false), holdMs),
                ReportStep("UP", EMPTY_KEYBOARD_REPORT.copyOf(), gapMs)
            )

            ShiftReportMode.SPLIT_MOD -> listOf(
                ReportStep("MOD+", buildKeyboardReport(0, modifiers, false), modifierSettleMs),
                ReportStep("DOWN", buildKeyboardReport(keyCode, modifiers, false), holdMs),
                ReportStep("KEY-", buildKeyboardReport(0, modifiers, false), modifierSettleMs.coerceAtLeast(16L)),
                ReportStep("UP", EMPTY_KEYBOARD_REPORT.copyOf(), gapMs)
            )

            ShiftReportMode.KEY_ARRAY -> listOf(
                ReportStep("E1+", buildKeyboardReport(0, modifiers, true), modifierSettleMs),
                ReportStep("DOWN", buildKeyboardReport(keyCode, modifiers, true), holdMs),
                ReportStep("KEY-", buildKeyboardReport(0, modifiers, true), modifierSettleMs.coerceAtLeast(16L)),
                ReportStep("UP", EMPTY_KEYBOARD_REPORT.copyOf(), gapMs)
            )
        }
    }

    /**
     * Resolves the proper Bluetooth sendReport() report ID for a keyboard report.
     */
    fun keyboardReportId(profile: HidDescriptorProfile, isBootMode: Boolean): Int {
        if (isBootMode || profile == HidDescriptorProfile.KEYBOARD_ONLY) {
            return REPORT_ID_NONE
        }
        return REPORT_ID_KEYBOARD
    }
}
