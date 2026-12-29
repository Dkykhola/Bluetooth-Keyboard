package com.example.ui.link

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef
import com.example.link.RemoteEditAction
import com.example.link.RemoteKeyAction
import com.example.ui.keyboard.components.KeycapButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapDefault

@Composable
fun NumpadAndActionsScreen(
    onKeyPress: (KeyDef) -> Unit,
    onEditAction: (RemoteEditAction) -> Unit,
    onKeyAction: (RemoteKeyAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Edit Actions (Copy / Paste / Cut / Select All / Undo / Redo)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Quick Edit Actions",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionChip("Copy", Modifier.weight(1f), "btn_edit_copy") { onEditAction(RemoteEditAction.COPY) }
                ActionChip("Paste", Modifier.weight(1f), "btn_edit_paste") { onEditAction(RemoteEditAction.PASTE) }
                ActionChip("Cut", Modifier.weight(1f), "btn_edit_cut") { onEditAction(RemoteEditAction.CUT) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionChip("Select All", Modifier.weight(1f), "btn_edit_all") { onEditAction(RemoteEditAction.SELECT_ALL) }
                ActionChip("Undo", Modifier.weight(1f), "btn_edit_undo") { onEditAction(RemoteEditAction.UNDO) }
                ActionChip("Redo", Modifier.weight(1f), "btn_edit_redo") { onEditAction(RemoteEditAction.REDO) }
            }
        }

        // Cursor / Navigation Pad
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Cursor & Navigation",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionChip("Home", Modifier.weight(1f), "btn_nav_home") { onKeyAction(RemoteKeyAction.HOME) }
                ActionChip("▲ Up", Modifier.weight(1f), "btn_nav_up", accent = true) { onKeyAction(RemoteKeyAction.UP) }
                ActionChip("End", Modifier.weight(1f), "btn_nav_end") { onKeyAction(RemoteKeyAction.END) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionChip("◀ Left", Modifier.weight(1f), "btn_nav_left", accent = true) { onKeyAction(RemoteKeyAction.LEFT) }
                ActionChip("▼ Down", Modifier.weight(1f), "btn_nav_down", accent = true) { onKeyAction(RemoteKeyAction.DOWN) }
                ActionChip("Right ▶", Modifier.weight(1f), "btn_nav_right", accent = true) { onKeyAction(RemoteKeyAction.RIGHT) }
            }
        }

        // Full Exact Numpad
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Numpad & Operators",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeycapButton(KeyDef("(", HidKeyCodes.KEY_9, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT, testTag = "num_lparen"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef(")", HidKeyCodes.KEY_0, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT, testTag = "num_rparen"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("/", HidKeyCodes.KEYPAD_SLASH, testTag = "num_slash"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("*", HidKeyCodes.KEYPAD_ASTERISK, testTag = "num_star"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeycapButton(KeyDef("7", HidKeyCodes.KEYPAD_7, testTag = "num_7"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("8", HidKeyCodes.KEYPAD_8, testTag = "num_8"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("9", HidKeyCodes.KEYPAD_9, testTag = "num_9"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("-", HidKeyCodes.KEYPAD_MINUS, testTag = "num_minus"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeycapButton(KeyDef("4", HidKeyCodes.KEYPAD_4, testTag = "num_4"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("5", HidKeyCodes.KEYPAD_5, testTag = "num_5"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("6", HidKeyCodes.KEYPAD_6, testTag = "num_6"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("+", HidKeyCodes.KEYPAD_PLUS, testTag = "num_plus"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeycapButton(KeyDef("1", HidKeyCodes.KEYPAD_1, testTag = "num_1"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("2", HidKeyCodes.KEYPAD_2, testTag = "num_2"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("3", HidKeyCodes.KEYPAD_3, testTag = "num_3"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "num_bksp"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeycapButton(KeyDef("0", HidKeyCodes.KEYPAD_0, testTag = "num_0"), Modifier.weight(2f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef(".", HidKeyCodes.KEYPAD_DOT, testTag = "num_dot"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("↵", HidKeyCodes.KEYPAD_ENTER, isSpecial = true, testTag = "num_enter"), Modifier.weight(1f), 46.dp, onPress = onKeyPress)
            }
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    modifier: Modifier = Modifier,
    testTag: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (accent) CyanAccent.copy(alpha = 0.5f) else DarkSurfaceBorder),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) CyanAccent.copy(alpha = 0.16f) else KeycapDefault,
            contentColor = if (accent) CyanAccent else Color.White
        ),
        modifier = modifier.height(44.dp).testTag(testTag)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
