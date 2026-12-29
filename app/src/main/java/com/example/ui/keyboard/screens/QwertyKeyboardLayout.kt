package com.example.ui.keyboard.screens

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef
import com.example.bluetooth.KeyboardPlatform
import com.example.bluetooth.KeyboardScale
import com.example.ui.keyboard.KeyboardUiState
import com.example.ui.keyboard.components.KeycapButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText

@Composable
fun QwertyKeyboardLayout(
    uiState: KeyboardUiState,
    onKeyPress: (KeyDef) -> Unit,
    onKeyHold: (KeyDef) -> Unit,
    onKeyRelease: () -> Unit,
    onToggleFnRow: () -> Unit,
    onToggleNavCluster: () -> Unit,
    onClearModifiers: () -> Unit,
    onSelectPlatform: (KeyboardPlatform) -> Unit = {},
    onToggleAndroidSymbolMode: () -> Unit = {},
    onToggleKeyboardOnlyMode: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isCompact = isLandscape || uiState.isKeyboardOnlyMode

    // Base key heights tuned down so keys fit on phone screens in landscape & portrait
    val baseKeyHeight = if (isCompact) 28.dp else 33.dp
    val baseToolbarHeight = if (isCompact) 26.dp else 30.dp

    // Apply the active scale multiplier (via preset or custom slider)
    val multiplier = uiState.customHeightScale
    val keyHeight = (baseKeyHeight.value * multiplier).dp
    val toolbarHeight = (baseToolbarHeight.value * multiplier).coerceAtLeast(24f).dp
    val arrowHalfHeight = (keyHeight.value * 0.44f).dp
    val rowSpacing = if (isCompact) 2.dp else 3.dp
    val containerPadding = if (isCompact) 3.dp else 5.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
            .padding(containerPadding)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(rowSpacing)
    ) {
        // Platform Switcher & Quick Toolbar
        TopPlatformAndUtilityToolbar(
            uiState = uiState,
            height = toolbarHeight,
            onKeyPress = onKeyPress,
            onToggleFnRow = onToggleFnRow,
            onToggleNavCluster = onToggleNavCluster,
            onSelectPlatform = onSelectPlatform,
            onToggleKeyboardOnlyMode = onToggleKeyboardOnlyMode,
            onOpenSettings = onOpenSettings
        )

        if (uiState.keyboardPlatform == KeyboardPlatform.ANDROID) {
            // ==========================================
            // ANDROID KEYBOARD LAYOUT (Streamlined Mobile)
            // Unnecessary PC keys removed for clean phone typing
            // ==========================================
            if (uiState.isAndroidSymbolMode) {
                // Android Symbols Layout (?123)
                AndroidSymbolsRow1(height = keyHeight, onKeyPress = onKeyPress)
                AndroidSymbolsRow2(height = keyHeight, onKeyPress = onKeyPress)
                AndroidSymbolsRow3(height = keyHeight, onKeyPress = onKeyPress)
                AndroidSymbolsRow4(
                    height = keyHeight,
                    onKeyPress = onKeyPress,
                    onToggleSymbolMode = onToggleAndroidSymbolMode
                )
                AndroidSymbolsSpaceRow(
                    uiState = uiState,
                    height = keyHeight,
                    onKeyPress = onKeyPress,
                    onKeyHold = onKeyHold,
                    onKeyRelease = onKeyRelease,
                    onToggleSymbolMode = onToggleAndroidSymbolMode
                )
            } else {
                // Standard Android Letter Layout
                AndroidNumbersRow(height = keyHeight, onKeyPress = onKeyPress)
                AndroidQwertyRow(height = keyHeight, onKeyPress = onKeyPress)
                AndroidHomeRow(height = keyHeight, onKeyPress = onKeyPress)
                AndroidBottomRow(
                    uiState = uiState,
                    height = keyHeight,
                    onKeyPress = onKeyPress
                )
                AndroidSpaceRow(
                    uiState = uiState,
                    height = keyHeight,
                    onKeyPress = onKeyPress,
                    onKeyHold = onKeyHold,
                    onKeyRelease = onKeyRelease,
                    onToggleSymbolMode = onToggleAndroidSymbolMode
                )
            }
        } else {
            // ==========================================
            // WINDOWS PC KEYBOARD LAYOUT (Full 104-Key)
            // Desktop keys: Win, AltGr, F1-F12, Nav cluster, etc.
            // ==========================================

            // Function Row (F1 - F12)
            AnimatedVisibility(
                visible = uiState.isFnRowVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                WindowsFunctionRow(
                    height = if (isCompact) 25.dp else 29.dp,
                    onKeyPress = onKeyPress
                )
            }

            // Navigation Cluster Row (Insert, Delete, Home, End, PgUp, PgDn, PrtSc)
            AnimatedVisibility(
                visible = uiState.isNavClusterVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                WindowsNavigationClusterRow(
                    height = if (isCompact) 26.dp else 30.dp,
                    onKeyPress = onKeyPress
                )
            }

            // Row 1: Numbers & Symbols
            WindowsNumberRow(
                height = keyHeight,
                onKeyPress = onKeyPress
            )

            // Row 2: QWERTY + Brackets
            WindowsQwertyRow(
                height = keyHeight,
                onKeyPress = onKeyPress
            )

            // Row 3: ASDFGHJKL + Caps, Semi, Quote, Enter
            WindowsHomeRow(
                uiState = uiState,
                height = keyHeight,
                onKeyPress = onKeyPress
            )

            // Row 4: Shift, ZXCVBNM, Slash, Shift
            WindowsBottomLetterRow(
                uiState = uiState,
                height = keyHeight,
                onKeyPress = onKeyPress
            )

            // Row 5: Ctrl, Win, Alt, Space, AltGr, Arrows
            WindowsSpaceAndNavigationRow(
                uiState = uiState,
                height = keyHeight,
                arrowHalfHeight = arrowHalfHeight,
                onKeyPress = onKeyPress,
                onKeyHold = onKeyHold,
                onKeyRelease = onKeyRelease
            )
        }
    }
}

