package com.example.ui.keyboard.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import com.example.bluetooth.HidDescriptorProfile
import com.example.bluetooth.KeyboardPlatform
import com.example.bluetooth.KeyboardScale
import com.example.bluetooth.ShiftReportMode
import com.example.ui.keyboard.KeyboardUiState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText

@Composable
fun KeyboardSettingsDialog(
    uiState: KeyboardUiState,
    onSelectPlatform: (KeyboardPlatform) -> Unit,
    onSelectScale: (KeyboardScale) -> Unit,
    onSetCustomHeightScale: (Float) -> Unit,
    onSelectShiftMode: (ShiftReportMode) -> Unit = {},
    onSelectDescriptorProfile: (HidDescriptorProfile) -> Unit = {},
    showLegacyHidControls: Boolean = false,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .testTag("dialog_keyboard_settings"),
            color = DarkSurface,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Keyboard Layout & Screen Fit",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Section 1: Keyboard Platform / Host OS Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "1. Target Device Layout",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Choose Android to strip away unnecessary PC keys or Windows for full desktop typing.",
                        fontSize = 11.sp,
                        color = KeycapSecondaryText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Android option (Primary mobile option)
                        val isAndroid = uiState.keyboardPlatform == KeyboardPlatform.ANDROID
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPlatform(KeyboardPlatform.ANDROID) }
                                .testTag("btn_platform_android"),
                            color = if (isAndroid) CyanAccent.copy(alpha = 0.18f) else KeycapDefault,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isAndroid) CyanAccent else DarkSurfaceBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = if (isAndroid) CyanAccent else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Android Host",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isAndroid) Color.White else KeycapSecondaryText
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Mobile layout: ◀ Back, 🏠 Home, 🔲 Apps, 🔍 Search. Unneeded PC keys (F-keys, Win, AltGr, Ins, Del, PrtSc) removed for clean typing.",
                                    fontSize = 10.sp,
                                    color = KeycapSecondaryText,
                                    lineHeight = 13.sp
                                )
                            }
                        }

                        // Windows option
                        val isWin = uiState.keyboardPlatform == KeyboardPlatform.WINDOWS
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPlatform(KeyboardPlatform.WINDOWS) }
                                .testTag("btn_platform_windows"),
                            color = if (isWin) CyanAccent.copy(alpha = 0.18f) else KeycapDefault,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isWin) CyanAccent else DarkSurfaceBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Window,
                                        contentDescription = null,
                                        tint = if (isWin) CyanAccent else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Windows PC",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isWin) Color.White else KeycapSecondaryText
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Full desktop keys: Win key, AltGr, F1-F12 function row, Del, Ins, PrtSc & navigation cluster.",
                                    fontSize = 10.sp,
                                    color = KeycapSecondaryText,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }

                // Section 2: Key Height & Screen Fit Adjustment
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. Key Height & Phone Fit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyanAccent.copy(alpha = 0.15f))
                                .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${(uiState.customHeightScale * 100).toInt()}% Scale",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                        }
                    }

                    Text(
                        text = "Adjust key height from 60% to 180% to fit your screen in landscape or enlarge keys.",
                        fontSize = 11.sp,
                        color = KeycapSecondaryText
                    )

                    // Quick presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeyboardScale.entries.forEach { scale ->
                            val isSelected = (uiState.customHeightScale - scale.multiplier).let { kotlin.math.abs(it) < 0.05f }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSelectScale(scale)
                                    }
                                    .testTag("scale_${scale.name.lowercase()}"),
                                color = if (isSelected) CyanAccent.copy(alpha = 0.2f) else KeycapDefault,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) CyanAccent else DarkSurfaceBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = scale.label.substringBefore(" "),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CyanAccent else Color.White
                                    )
                                    Text(
                                        text = scale.label.substringAfter(" "),
                                        fontSize = 9.5.sp,
                                        color = KeycapSecondaryText
                                    )
                                }
                            }
                        }
                    }

                    // Continuous Slider for Fine-Tuning
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(KeycapDefault)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fine Slider Adjustment",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = if (uiState.customHeightScale < 0.80f) "Compact Fit" else if (uiState.customHeightScale > 1.30f) "Extra Large Keys" else "Balanced",
                                fontSize = 10.sp,
                                color = CyanAccent
                            )
                        }

                        Slider(
                            value = uiState.customHeightScale,
                            onValueChange = { onSetCustomHeightScale(it) },
                            valueRange = 0.60f..1.80f,
                            steps = 23,
                            modifier = Modifier.fillMaxWidth().testTag("slider_key_height"),
                            colors = SliderDefaults.colors(
                                thumbColor = CyanAccent,
                                activeTrackColor = CyanAccent,
                                inactiveTrackColor = DarkSurfaceBorder
                            )
                        )
                    }
                }

                if (showLegacyHidControls) {
                // Section 3: Shift Key Encoding Compatibility (legacy HID only)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "3. Shift & Symbol Encoding",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "If shifted symbols lag (e.g. ##33 types 3##3), try 'Keycode 0xE1' or 'Split'.",
                        fontSize = 10.5.sp,
                        color = KeycapSecondaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShiftReportMode.entries.forEach { mode ->
                            val isSelected = uiState.shiftReportMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectShiftMode(mode) }
                                    .testTag("shift_mode_${mode.name.lowercase()}"),
                                color = if (isSelected) CyanAccent.copy(alpha = 0.2f) else KeycapDefault,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) CyanAccent else DarkSurfaceBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CyanAccent else Color.White
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = uiState.shiftReportMode.subtitle,
                        fontSize = 10.sp,
                        color = CyanAccent.copy(alpha = 0.85f)
                    )
                }

                // Section 4: HID Descriptor Profile
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "4. Bluetooth HID Profile",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HidDescriptorProfile.entries.forEach { profile ->
                            val isSelected = uiState.descriptorProfile == profile
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDescriptorProfile(profile) }
                                    .testTag("hid_profile_${profile.name.lowercase()}"),
                                color = if (isSelected) CyanAccent.copy(alpha = 0.2f) else KeycapDefault,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) CyanAccent else DarkSurfaceBorder
                                )
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = profile.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CyanAccent else Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = profile.subtitle,
                                        fontSize = 9.5.sp,
                                        color = KeycapSecondaryText,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "After changing profile (or using Keycode 0xE1), tap Reset in Devices, forget on your tablet, and re-pair once.",
                        fontSize = 9.5.sp,
                        color = KeycapSecondaryText,
                        lineHeight = 12.sp
                    )
                }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().testTag("btn_apply_settings"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black)
                ) {
                    Text(text = "Apply & Close", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
