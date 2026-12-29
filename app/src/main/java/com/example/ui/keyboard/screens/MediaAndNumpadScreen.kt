package com.example.ui.keyboard.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef
import com.example.ui.keyboard.components.KeycapButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText

@Composable
fun MediaAndNumpadScreen(
    onSendMediaKey: (Short) -> Unit,
    onKeyPress: (KeyDef) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Section 1: Media Player Controls ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Media & Volume Controller",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Volume Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaDeckButton(
                    title = "Mute",
                    icon = Icons.Default.VolumeMute,
                    testTag = "btn_media_mute",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_VOLUME_MUTE) }

                MediaDeckButton(
                    title = "Vol -",
                    icon = Icons.Default.VolumeDown,
                    testTag = "btn_media_voldown",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_VOLUME_DOWN) }

                MediaDeckButton(
                    title = "Vol +",
                    icon = Icons.Default.VolumeUp,
                    testTag = "btn_media_volup",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_VOLUME_UP) }
            }

            // Playback Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaDeckButton(
                    title = "Prev",
                    icon = Icons.Default.FastRewind,
                    testTag = "btn_media_prev",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_SCAN_PREV) }

                MediaDeckButton(
                    title = "Play/Pause",
                    icon = Icons.Default.PlayArrow,
                    testTag = "btn_media_playpause",
                    highlight = true,
                    modifier = Modifier.weight(1.3f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_PLAY_PAUSE) }

                MediaDeckButton(
                    title = "Next",
                    icon = Icons.Default.FastForward,
                    testTag = "btn_media_next",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_SCAN_NEXT) }
            }

            // Screen Brightness Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaDeckButton(
                    title = "Dimmer",
                    icon = Icons.Default.WbSunny,
                    testTag = "btn_brightness_down",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_BRIGHTNESS_DOWN) }

                MediaDeckButton(
                    title = "Brighter",
                    icon = Icons.Default.WbSunny,
                    testTag = "btn_brightness_up",
                    modifier = Modifier.weight(1f)
                ) { onSendMediaKey(HidKeyCodes.CONSUMER_BRIGHTNESS_UP) }
            }
        }

        // --- Section 2: Presentation Clicker ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Presentation Remote (PowerPoint / Keynote / Slides)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onKeyPress(KeyDef("Prev Slide", HidKeyCodes.KEY_PAGE_UP)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("btn_slide_prev"),
                    colors = ButtonDefaults.buttonColors(containerColor = KeycapDefault),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "◀ Prev Slide", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onKeyPress(KeyDef("Next Slide", HidKeyCodes.KEY_PAGE_DOWN)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("btn_slide_next"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Next Slide ▶", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaDeckButton(
                    title = "Start (F5)",
                    icon = Icons.Default.PresentToAll,
                    testTag = "btn_slide_start",
                    modifier = Modifier.weight(1f)
                ) { onKeyPress(KeyDef("F5", HidKeyCodes.KEY_F5)) }

                MediaDeckButton(
                    title = "Black (B)",
                    icon = Icons.Default.Stop,
                    testTag = "btn_slide_black",
                    modifier = Modifier.weight(1f)
                ) { onKeyPress(KeyDef("B", HidKeyCodes.KEY_B)) }

                MediaDeckButton(
                    title = "Exit (Esc)",
                    icon = Icons.Default.Stop,
                    testTag = "btn_slide_exit",
                    modifier = Modifier.weight(1f)
                ) { onKeyPress(KeyDef("Esc", HidKeyCodes.KEY_ESC)) }
            }
        }

        // --- Section 3: Dedicated Full Numpad ---
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Mechanical Numpad",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Row 1: NumLock, /, *, -
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeycapButton(KeyDef("Num", HidKeyCodes.KEYPAD_NUM_LOCK, isSpecial = true), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("/", HidKeyCodes.KEYPAD_SLASH), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("*", HidKeyCodes.KEYPAD_ASTERISK), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("-", HidKeyCodes.KEYPAD_MINUS), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
            }

            // Row 2: 7, 8, 9, +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeycapButton(KeyDef("7", HidKeyCodes.KEYPAD_7), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("8", HidKeyCodes.KEYPAD_8), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("9", HidKeyCodes.KEYPAD_9), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("+", HidKeyCodes.KEYPAD_PLUS), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
            }

            // Row 3: 4, 5, 6, ⌫
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeycapButton(KeyDef("4", HidKeyCodes.KEYPAD_4), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("5", HidKeyCodes.KEYPAD_5), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("6", HidKeyCodes.KEYPAD_6), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
            }

            // Row 4: 1, 2, 3, Enter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeycapButton(KeyDef("1", HidKeyCodes.KEYPAD_1), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("2", HidKeyCodes.KEYPAD_2), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("3", HidKeyCodes.KEYPAD_3), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("Enter", HidKeyCodes.KEYPAD_ENTER, isSpecial = true), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
            }

            // Row 5: 0 (wide), .
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeycapButton(KeyDef("0", HidKeyCodes.KEYPAD_0), Modifier.weight(2.05f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef(".", HidKeyCodes.KEYPAD_DOT), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
                KeycapButton(KeyDef("Esc", HidKeyCodes.KEY_ESC, isSpecial = true), Modifier.weight(1f), 48.dp, onPress = onKeyPress)
            }
        }
    }
}

@Composable
private fun MediaDeckButton(
    title: String,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(
                1.dp,
                if (highlight) CyanAccent else DarkSurfaceBorder,
                RoundedCornerShape(10.dp)
            )
            .testTag(testTag),
        color = if (highlight) CyanAccent.copy(alpha = 0.2f) else KeycapDefault,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (highlight) CyanAccent else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlight) CyanAccent else Color.White
            )
        }
    }
}