/**
 * Top bar containing 1-tap Android vs Windows layout switch pill,
 * host-specific shortcuts, Copy/Paste, Size adjuster, and Fullscreen.
 */
@Composable
private fun TopPlatformAndUtilityToolbar(
    uiState: KeyboardUiState,
    height: Dp,
    onKeyPress: (KeyDef) -> Unit,
    onToggleFnRow: () -> Unit,
    onToggleNavCluster: () -> Unit,
    onSelectPlatform: (KeyboardPlatform) -> Unit,
    onToggleKeyboardOnlyMode: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?
) {
    val isAndroid = uiState.keyboardPlatform == KeyboardPlatform.ANDROID

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1-Tap Platform Switcher Pill: [🤖 Android | 🪟 Win]
        Row(
            modifier = Modifier
                .height(height)
                .clip(RoundedCornerShape(6.dp))
                .background(KeycapDefault)
                .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(6.dp))
                .padding(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Android button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isAndroid) CyanAccent.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onSelectPlatform(KeyboardPlatform.ANDROID) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("tab_switch_android"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = if (isAndroid) CyanAccent else Color.Gray,
                        modifier = Modifier.padding(end = 3.dp).height(12.dp)
                    )
                    Text(
                        text = "Android",
                        fontSize = 10.sp,
                        fontWeight = if (isAndroid) FontWeight.Bold else FontWeight.Normal,
                        color = if (isAndroid) Color.White else Color.Gray
                    )
                }
            }

            // Windows button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (!isAndroid) CyanAccent.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onSelectPlatform(KeyboardPlatform.WINDOWS) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("tab_switch_windows"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Window,
                        contentDescription = null,
                        tint = if (!isAndroid) CyanAccent else Color.Gray,
                        modifier = Modifier.padding(end = 3.dp).height(12.dp)
                    )
                    Text(
                        text = "Windows",
                        fontSize = 10.sp,
                        fontWeight = if (!isAndroid) FontWeight.Bold else FontWeight.Normal,
                        color = if (!isAndroid) Color.White else Color.Gray
                    )
                }
            }
        }

        if (isAndroid) {
            // Android host controls: ◀ Back, 🏠 Home, 🔲 Apps, 🔍 Search
            KeycapButton(
                keyDef = KeyDef("◀ Back", HidKeyCodes.KEY_ESC, isSpecial = true, testTag = "key_android_back"),
                modifier = Modifier.weight(1.1f),
                height = height,
                onPress = onKeyPress
            )
            KeycapButton(
                keyDef = KeyDef("🏠 Home", HidKeyCodes.KEY_HOME, isSpecial = true, testTag = "key_android_home"),
                modifier = Modifier.weight(1.1f),
                height = height,
                onPress = onKeyPress
            )
            KeycapButton(
                keyDef = KeyDef("🔲 Apps", HidKeyCodes.KEY_TAB, modifierFlag = HidKeyCodes.MOD_LEFT_ALT, isSpecial = true, testTag = "key_android_recents"),
                modifier = Modifier.weight(1.0f),
                height = height,
                onPress = onKeyPress
            )
            KeycapButton(
                keyDef = KeyDef("🔍 Search", HidKeyCodes.KEY_S, modifierFlag = HidKeyCodes.MOD_LEFT_GUI, isSpecial = true, testTag = "key_android_search"),
                modifier = Modifier.weight(1.1f),
                height = height,
                onPress = onKeyPress
            )
        } else {
            // Windows desktop controls: ESC, TAB, F-ROW toggle, NAV toggle
            KeycapButton(
                keyDef = KeyDef("ESC", HidKeyCodes.KEY_ESC, isSpecial = true, testTag = "key_quick_esc"),
                modifier = Modifier.weight(1.0f),
                height = height,
                onPress = onKeyPress
            )
            KeycapButton(
                keyDef = KeyDef("TAB", HidKeyCodes.KEY_TAB, isSpecial = true, testTag = "key_quick_tab"),
                modifier = Modifier.weight(1.0f),
                height = height,
                onPress = onKeyPress
            )
            KeycapButton(
                keyDef = KeyDef("F-ROW", 0, isSpecial = true, testTag = "key_toggle_fn"),
                modifier = Modifier.weight(1.0f),
                height = height,
                isActiveModifier = uiState.isFnRowVisible,
                onPress = { onToggleFnRow() }
            )
            KeycapButton(
                keyDef = KeyDef("NAV", 0, isSpecial = true, testTag = "key_toggle_nav"),
                modifier = Modifier.weight(0.9f),
                height = height,
                isActiveModifier = uiState.isNavClusterVisible,
                onPress = { onToggleNavCluster() }
            )
        }

        // Copy / Paste
        KeycapButton(
            keyDef = KeyDef("COPY", HidKeyCodes.KEY_C, modifierFlag = HidKeyCodes.MOD_LEFT_CTRL, isSpecial = true, testTag = "key_copy"),
            modifier = Modifier.weight(0.9f),
            height = height,
            onPress = onKeyPress
        )
        KeycapButton(
            keyDef = KeyDef("PASTE", HidKeyCodes.KEY_V, modifierFlag = HidKeyCodes.MOD_LEFT_CTRL, isSpecial = true, testTag = "key_paste"),
            modifier = Modifier.weight(0.9f),
            height = height,
            onPress = onKeyPress
        )

        // Screen Fit & Key Size Button
        if (onOpenSettings != null) {
            val scalePct = (uiState.customHeightScale * 100).toInt()
            KeycapButton(
                keyDef = KeyDef(
                    label = "📏 $scalePct%",
                    keyCode = 0,
                    isSpecial = true,
                    testTag = "key_quick_settings"
                ),
                modifier = Modifier.weight(1.1f),
                height = height,
                onPress = { onOpenSettings() }
            )
        }

        // Fullscreen / Landscape Focus Mode toggle
        if (onToggleKeyboardOnlyMode != null) {
            KeycapButton(
                keyDef = KeyDef(
                    label = if (uiState.isKeyboardOnlyMode) "NORM" else "FULL",
                    keyCode = 0,
                    isSpecial = true,
                    testTag = "key_toggle_full"
                ),
                modifier = Modifier.weight(0.9f),
                height = height,
                isActiveModifier = uiState.isKeyboardOnlyMode,
                onPress = { onToggleKeyboardOnlyMode() }
            )
        }
    }
}

