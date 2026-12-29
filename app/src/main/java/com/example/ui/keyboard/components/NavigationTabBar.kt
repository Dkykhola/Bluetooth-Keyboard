package com.example.ui.keyboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.KeyboardTab
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder

data class TabItem(
    val tab: KeyboardTab,
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun NavigationTabBar(
    selectedTab: KeyboardTab,
    onSelectTab: (KeyboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        TabItem(KeyboardTab.KEYBOARD, "Keyboard", Icons.Default.Keyboard, "tab_keyboard"),
        TabItem(KeyboardTab.TEXT_STREAM, "Fast Text", Icons.Default.Send, "tab_text_stream"),
        TabItem(KeyboardTab.MEDIA_NUMPAD, "Media/Pad", Icons.Default.Dialpad, "tab_media_numpad"),
        TabItem(KeyboardTab.TOUCHPAD, "Touchpad", Icons.Default.Mouse, "tab_touchpad"),
        TabItem(KeyboardTab.DEVICES, "Devices", Icons.Default.BluetoothSearching, "tab_devices")
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(14.dp))
            .padding(4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { item ->
            val isSelected = item.tab == selectedTab
            val bgTint by animateColorAsState(
                targetValue = if (isSelected) CyanAccent.copy(alpha = 0.2f) else Color.Transparent,
                label = "tab_bg"
            )
            val borderTint by animateColorAsState(
                targetValue = if (isSelected) CyanAccent else Color.Transparent,
                label = "tab_border"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else Color.Gray,
                label = "tab_color"
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgTint)
                    .border(1.dp, borderTint, RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(item.tab) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag(item.testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = if (isSelected) CyanAccent else Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.title,
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
