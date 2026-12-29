package com.example.ui.link

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.link.LinkState
import com.example.ui.theme.AmberConnecting
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected

@Composable
fun LinkPhoneHeader(
    uiState: LinkAppUiState,
    onQuickLinkClick: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleKeyboardOnly: () -> Unit,
    onShowSettings: () -> Unit,
    onSwitchRole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when (uiState.linkState) {
        LinkState.CONNECTED -> EmeraldConnected
        LinkState.CONNECTING -> AmberConnecting
        LinkState.LISTENING -> CyanAccent
        LinkState.IDLE -> Color.Gray
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = DarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DarkSurfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(20.dp))
                        .background(dotColor.copy(alpha = 0.14f))
                        .border(1.dp, dotColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .clickable { onQuickLinkClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("link_status_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(9.dp).background(dotColor, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (uiState.linkState) {
                            LinkState.CONNECTED -> uiState.connectedPeerName ?: "Linked"
                            LinkState.CONNECTING -> "Linking..."
                            LinkState.LISTENING -> "Listening"
                            LinkState.IDLE -> "Tap to Link"
                        },
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (uiState.lastLatencyMs > 0f) "%.0fms".format(uiState.lastLatencyMs) else "—",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyanAccent
                        )
                    }

                    IconButton(onClick = onShowSettings, modifier = Modifier.size(34.dp).testTag("btn_keyboard_settings")) {
                        Icon(Icons.Default.Tune, contentDescription = "Layout & Size", tint = CyanAccent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onToggleKeyboardOnly, modifier = Modifier.size(34.dp).testTag("btn_toggle_keyboard_only")) {
                        Icon(
                            imageVector = if (uiState.isKeyboardOnlyMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = "Focus Mode",
                            tint = if (uiState.isKeyboardOnlyMode) CyanAccent else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onToggleHaptics, modifier = Modifier.size(34.dp).testTag("haptic_toggle_button")) {
                        Icon(Icons.Default.Vibration, contentDescription = "Haptics", tint = if (uiState.hapticsEnabled) CyanAccent else Color.Gray, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onSwitchRole, modifier = Modifier.size(34.dp).testTag("btn_switch_role_header")) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Phone/Tablet Role", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            val hasMods = uiState.activeModifiers != HidKeyCodes.MOD_NONE || uiState.isCapsLock
            AnimatedVisibility(visible = hasMods) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ACTIVE:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0) ModTag("CTRL")
                    if ((uiState.activeModifiers.toInt() and (HidKeyCodes.MOD_LEFT_SHIFT.toInt() or HidKeyCodes.MOD_RIGHT_SHIFT.toInt())) != 0) ModTag("SHIFT")
                    if ((uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_ALT.toInt()) != 0) ModTag("ALT")
                    if (uiState.isCapsLock) ModTag("CAPS", AmberConnecting)
                }
            }
        }
    }
}

@Composable
private fun ModTag(text: String, color: Color = CyanAccent) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(text, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun LinkPhoneTabBar(
    selectedTab: PhoneTab,
    onSelectTab: (PhoneTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TabItem("Keyboard", Icons.Default.Keyboard, selectedTab == PhoneTab.KEYBOARD, Modifier.weight(1f), "tab_keyboard") { onSelectTab(PhoneTab.KEYBOARD) }
        TabItem("Fast Text", Icons.Default.Send, selectedTab == PhoneTab.FAST_TEXT, Modifier.weight(1f), "tab_fast_text") { onSelectTab(PhoneTab.FAST_TEXT) }
        TabItem("Numpad", Icons.Default.Dialpad, selectedTab == PhoneTab.NUMPAD, Modifier.weight(1f), "tab_numpad") { onSelectTab(PhoneTab.NUMPAD) }
        TabItem("Link", Icons.Default.Link, selectedTab == PhoneTab.LINK, Modifier.weight(1f), "tab_link") { onSelectTab(PhoneTab.LINK) }
    }
}

@Composable
private fun TabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CyanAccent.copy(alpha = 0.2f) else Color.Transparent)
            .border(1.dp, if (selected) CyanAccent else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) CyanAccent else Color.Gray, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) CyanAccent else Color.Gray,
            maxLines = 1
        )
    }
}