// =========================================================================
// ANDROID KEYBOARD ROWS (Mobile optimized, 10 keys per row, wide spacebar)
// =========================================================================

@Composable
private fun AndroidNumbersRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val numbers = listOf(
            KeyDef("1", HidKeyCodes.KEY_1),
            KeyDef("2", HidKeyCodes.KEY_2),
            KeyDef("3", HidKeyCodes.KEY_3),
            KeyDef("4", HidKeyCodes.KEY_4),
            KeyDef("5", HidKeyCodes.KEY_5),
            KeyDef("6", HidKeyCodes.KEY_6),
            KeyDef("7", HidKeyCodes.KEY_7),
            KeyDef("8", HidKeyCodes.KEY_8),
            KeyDef("9", HidKeyCodes.KEY_9),
            KeyDef("0", HidKeyCodes.KEY_0),
            KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "key_android_backspace")
        )
        numbers.forEach { key ->
            val weight = if (key.keyCode == HidKeyCodes.KEY_BACKSPACE) 1.5f else 1.0f
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(weight),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun AndroidQwertyRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val row = listOf(
            KeyDef("Q", HidKeyCodes.KEY_Q),
            KeyDef("W", HidKeyCodes.KEY_W),
            KeyDef("E", HidKeyCodes.KEY_E),
            KeyDef("R", HidKeyCodes.KEY_R),
            KeyDef("T", HidKeyCodes.KEY_T),
            KeyDef("Y", HidKeyCodes.KEY_Y),
            KeyDef("U", HidKeyCodes.KEY_U),
            KeyDef("I", HidKeyCodes.KEY_I),
            KeyDef("O", HidKeyCodes.KEY_O),
            KeyDef("P", HidKeyCodes.KEY_P)
        )
        row.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun AndroidHomeRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        // Slight padding on edges for clean mobile staggered feel
        Spacer(modifier = Modifier.weight(0.5f))
        val letters = listOf(
            KeyDef("A", HidKeyCodes.KEY_A),
            KeyDef("S", HidKeyCodes.KEY_S),
            KeyDef("D", HidKeyCodes.KEY_D),
            KeyDef("F", HidKeyCodes.KEY_F),
            KeyDef("G", HidKeyCodes.KEY_G),
            KeyDef("H", HidKeyCodes.KEY_H),
            KeyDef("J", HidKeyCodes.KEY_J),
            KeyDef("K", HidKeyCodes.KEY_K),
            KeyDef("L", HidKeyCodes.KEY_L)
        )
        letters.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }
        Spacer(modifier = Modifier.weight(0.5f))
    }
}

