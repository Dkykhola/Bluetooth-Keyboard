package com.example.ui.keyboard.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText

@Composable
fun TouchpadScreen(
    onSendMotion: (Float, Float) -> Unit,
    onSendWheel: (Float) -> Unit,
    onSendMouseButton: (Byte, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var sensitivity by remember { mutableFloatStateOf(1.4f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Sensitivity Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Wireless Trackpad",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = "Sensitivity: ${"%.1f".format(sensitivity)}x",
                fontSize = 11.sp,
                color = KeycapSecondaryText
            )
        }

        Slider(
            value = sensitivity,
            onValueChange = { sensitivity = it },
            valueRange = 0.5f..3.0f,
            colors = SliderDefaults.colors(
                thumbColor = CyanAccent,
                activeTrackColor = CyanAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .testTag("slider_mouse_sensitivity")
        )

        // Main Trackpad Surface + Scroll Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .height(260.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Touch Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
                    .pointerInput(sensitivity) {
                        detectTapGestures(
                            onTap = {
                                // Tap = Left Click
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, true)
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, false)
                            },
                            onDoubleTap = {
                                // Double Tap = Double Click
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, true)
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, false)
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, true)
                                onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, false)
                            }
                        )
                    }
                    .pointerInput(sensitivity) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val dx = dragAmount.x * sensitivity
                            val dy = dragAmount.y * sensitivity
                            onSendMotion(dx, dy)
                        }
                    }
                    .testTag("touchpad_surface"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mouse,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Drag to Move Cursor\nTap to Left-Click",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.4f),
                        lineHeight = 14.sp
                    )
                }
            }

            // Scroll Wheel Strip
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceBorder.copy(alpha = 0.4f))
                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            // Invert dy for natural scrolling feel
                            val scrollDelta = -dragAmount.y * 0.4f
                            onSendWheel(scrollDelta)
                        }
                    }
                    .testTag("touchpad_scroll_strip"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "▲", color = CyanAccent, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "S\nC\nR\nO\nL\nL",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeycapSecondaryText,
                        lineHeight = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "▼", color = CyanAccent, fontSize = 12.sp)
                }
            }
        }

        // Dedicated Mouse Buttons: Left Click, Middle Click, Right Click
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, true)
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_LEFT, false)
                },
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .testTag("btn_mouse_left"),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Left Click", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Button(
                onClick = {
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_MIDDLE, true)
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_MIDDLE, false)
                },
                modifier = Modifier
                    .weight(0.9f)
                    .height(52.dp)
                    .testTag("btn_mouse_middle"),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceBorder, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Wheel", fontSize = 12.sp)
            }

            Button(
                onClick = {
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_RIGHT, true)
                    onSendMouseButton(HidKeyCodes.MOUSE_BTN_RIGHT, false)
                },
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .testTag("btn_mouse_right"),
                colors = ButtonDefaults.buttonColors(containerColor = KeycapDefault, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Right Click", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
