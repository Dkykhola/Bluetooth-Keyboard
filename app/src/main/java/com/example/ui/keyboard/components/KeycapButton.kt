package com.example.ui.keyboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.KeyDef
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapActiveModifier
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText
import com.example.ui.theme.KeycapSpecial
import com.example.ui.theme.KeycapText

@Composable
fun KeycapButton(
    keyDef: KeyDef,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    isActiveModifier: Boolean = false,
    onPress: (KeyDef) -> Unit,
    onHold: ((KeyDef) -> Unit)? = null,
    onRelease: (() -> Unit)? = null
) {
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        label = "keycap_scale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            isActiveModifier -> KeycapActiveModifier
            isPressed -> CyanAccent.copy(alpha = 0.35f)
            keyDef.isSpecial -> KeycapSpecial
            else -> KeycapDefault
        },
        label = "keycap_bg"
    )

    val borderColor = when {
        isActiveModifier -> CyanAccent
        isPressed -> CyanAccent
        else -> DarkSurfaceBorder
    }

    val isUltraCompact = height < 30.dp
    val isCompactHeight = height < 40.dp
    val cornerRadius = when {
        isUltraCompact -> 4.dp
        isCompactHeight -> 6.dp
        else -> 8.dp
    }
    val verticalPadding = if (isUltraCompact) 0.dp else if (isCompactHeight) 1.dp else 2.dp

    val currentOnPress by androidx.compose.runtime.rememberUpdatedState(onPress)
    val currentOnHold by androidx.compose.runtime.rememberUpdatedState(onHold)
    val currentOnRelease by androidx.compose.runtime.rememberUpdatedState(onRelease)

    Surface(
        modifier = modifier
            .height(height)
            .scale(scale)
            .testTag(keyDef.testTag)
            .pointerInput(keyDef) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        currentOnPress(keyDef)
                        val released = tryAwaitRelease()
                        isPressed = false
                        if (released) {
                            currentOnRelease?.invoke()
                        }
                    },
                    onLongPress = {
                        currentOnHold?.invoke(keyDef)
                    }
                )
            },
        shape = RoundedCornerShape(cornerRadius),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isUltraCompact || isPressed) 0.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isPressed) 0.15f else 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 2.dp, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (keyDef.secondaryLabel != null && !isUltraCompact) {
                    Text(
                        text = keyDef.secondaryLabel,
                        fontSize = if (isCompactHeight) 7.5.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActiveModifier) Color.White.copy(alpha = 0.9f) else KeycapSecondaryText,
                        lineHeight = if (isCompactHeight) 8.sp else 10.sp
                    )
                }

                Text(
                    text = keyDef.label,
                    fontSize = when {
                        keyDef.label.length > 5 -> if (isUltraCompact) 7.5.sp else if (isCompactHeight) 8.5.sp else 10.sp
                        keyDef.label.length > 3 -> if (isUltraCompact) 8.5.sp else if (isCompactHeight) 9.5.sp else 11.sp
                        else -> if (isUltraCompact) 10.5.sp else if (isCompactHeight) 11.5.sp else 13.sp
                    },
                    fontWeight = if (keyDef.isSpecial || isActiveModifier) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    color = if (isActiveModifier) Color.White else KeycapText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