@Composable
private fun AndroidBottomRow(
    uiState: KeyboardUiState,
    height: Dp,
    onKeyPress: (KeyDef) -> Unit
) {
    val isShiftActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_SHIFT.toInt()) != 0

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        // Shift Key
        KeycapButton(
            keyDef = KeyDef("⇧", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT, isModifier = true, isSpecial = true, testTag = "key_android_shift"),
            modifier = Modifier.weight(1.5f),
            height = height,
            isActiveModifier = isShiftActive,
            onPress = onKeyPress
        )

        val letters = listOf(
            KeyDef("Z", HidKeyCodes.KEY_Z),
            KeyDef("X", HidKeyCodes.KEY_X),
            KeyDef("C", HidKeyCodes.KEY_C),
            KeyDef("V", HidKeyCodes.KEY_V),
            KeyDef("B", HidKeyCodes.KEY_B),
            KeyDef("N", HidKeyCodes.KEY_N),
            KeyDef("M", HidKeyCodes.KEY_M),
            KeyDef(",", HidKeyCodes.KEY_COMMA),
            KeyDef(".", HidKeyCodes.KEY_DOT)
        )
        letters.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }

        // Delete / Backspace
        KeycapButton(
            keyDef = KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "key_android_bottom_backspace"),
            modifier = Modifier.weight(1.5f),
            height = height,
            onPress = onKeyPress
        )
    }
}

@Composable
private fun AndroidSpaceRow(
    uiState: KeyboardUiState,
    height: Dp,
    onKeyPress: (KeyDef) -> Unit,
    onKeyHold: (KeyDef) -> Unit,
    onKeyRelease: () -> Unit,
    onToggleSymbolMode: () -> Unit
) {
    val isCtrlActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0
    val isAltActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_ALT.toInt()) != 0

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ?123 Symbol Mode Switcher
        KeycapButton(
            keyDef = KeyDef("?123", 0, isSpecial = true, testTag = "key_android_toggle_symbols"),
            modifier = Modifier.weight(1.4f),
            height = height,
            onPress = { onToggleSymbolMode() }
        )

        KeycapButton(
            keyDef = KeyDef("Ctrl", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_CTRL, isModifier = true, isSpecial = true, testTag = "key_android_ctrl"),
            modifier = Modifier.weight(1.1f),
            height = height,
            isActiveModifier = isCtrlActive,
            onPress = onKeyPress
        )

        KeycapButton(
            keyDef = KeyDef("Alt", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_ALT, isModifier = true, isSpecial = true, testTag = "key_android_alt"),
            modifier = Modifier.weight(1.1f),
            height = height,
            isActiveModifier = isAltActive,
            onPress = onKeyPress
        )

        // Extra Wide Touch Spacebar!
        KeycapButton(
            keyDef = KeyDef("Space", HidKeyCodes.KEY_SPACE, isSpecial = false, testTag = "key_android_space"),
            modifier = Modifier.weight(4.8f),
            height = height,
            onPress = onKeyPress,
            onHold = onKeyHold,
            onRelease = onKeyRelease
        )

        // Android Back Button
        KeycapButton(
            keyDef = KeyDef("◀", HidKeyCodes.KEY_ESC, isSpecial = true, testTag = "key_android_space_esc"),
            modifier = Modifier.weight(1.1f),
            height = height,
            onPress = onKeyPress
        )

        // Android Return / Enter Key
        KeycapButton(
            keyDef = KeyDef("↵ Enter", HidKeyCodes.KEY_ENTER, isSpecial = true, testTag = "key_android_enter"),
            modifier = Modifier.weight(1.8f),
            height = height,
            onPress = onKeyPress
        )
    }
}

