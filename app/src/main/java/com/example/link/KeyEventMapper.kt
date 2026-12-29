package com.example.link

import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef

/**
 * Translates virtual keyboard KeyDefs directly into lossless RemoteKeyAction / RemoteEditAction
 * or exact UTF-8 strings — zero HID scancodes or Shift-modifier states ever cross the wire!
 */
object KeyEventMapper {

    sealed class Command {
        data class Text(val value: String) : Command()
        data class Key(val action: RemoteKeyAction) : Command()
        data class Edit(val action: RemoteEditAction) : Command()
        data object None : Command()
    }

    fun mapKey(
        keyDef: KeyDef,
        activeModifiers: Byte,
        isCapsLock: Boolean
    ): Command {
        val mods = activeModifiers.toInt() or keyDef.modifierFlag.toInt()
        val ctrl = (mods and (HidKeyCodes.MOD_LEFT_CTRL.toInt() or HidKeyCodes.MOD_RIGHT_CTRL.toInt())) != 0
        val shift = (mods and (HidKeyCodes.MOD_LEFT_SHIFT.toInt() or HidKeyCodes.MOD_RIGHT_SHIFT.toInt())) != 0

        // Ctrl edit shortcuts (Copy, Paste, Cut, Select All, Undo, Redo)
        if (ctrl) {
            return when (keyDef.keyCode) {
                HidKeyCodes.KEY_C -> Command.Edit(RemoteEditAction.COPY)
                HidKeyCodes.KEY_V -> Command.Edit(RemoteEditAction.PASTE)
                HidKeyCodes.KEY_X -> Command.Edit(RemoteEditAction.CUT)
                HidKeyCodes.KEY_A -> Command.Edit(RemoteEditAction.SELECT_ALL)
                HidKeyCodes.KEY_Z -> Command.Edit(if (shift) RemoteEditAction.REDO else RemoteEditAction.UNDO)
                HidKeyCodes.KEY_Y -> Command.Edit(RemoteEditAction.REDO)
                else -> Command.None
            }
        }

        // Special navigation & editing keys
        when (keyDef.keyCode) {
            HidKeyCodes.KEY_BACKSPACE -> return Command.Key(RemoteKeyAction.BACKSPACE)
            HidKeyCodes.KEY_DELETE -> return Command.Key(RemoteKeyAction.DELETE)
            HidKeyCodes.KEY_ENTER, HidKeyCodes.KEYPAD_ENTER -> return Command.Key(RemoteKeyAction.ENTER)
            HidKeyCodes.KEY_TAB -> return Command.Key(RemoteKeyAction.TAB)
            HidKeyCodes.KEY_ESC -> return Command.Key(RemoteKeyAction.ESC)
            HidKeyCodes.KEY_SPACE -> return Command.Text(" ")
            HidKeyCodes.KEY_UP_ARROW -> return Command.Key(RemoteKeyAction.UP)
            HidKeyCodes.KEY_DOWN_ARROW -> return Command.Key(RemoteKeyAction.DOWN)
            HidKeyCodes.KEY_LEFT_ARROW -> return Command.Key(RemoteKeyAction.LEFT)
            HidKeyCodes.KEY_RIGHT_ARROW -> return Command.Key(RemoteKeyAction.RIGHT)
            HidKeyCodes.KEY_HOME -> return Command.Key(RemoteKeyAction.HOME)
            HidKeyCodes.KEY_END -> return Command.Key(RemoteKeyAction.END)
            HidKeyCodes.KEY_PAGE_UP -> return Command.Key(RemoteKeyAction.PAGE_UP)
            HidKeyCodes.KEY_PAGE_DOWN -> return Command.Key(RemoteKeyAction.PAGE_DOWN)
        }

        // Letters A-Z respect Shift XOR CapsLock cleanly in Kotlin
        if (keyDef.keyCode in HidKeyCodes.KEY_A..HidKeyCodes.KEY_Z) {
            val upper = shift xor isCapsLock
            val base = 'a' + (keyDef.keyCode - HidKeyCodes.KEY_A)
            return Command.Text((if (upper) base.uppercaseChar() else base).toString())
        }

        // Keypad operators & digits (always literal, independent of Shift)
        when (keyDef.keyCode) {
            HidKeyCodes.KEYPAD_0 -> return Command.Text("0")
            HidKeyCodes.KEYPAD_1 -> return Command.Text("1")
            HidKeyCodes.KEYPAD_2 -> return Command.Text("2")
            HidKeyCodes.KEYPAD_3 -> return Command.Text("3")
            HidKeyCodes.KEYPAD_4 -> return Command.Text("4")
            HidKeyCodes.KEYPAD_5 -> return Command.Text("5")
            HidKeyCodes.KEYPAD_6 -> return Command.Text("6")
            HidKeyCodes.KEYPAD_7 -> return Command.Text("7")
            HidKeyCodes.KEYPAD_8 -> return Command.Text("8")
            HidKeyCodes.KEYPAD_9 -> return Command.Text("9")
            HidKeyCodes.KEYPAD_DOT -> return Command.Text(".")
            HidKeyCodes.KEYPAD_SLASH -> return Command.Text("/")
            HidKeyCodes.KEYPAD_ASTERISK -> return Command.Text("*")
            HidKeyCodes.KEYPAD_MINUS -> return Command.Text("-")
            HidKeyCodes.KEYPAD_PLUS -> return Command.Text("+")
        }

        // Android ?123 symbol keys: their label IS the exact character (e.g. "#", "@", "$", "?", "~", "{")
        if (keyDef.label.length == 1 && keyDef.secondaryLabel == null) {
            // If user holds Shift manually on a Windows unshifted key (e.g. "," without secondaryLabel), preserve exact label
            return Command.Text(keyDef.label)
        }

        // Windows dual-legend keys (e.g. "3" with secondaryLabel "#"): pick secondaryLabel when Shift is active!
        if (keyDef.label.length == 1 && keyDef.secondaryLabel != null) {
            return Command.Text(if (shift) keyDef.secondaryLabel else keyDef.label)
        }

        return Command.None
    }
}
