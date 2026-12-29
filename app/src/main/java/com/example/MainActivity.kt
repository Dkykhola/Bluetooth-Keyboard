package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluetooth.KeyboardPlatform
import com.example.link.DeviceRole
import com.example.link.LinkState
import com.example.ui.keyboard.components.KeyboardSettingsDialog
import com.example.ui.keyboard.screens.QwertyKeyboardLayout
import com.example.ui.keyboard.screens.TextStreamScreen
import com.example.ui.link.LinkDevicesScreen
import com.example.ui.link.LinkPhoneHeader
import com.example.ui.link.LinkPhoneTabBar
import com.example.ui.link.LinkViewModel
import com.example.ui.link.NumpadAndActionsScreen
import com.example.ui.link.PhoneTab
import com.example.ui.link.RoleSelectorScreen
import com.example.ui.link.TabletReceiverScreen
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                CompanionKeyboardApp()
            }
        }
    }
}

@Composable
fun CompanionKeyboardApp(
    viewModel: LinkViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? ComponentActivity

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.refreshPairedAndInfo()
        if (uiState.deviceRole == DeviceRole.TABLET_RECEIVER) {
            viewModel.startListening()
        }
    }

    LaunchedEffect(Unit) {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            } else {
                add(Manifest.permission.BLUETOOTH)
                add(Manifest.permission.BLUETOOTH_ADMIN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    BackHandler {
        when {
            uiState.showSizeDialog -> viewModel.toggleShowSizeDialog(false)
            uiState.deviceRole == DeviceRole.PHONE_SENDER && uiState.isKeyboardOnlyMode -> viewModel.setKeyboardOnlyMode(false)
            uiState.deviceRole == DeviceRole.PHONE_SENDER && uiState.selectedTab != PhoneTab.KEYBOARD -> viewModel.setTab(PhoneTab.KEYBOARD)
            else -> activity?.moveTaskToBack(true) // Keep Bluetooth/Wi-Fi link alive in background
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DarkBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (uiState.deviceRole) {
                DeviceRole.UNSET -> {
                    RoleSelectorScreen(onSelectRole = { viewModel.selectRole(it) })
                }

                DeviceRole.TABLET_RECEIVER -> {
                    TabletReceiverScreen(
                        uiState = uiState,
                        onStartListening = { viewModel.startListening() },
                        onDisconnect = { viewModel.disconnect() },
                        onRefreshInfo = { viewModel.refreshPairedAndInfo() },
                        onClearPreview = { viewModel.clearReceivedPreview() },
                        onSwitchRole = { viewModel.selectRole(DeviceRole.PHONE_SENDER) },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                DeviceRole.PHONE_SENDER -> {
                    val keyboardUiState = uiState.toKeyboardUiState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(if (uiState.isKeyboardOnlyMode) 4.dp else 6.dp)
                    ) {
                        if (uiState.isKeyboardOnlyMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DarkSurface)
                                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(
                                                if (uiState.linkState == LinkState.CONNECTED) EmeraldConnected else CyanAccent,
                                                CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.connectedPeerName ?: "Keyboard Focus",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.lastLatencyMs > 0f) "%.0fms".format(uiState.lastLatencyMs) else "—",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyanAccent
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CyanAccent.copy(alpha = 0.15f))
                                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .clickable {
                                                val next = if (uiState.keyboardPlatform == KeyboardPlatform.ANDROID) KeyboardPlatform.WINDOWS else KeyboardPlatform.ANDROID
                                                viewModel.setKeyboardPlatform(next)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("btn_focus_toggle_platform")
                                    ) {
                                        Text(
                                            text = if (uiState.keyboardPlatform == KeyboardPlatform.ANDROID) "Android" else "Windows",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CyanAccent
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.toggleShowSizeDialog(true) }, modifier = Modifier.size(30.dp).testTag("btn_focus_settings")) {
                                        Icon(Icons.Default.Tune, contentDescription = "Settings", tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { viewModel.toggleHaptics() }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Vibration, contentDescription = "Haptics", tint = if (uiState.hapticsEnabled) CyanAccent else Color.Gray, modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(onClick = { viewModel.toggleKeyboardOnlyMode() }, modifier = Modifier.size(30.dp).testTag("btn_exit_keyboard_only")) {
                                        Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Focus", tint = CyanAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            LinkPhoneHeader(
                                uiState = uiState,
                                onQuickLinkClick = { viewModel.setTab(PhoneTab.LINK) },
                                onToggleHaptics = { viewModel.toggleHaptics() },
                                onToggleKeyboardOnly = { viewModel.toggleKeyboardOnlyMode() },
                                onShowSettings = { viewModel.toggleShowSizeDialog(true) },
                                onSwitchRole = { viewModel.resetRolePicker() }
                            )
                            LinkPhoneTabBar(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = { viewModel.setTab(it) }
                            )
                        }

                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            when (uiState.selectedTab) {
                                PhoneTab.KEYBOARD -> {
                                    QwertyKeyboardLayout(
                                        uiState = keyboardUiState,
                                        onKeyPress = { viewModel.onKeyPress(it) },
                                        onKeyHold = { viewModel.onKeyPress(it) },
                                        onKeyRelease = {},
                                        onToggleFnRow = { viewModel.toggleFnRow() },
                                        onToggleNavCluster = { viewModel.toggleNavCluster() },
                                        onClearModifiers = { viewModel.clearModifiers() },
                                        onSelectPlatform = { viewModel.setKeyboardPlatform(it) },
                                        onToggleAndroidSymbolMode = { viewModel.toggleAndroidSymbolMode() },
                                        onToggleKeyboardOnlyMode = { viewModel.toggleKeyboardOnlyMode() },
                                        onOpenSettings = { viewModel.toggleShowSizeDialog(true) }
                                    )
                                }

                                PhoneTab.FAST_TEXT -> {
                                    TextStreamScreen(
                                        uiState = keyboardUiState,
                                        onTextChanged = { viewModel.onTextStreamInputChange(it) },
                                        onTransmitBatch = { viewModel.transmitBatchText() },
                                        onClearText = { viewModel.clearTextStream() },
                                        onToggleLiveTyping = { viewModel.toggleLiveTyping() },
                                        onSetSpeed = { viewModel.setTypingSpeed(it) },
                                        onSendMacro = { viewModel.sendMacro(it) }
                                    )
                                }

                                PhoneTab.NUMPAD -> {
                                    NumpadAndActionsScreen(
                                        onKeyPress = { viewModel.onKeyPress(it) },
                                        onEditAction = { viewModel.sendEdit(it) },
                                        onKeyAction = { viewModel.sendKeyAction(it) }
                                    )
                                }

                                PhoneTab.LINK -> {
                                    LinkDevicesScreen(
                                        uiState = uiState,
                                        onConnectBluetooth = { viewModel.connectBluetooth(it) },
                                        onConnectWifi = { viewModel.connectWifi(it) },
                                        onCancelConnect = { viewModel.cancelConnect() },
                                        onDisconnect = { viewModel.disconnect() },
                                        onRefreshPaired = { viewModel.refreshPairedAndInfo() },
                                        onTestHash33 = { viewModel.sendSymbolTest() },
                                        onTestAllSymbols = { viewModel.sendAllSymbolsTest() },
                                        onClearLogs = { viewModel.clearLogs() },
                                        onClearStatus = { viewModel.clearStatus() },
                                        onSwitchToTabletMode = { viewModel.selectRole(DeviceRole.TABLET_RECEIVER) }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.showSizeDialog) {
                        KeyboardSettingsDialog(
                            uiState = keyboardUiState,
                            onSelectPlatform = { viewModel.setKeyboardPlatform(it) },
                            onSelectScale = { viewModel.setKeyboardScale(it) },
                            onSetCustomHeightScale = { viewModel.setCustomHeightScale(it) },
                            showLegacyHidControls = false,
                            onDismiss = { viewModel.toggleShowSizeDialog(false) }
                        )
                    }
                }
            }
        }
    }
}