// Android ?123 Symbol Layout Rows
@Composable
private fun AndroidSymbolsRow1(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val syms = listOf(
            KeyDef("1", HidKeyCodes.KEY_1),
            KeyDef("2", HidKeyCodes.KEY_2),
            KeyDef("3", HidKeyCodes.KEY_3),
            KeyDef("4", HidKeyCodes.KEY_4),
            KeyDef("5", HidKeyCodes.KEY_5),
            KeyDef("6", HidKeyCodes.KEY_6),
            KeyDef("7", HidKeyCodes.KEY_7),
            KeyDef("8", HidKeyCodes.KEY_8),
            KeyDef("9", HidKeyCodes.KEY_9),
            KeyDef("0", HidKeyCodes.KEY_0),
            KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "key_sym_top_backspace")
        )
        syms.forEach { key ->
            val weight = if (key.keyCode == HidKeyCodes.KEY_BACKSPACE) 1.5f else 1.0f
            KeycapButton(keyDef = key, modifier = Modifier.weight(weight), height = height, onPress = onKeyPress)
        }
    }
}

@Composable
private fun AndroidSymbolsRow2(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val syms = listOf(
            KeyDef("@", HidKeyCodes.KEY_2, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("#", HidKeyCodes.KEY_3, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("$", HidKeyCodes.KEY_4, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("%", HidKeyCodes.KEY_5, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("&", HidKeyCodes.KEY_7, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("*", HidKeyCodes.KEYPAD_ASTERISK),
            KeyDef("-", HidKeyCodes.KEY_MINUS),
            KeyDef("+", HidKeyCodes.KEYPAD_PLUS),
            KeyDef("(", HidKeyCodes.KEY_9, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef(")", HidKeyCodes.KEY_0, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT)
        )
        syms.forEach { key ->
            KeycapButton(keyDef = key, modifier = Modifier.weight(1f), height = height, onPress = onKeyPress)
        }
    }
}

@Composable
private fun AndroidSymbolsRow3(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val syms = listOf(
            KeyDef("!", HidKeyCodes.KEY_1, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("\"", HidKeyCodes.KEY_APOSTROPHE, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("'", HidKeyCodes.KEY_APOSTROPHE),
            KeyDef(":", HidKeyCodes.KEY_SEMICOLON, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef(";", HidKeyCodes.KEY_SEMICOLON),
            KeyDef("/", HidKeyCodes.KEY_SLASH),
            KeyDef("?", HidKeyCodes.KEY_SLASH, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("=", HidKeyCodes.KEY_EQUAL),
            KeyDef("_", HidKeyCodes.KEY_MINUS, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("~", HidKeyCodes.KEY_GRAVE, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT)
        )
        syms.forEach { key ->
            KeycapButton(keyDef = key, modifier = Modifier.weight(1f), height = height, onPress = onKeyPress)
        }
    }
}

@Composable
private fun AndroidSymbolsRow4(
    height: Dp,
    onKeyPress: (KeyDef) -> Unit,
    onToggleSymbolMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        // Return to ABC letters
        KeycapButton(
            keyDef = KeyDef("ABC", 0, isSpecial = true, testTag = "key_sym_row4_abc"),
            modifier = Modifier.weight(1.5f),
            height = height,
            onPress = { onToggleSymbolMode() }
        )

        val syms = listOf(
            KeyDef("<", HidKeyCodes.KEY_COMMA, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef(">", HidKeyCodes.KEY_DOT, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("[", HidKeyCodes.KEY_LEFT_BRACKET),
            KeyDef("]", HidKeyCodes.KEY_RIGHT_BRACKET),
            KeyDef("{", HidKeyCodes.KEY_LEFT_BRACKET, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("}", HidKeyCodes.KEY_RIGHT_BRACKET, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT),
            KeyDef("\\", HidKeyCodes.KEY_BACKSLASH)
        )
        syms.forEach { key ->
            KeycapButton(keyDef = key, modifier = Modifier.weight(1f), height = height, onPress = onKeyPress)
        }

        KeycapButton(
            keyDef = KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "key_sym_row4_backspace"),
            modifier = Modifier.weight(1.5f),
            height = height,
            onPress = onKeyPress
        )
    }
}

@Composable
private fun AndroidSymbolsSpaceRow(
    uiState: KeyboardUiState,
    height: Dp,
    onKeyPress: (KeyDef) -> Unit,
    onKeyHold: (KeyDef) -> Unit,
    onKeyRelease: () -> Unit,
    onToggleSymbolMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KeycapButton(
            keyDef = KeyDef("ABC", 0, isSpecial = true, testTag = "key_sym_space_abc"),
            modifier = Modifier.weight(1.5f),
            height = height,
            onPress = { onToggleSymbolMode() }
        )

        KeycapButton(
            keyDef = KeyDef("Space", HidKeyCodes.KEY_SPACE, isSpecial = false),
            modifier = Modifier.weight(5.5f),
            height = height,
            onPress = onKeyPress,
            onHold = onKeyHold,
            onRelease = onKeyRelease
        )

        KeycapButton(
            keyDef = KeyDef("◀ Back", HidKeyCodes.KEY_ESC, isSpecial = true),
            modifier = Modifier.weight(1.5f),
            height = height,
            onPress = onKeyPress
        )

        KeycapButton(
            keyDef = KeyDef("↵ Enter", HidKeyCodes.KEY_ENTER, isSpecial = true),
            modifier = Modifier.weight(1.8f),
            height = height,
            onPress = onKeyPress
        )
    }
}

// =========================================================================
// WINDOWS PC KEYBOARD ROWS (Full Desktop 104-Key Layout)
// =========================================================================

@Composable
private fun WindowsFunctionRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val fKeys = listOf(
            KeyDef("F1", HidKeyCodes.KEY_F1),
            KeyDef("F2", HidKeyCodes.KEY_F2),
            KeyDef("F3", HidKeyCodes.KEY_F3),
            KeyDef("F4", HidKeyCodes.KEY_F4),
            KeyDef("F5", HidKeyCodes.KEY_F5),
            KeyDef("F6", HidKeyCodes.KEY_F6),
            KeyDef("F7", HidKeyCodes.KEY_F7),
            KeyDef("F8", HidKeyCodes.KEY_F8),
            KeyDef("F9", HidKeyCodes.KEY_F9),
            KeyDef("F10", HidKeyCodes.KEY_F10),
            KeyDef("F11", HidKeyCodes.KEY_F11),
            KeyDef("F12", HidKeyCodes.KEY_F12)
        )
        fKeys.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun WindowsNavigationClusterRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val navKeys = listOf(
            KeyDef("INS", HidKeyCodes.KEY_INSERT),
            KeyDef("HOME", HidKeyCodes.KEY_HOME),
            KeyDef("PG UP", HidKeyCodes.KEY_PAGE_UP),
            KeyDef("DEL", HidKeyCodes.KEY_DELETE),
            KeyDef("END", HidKeyCodes.KEY_END),
            KeyDef("PG DN", HidKeyCodes.KEY_PAGE_DOWN),
            KeyDef("PRTSC", HidKeyCodes.KEY_PRINT_SCREEN)
        )
        navKeys.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun WindowsNumberRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val row1 = listOf(
            KeyDef("`", HidKeyCodes.KEY_GRAVE, secondaryLabel = "~"),
            KeyDef("1", HidKeyCodes.KEY_1, secondaryLabel = "!"),
            KeyDef("2", HidKeyCodes.KEY_2, secondaryLabel = "@"),
            KeyDef("3", HidKeyCodes.KEY_3, secondaryLabel = "#"),
            KeyDef("4", HidKeyCodes.KEY_4, secondaryLabel = "$"),
            KeyDef("5", HidKeyCodes.KEY_5, secondaryLabel = "%"),
            KeyDef("6", HidKeyCodes.KEY_6, secondaryLabel = "^"),
            KeyDef("7", HidKeyCodes.KEY_7, secondaryLabel = "&"),
            KeyDef("8", HidKeyCodes.KEY_8, secondaryLabel = "*"),
            KeyDef("9", HidKeyCodes.KEY_9, secondaryLabel = "("),
            KeyDef("0", HidKeyCodes.KEY_0, secondaryLabel = ")"),
            KeyDef("-", HidKeyCodes.KEY_MINUS, secondaryLabel = "_"),
            KeyDef("=", HidKeyCodes.KEY_EQUAL, secondaryLabel = "+"),
            KeyDef("⌫", HidKeyCodes.KEY_BACKSPACE, isSpecial = true, testTag = "key_backspace")
        )

        row1.forEach { key ->
            val weight = if (key.keyCode == HidKeyCodes.KEY_BACKSPACE) 1.5f else 1f
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(weight),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun WindowsQwertyRow(height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val row2 = listOf(
            KeyDef("Tab", HidKeyCodes.KEY_TAB, isSpecial = true),
            KeyDef("Q", HidKeyCodes.KEY_Q),
            KeyDef("W", HidKeyCodes.KEY_W),
            KeyDef("E", HidKeyCodes.KEY_E),
            KeyDef("R", HidKeyCodes.KEY_R),
            KeyDef("T", HidKeyCodes.KEY_T),
            KeyDef("Y", HidKeyCodes.KEY_Y),
            KeyDef("U", HidKeyCodes.KEY_U),
            KeyDef("I", HidKeyCodes.KEY_I),
            KeyDef("O", HidKeyCodes.KEY_O),
            KeyDef("P", HidKeyCodes.KEY_P),
            KeyDef("[", HidKeyCodes.KEY_LEFT_BRACKET, secondaryLabel = "{"),
            KeyDef("]", HidKeyCodes.KEY_RIGHT_BRACKET, secondaryLabel = "}"),
            KeyDef("\\", HidKeyCodes.KEY_BACKSLASH, secondaryLabel = "|")
        )

        row2.forEach { key ->
            val weight = if (key.keyCode == HidKeyCodes.KEY_TAB) 1.4f else 1f
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(weight),
                height = height,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun WindowsHomeRow(uiState: KeyboardUiState, height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val row3 = listOf(
            KeyDef("Caps", HidKeyCodes.KEY_CAPS_LOCK, isSpecial = true, testTag = "key_caps"),
            KeyDef("A", HidKeyCodes.KEY_A),
            KeyDef("S", HidKeyCodes.KEY_S),
            KeyDef("D", HidKeyCodes.KEY_D),
            KeyDef("F", HidKeyCodes.KEY_F),
            KeyDef("G", HidKeyCodes.KEY_G),
            KeyDef("H", HidKeyCodes.KEY_H),
            KeyDef("J", HidKeyCodes.KEY_J),
            KeyDef("K", HidKeyCodes.KEY_K),
            KeyDef("L", HidKeyCodes.KEY_L),
            KeyDef(";", HidKeyCodes.KEY_SEMICOLON, secondaryLabel = ":"),
            KeyDef("'", HidKeyCodes.KEY_APOSTROPHE, secondaryLabel = "\""),
            KeyDef("Enter", HidKeyCodes.KEY_ENTER, isSpecial = true, testTag = "key_enter")
        )

        row3.forEach { key ->
            val weight = when (key.keyCode) {
                HidKeyCodes.KEY_CAPS_LOCK -> 1.5f
                HidKeyCodes.KEY_ENTER -> 1.8f
                else -> 1f
            }
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(weight),
                height = height,
                isActiveModifier = key.keyCode == HidKeyCodes.KEY_CAPS_LOCK && uiState.isCapsLock,
                onPress = onKeyPress
            )
        }
    }
}

@Composable
private fun WindowsBottomLetterRow(uiState: KeyboardUiState, height: Dp, onKeyPress: (KeyDef) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        val isShiftActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_SHIFT.toInt()) != 0

        KeycapButton(
            keyDef = KeyDef("Shift", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_SHIFT, isModifier = true, isSpecial = true, testTag = "key_left_shift"),
            modifier = Modifier.weight(1.8f),
            height = height,
            isActiveModifier = isShiftActive,
            onPress = onKeyPress
        )

        val letters = listOf(
            KeyDef("Z", HidKeyCodes.KEY_Z),
            KeyDef("X", HidKeyCodes.KEY_X),
            KeyDef("C", HidKeyCodes.KEY_C),
            KeyDef("V", HidKeyCodes.KEY_V),
            KeyDef("B", HidKeyCodes.KEY_B),
            KeyDef("N", HidKeyCodes.KEY_N),
            KeyDef("M", HidKeyCodes.KEY_M),
            KeyDef(",", HidKeyCodes.KEY_COMMA, secondaryLabel = "<"),
            KeyDef(".", HidKeyCodes.KEY_DOT, secondaryLabel = ">"),
            KeyDef("/", HidKeyCodes.KEY_SLASH, secondaryLabel = "?")
        )

        letters.forEach { key ->
            KeycapButton(
                keyDef = key,
                modifier = Modifier.weight(1f),
                height = height,
                onPress = onKeyPress
            )
        }

        KeycapButton(
            keyDef = KeyDef("Shift", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_RIGHT_SHIFT, isModifier = true, isSpecial = true, testTag = "key_right_shift"),
            modifier = Modifier.weight(1.8f),
            height = height,
            isActiveModifier = isShiftActive,
            onPress = onKeyPress
        )
    }
}

@Composable
private fun WindowsSpaceAndNavigationRow(
    uiState: KeyboardUiState,
    height: Dp,
    arrowHalfHeight: Dp,
    onKeyPress: (KeyDef) -> Unit,
    onKeyHold: (KeyDef) -> Unit,
    onKeyRelease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isCtrlActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0
        val isWinActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_GUI.toInt()) != 0
        val isAltActive = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_LEFT_ALT.toInt()) != 0

        KeycapButton(
            keyDef = KeyDef("Ctrl", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_CTRL, isModifier = true, isSpecial = true, testTag = "key_ctrl"),
            modifier = Modifier.weight(1.2f),
            height = height,
            isActiveModifier = isCtrlActive,
            onPress = onKeyPress
        )

        KeycapButton(
            keyDef = KeyDef("Win", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_GUI, isModifier = true, isSpecial = true, testTag = "key_win"),
            modifier = Modifier.weight(1.2f),
            height = height,
            isActiveModifier = isWinActive,
            onPress = onKeyPress
        )

        KeycapButton(
            keyDef = KeyDef("Alt", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_LEFT_ALT, isModifier = true, isSpecial = true, testTag = "key_alt"),
            modifier = Modifier.weight(1.2f),
            height = height,
            isActiveModifier = isAltActive,
            onPress = onKeyPress
        )

        KeycapButton(
            keyDef = KeyDef("Space", HidKeyCodes.KEY_SPACE, isSpecial = false, testTag = "key_space"),
            modifier = Modifier.weight(4.0f),
            height = height,
            onPress = onKeyPress,
            onHold = onKeyHold,
            onRelease = onKeyRelease
        )

        KeycapButton(
            keyDef = KeyDef("AltGr", HidKeyCodes.KEY_NONE, modifierFlag = HidKeyCodes.MOD_RIGHT_ALT, isModifier = true, isSpecial = true, testTag = "key_altgr"),
            modifier = Modifier.weight(1.2f),
            height = height,
            isActiveModifier = (uiState.activeModifiers.toInt() and HidKeyCodes.MOD_RIGHT_ALT.toInt()) != 0,
            onPress = onKeyPress
        )

        // Arrow cluster: Left, Up/Down column, Right
        KeycapButton(
            keyDef = KeyDef("◀", HidKeyCodes.KEY_LEFT_ARROW, isSpecial = true, testTag = "key_arrow_left"),
            modifier = Modifier.weight(1.1f),
            height = height,
            onPress = onKeyPress,
            onHold = onKeyHold,
            onRelease = onKeyRelease
        )

        Column(
            modifier = Modifier.weight(1.1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            KeycapButton(
                keyDef = KeyDef("▲", HidKeyCodes.KEY_UP_ARROW, isSpecial = true, testTag = "key_arrow_up"),
                modifier = Modifier.fillMaxWidth(),
                height = arrowHalfHeight,
                onPress = onKeyPress,
                onHold = onKeyHold,
                onRelease = onKeyRelease
            )
            KeycapButton(
                keyDef = KeyDef("▼", HidKeyCodes.KEY_DOWN_ARROW, isSpecial = true, testTag = "key_arrow_down"),
                modifier = Modifier.fillMaxWidth(),
                height = arrowHalfHeight,
                onPress = onKeyPress,
                onHold = onKeyHold,
                onRelease = onKeyRelease
            )
        }

        KeycapButton(
            keyDef = KeyDef("▶", HidKeyCodes.KEY_RIGHT_ARROW, isSpecial = true, testTag = "key_arrow_right"),
            modifier = Modifier.weight(1.1f),
            height = height,
            onPress = onKeyPress,
            onHold = onKeyHold,
            onRelease = onKeyRelease
        )
    }
}
