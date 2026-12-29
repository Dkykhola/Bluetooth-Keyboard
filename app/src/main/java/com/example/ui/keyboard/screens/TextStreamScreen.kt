package com.example.ui.keyboard.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.MacroShortcut
import com.example.bluetooth.TypingSpeed
import com.example.ui.keyboard.KeyboardUiState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText

@Composable
fun TextStreamScreen(
    uiState: KeyboardUiState,
    onTextChanged: (String) -> Unit,
    onTransmitBatch: () -> Unit,
    onClearText: () -> Unit,
    onToggleLiveTyping: () -> Unit,
    onSetSpeed: (TypingSpeed) -> Unit,
    onSendMacro: (MacroShortcut) -> Unit,
    modifier: Modifier = Modifier
) {
    val macros = listOf(
        MacroShortcut("copy", "Ctrl + C", "Copy", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_C, "Clipboard"),
        MacroShortcut("paste", "Ctrl + V", "Paste", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_V, "Clipboard"),
        MacroShortcut("undo", "Ctrl + Z", "Undo", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_Z, "Edit"),
        MacroShortcut("redo", "Ctrl + Y", "Redo", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_Y, "Edit"),
        MacroShortcut("select_all", "Ctrl + A", "Select All", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_A, "Edit"),
        MacroShortcut("save", "Ctrl + S", "Save", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_S, "File"),
        MacroShortcut("find", "Ctrl + F", "Find", HidKeyCodes.MOD_LEFT_CTRL, HidKeyCodes.KEY_F, "Search"),
        MacroShortcut("alt_tab", "Alt + Tab", "Switch Window", HidKeyCodes.MOD_LEFT_ALT, HidKeyCodes.KEY_TAB, "System"),
        MacroShortcut("show_desktop", "Win + D", "Desktop", HidKeyCodes.MOD_LEFT_GUI, HidKeyCodes.KEY_D, "System"),
        MacroShortcut("lock_screen", "Win + L", "Lock Device", HidKeyCodes.MOD_LEFT_GUI, HidKeyCodes.KEY_L, "System"),
        MacroShortcut("task_mgr", "Ctrl+Shift+Esc", "Task Manager", (HidKeyCodes.MOD_LEFT_CTRL.toInt() or HidKeyCodes.MOD_LEFT_SHIFT.toInt()).toByte(), HidKeyCodes.KEY_ESC, "System"),
        MacroShortcut("close_win", "Alt + F4", "Close App", HidKeyCodes.MOD_LEFT_ALT, HidKeyCodes.KEY_F4, "System")
    )

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Typing Toggle Banner
        Surface(
            color = if (uiState.liveTypingEnabled) CyanAccent.copy(alpha = 0.12f) else DarkSurfaceBorder.copy(alpha = 0.3f),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (uiState.liveTypingEnabled) CyanAccent.copy(alpha = 0.4f) else DarkSurfaceBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Live Keystroke Mirror",
                        tint = if (uiState.liveTypingEnabled) CyanAccent else Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Live Keystroke Streaming",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (uiState.liveTypingEnabled)
                                "Real-time mode: Every key typed in the box below is beamed instantly over Bluetooth!"
                            else
                                "Batch mode: Type or paste full text, then tap 'Transmit' to send.",
                            fontSize = 11.sp,
                            color = KeycapSecondaryText
                        )
                    }
                }

                Switch(
                    checked = uiState.liveTypingEnabled,
                    onCheckedChange = { onToggleLiveTyping() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyanAccent,
                        checkedTrackColor = CyanAccent.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("switch_live_typing")
                )
            }
        }

        // Live Text Input Field
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Text Mirror & Transmitter",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                if (uiState.textToStream.isNotEmpty()) {
                    Text(
                        text = "${uiState.textToStream.length} chars",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyanAccent
                    )
                }
            }

            OutlinedTextField(
                value = uiState.textToStream,
                onValueChange = onTextChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("input_stream_text"),
                placeholder = {
                    Text(
                        text = if (uiState.liveTypingEnabled)
                            "Type here using phone keyboard (or voice typing) - transmits directly to your PC/Mac..."
                        else
                            "Paste passwords, links, or commands here to blast them to your computer...",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanAccent,
                    unfocusedBorderColor = DarkSurfaceBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = CyanAccent
                ),
                shape = RoundedCornerShape(10.dp)
            )

            // Progress bar if batch transmitting
            AnimatedVisibility(visible = uiState.isTransmittingBatch) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { uiState.batchProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = EmeraldConnected,
                        trackColor = DarkSurfaceBorder
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Transmitting keystrokes... ${(uiState.batchProgress * 100).toInt()}%",
                        fontSize = 10.sp,
                        color = EmeraldConnected
                    )
                }
            }
        }

        // Action Buttons: Send Batch, Clear, Speed Selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTransmitBatch,
                enabled = uiState.textToStream.isNotEmpty() && !uiState.isTransmittingBatch,
                modifier = Modifier
                    .weight(1.3f)
                    .height(44.dp)
                    .testTag("btn_transmit_batch"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Transmit",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = onClearText,
                enabled = uiState.textToStream.isNotEmpty(),
                modifier = Modifier
                    .weight(0.9f)
                    .height(44.dp)
                    .testTag("btn_clear_text"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurfaceBorder,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Clear", fontSize = 12.sp)
            }
        }

        // Speed Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Speed:",
                fontSize = 11.sp,
                color = KeycapSecondaryText,
                fontWeight = FontWeight.Medium
            )

            TypingSpeed.entries.forEach { speed ->
                val isSelected = uiState.typingSpeed == speed
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) CyanAccent.copy(alpha = 0.2f) else DarkSurfaceBorder.copy(alpha = 0.4f))
                        .border(
                            1.dp,
                            if (isSelected) CyanAccent else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSetSpeed(speed) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("speed_${speed.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speed.label,
                        fontSize = 10.sp,
                        color = if (isSelected) CyanAccent else Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Macro Shortcuts Deck
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Instant Desktop Shortcuts",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Grid of desktop shortcuts
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (chunk in macros.chunked(3)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (macro in chunk) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSendMacro(macro) }
                                    .testTag("macro_${macro.id}"),
                                color = KeycapDefault,
                                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = macro.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = macro.description,
                                        fontSize = 9.sp,
                                        color = KeycapSecondaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
