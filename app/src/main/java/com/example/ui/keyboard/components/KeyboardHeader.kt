package com.example.ui.keyboard.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.ConnectionState
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyboardPlatform
import com.example.ui.keyboard.KeyboardUiState
import com.example.ui.theme.AmberConnecting
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.RoseDisconnected

@Composable
fun KeyboardHeader(
    uiState: KeyboardUiState,
    onToggleHaptics: () -> Unit,
    onShowGuide: () -> Unit,
    onQuickConnectClick: () -> Unit,
    onToggleKeyboardOnly: (() -> Unit)? = null,
    onShowSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val statusColor = when (uiState.connectionState) {
        ConnectionState.CONNECTED -> EmeraldConnected
        ConnectionState.CONNECTING -> AmberConnecting
        ConnectionState.DISCONNECTING -> AmberConnecting
        ConnectionState.DISCONNECTED -> if (uiState.isBluetoothEnabled) CyanAccent else RoseDisconnected
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("keyboard_header"),
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Connection Status Chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .clickable { onQuickConnectClick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("connection_status_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .scale(if (uiState.connectionState == ConnectionState.CONNECTED) pulseScale else 1f)
                            .background(statusColor, CircleShape)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    val statusText = when (uiState.connectionState) {
                        ConnectionState.CONNECTED -> uiState.connectedDevice?.name ?: "Connected"
                        ConnectionState.CONNECTING -> "Connecting..."
                        ConnectionState.DISCONNECTING -> "Disconnecting..."
                        ConnectionState.DISCONNECTED -> if (uiState.isBluetoothEnabled) "Ready to Pair" else "BT Disabled"
                    }

                    Text(
                        text = statusText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Latency Indicator Chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Low Latency",
                        tint = CyanAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val latencyVal = if (uiState.lastLatencyMs > 0f) {
                        "%.1f ms".format(uiState.lastLatencyMs)
                    } else {
                        "<2.0 ms"
                    }
                    Text(
                        text = latencyVal,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = CyanAccent
                    )
                }

                // Layout & Scale Indicator Badge
                val isAndroid = uiState.keyboardPlatform == KeyboardPlatform.ANDROID
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (isAndroid) CyanAccent.copy(alpha = 0.5f) else DarkSurfaceBorder, RoundedCornerShape(20.dp))
                        .clickable { onShowSettings?.invoke() }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isAndroid) Icons.Default.PhoneAndroid else Icons.Default.Window,
                        contentDescription = null,
                        tint = if (isAndroid) CyanAccent else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isAndroid) "Android" else "Windows",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isAndroid) CyanAccent else Color.White
                    )
                }

                // Action icons: Layout, Settings, Fullscreen, Haptics & Help
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onShowSettings != null) {
                        IconButton(
                            onClick = onShowSettings,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_keyboard_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Keyboard Size and Layout Settings",
                                tint = CyanAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (onToggleKeyboardOnly != null) {
                        IconButton(
                            onClick = onToggleKeyboardOnly,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_toggle_keyboard_only")
                        ) {
                            Icon(
                                imageVector = if (uiState.isKeyboardOnlyMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "Toggle Keyboard Only Mode",
                                tint = if (uiState.isKeyboardOnlyMode) CyanAccent else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleHaptics,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("haptic_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "Toggle Haptics",
                            tint = if (uiState.hapticsEnabled) CyanAccent else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onShowGuide,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("pairing_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Pairing Guide",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Active Modifiers Bar (if sticky Shift, Ctrl, Alt, or Win are held)
            val hasActiveModifiers = uiState.activeModifiers != HidKeyCodes.MOD_NONE || uiState.isCapsLock
            AnimatedVisibility(visible = hasActiveModifiers) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HELD:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )

                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0) {
                        ModifierBadge("CTRL")
                    }
                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_SHIFT.toInt()) != 0) {
                        ModifierBadge("SHIFT")
                    }
                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_ALT.toInt()) != 0) {
                        ModifierBadge("ALT")
                    }
                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_GUI.toInt()) != 0) {
                        ModifierBadge("WIN / CMD")
                    }
                    if (uiState.isCapsLock) {
                        ModifierBadge("CAPS LOCK", color = AmberConnecting)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModifierBadge(text: String, color: Color = CyanAccent) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
