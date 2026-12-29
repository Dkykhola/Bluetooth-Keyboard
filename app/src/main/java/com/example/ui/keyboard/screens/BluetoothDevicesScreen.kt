package com.example.ui.keyboard.screens

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.bluetooth.BluetoothDeviceInfo
import com.example.bluetooth.ConnectionState
import com.example.ui.keyboard.KeyboardUiState
import com.example.ui.theme.AmberConnecting
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText
import com.example.ui.theme.RoseDisconnected

@Composable
fun BluetoothDevicesScreen(
    uiState: KeyboardUiState,
    onConnectDevice: (String) -> Unit,
    onDisconnectDevice: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onClearStatusMessage: () -> Unit,
    onShowPairingGuide: () -> Unit,
    onRequestPermissions: () -> Unit,
    onCancelConnection: () -> Unit = {},
    onUnpairDevice: (String) -> Unit = {},
    onRunShiftTest: () -> Unit = {},
    onReleaseAllKeys: () -> Unit = {},
    onClearLogs: () -> Unit = {},
    onOpenKeyboardSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
        // --- Live Status Feedback Banner ---
        if (!uiState.statusMessage.isNullOrBlank()) {
            Surface(
                color = when (uiState.connectionState) {
                    ConnectionState.CONNECTED -> EmeraldConnected.copy(alpha = 0.15f)
                    ConnectionState.CONNECTING -> AmberConnecting.copy(alpha = 0.15f)
                    else -> CyanAccent.copy(alpha = 0.12f)
                },
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    when (uiState.connectionState) {
                        ConnectionState.CONNECTED -> EmeraldConnected
                        ConnectionState.CONNECTING -> AmberConnecting
                        else -> CyanAccent.copy(alpha = 0.4f)
                    }
                ),
                modifier = Modifier.fillMaxWidth().testTag("banner_status_feedback")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.connectionState == ConnectionState.CONNECTING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = AmberConnecting
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (uiState.connectionState == ConnectionState.CONNECTED) EmeraldConnected else CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.statusMessage ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }

                    IconButton(
                        onClick = onClearStatusMessage,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // --- Connection Status Card ---
        Surface(
            color = if (uiState.connectionState == ConnectionState.CONNECTED)
                EmeraldConnected.copy(alpha = 0.12f)
            else if (uiState.isBluetoothEnabled)
                KeycapDefault
            else
                RoseDisconnected.copy(alpha = 0.15f),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (uiState.connectionState == ConnectionState.CONNECTED) EmeraldConnected else DarkSurfaceBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.connectionState == ConnectionState.CONNECTED)
                                Icons.Default.BluetoothConnected
                            else
                                Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = if (uiState.connectionState == ConnectionState.CONNECTED) EmeraldConnected else CyanAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = when (uiState.connectionState) {
                                    ConnectionState.CONNECTED -> "Active Keyboard Connection"
                                    ConnectionState.CONNECTING -> "Connecting to Device..."
                                    ConnectionState.DISCONNECTING -> "Disconnecting..."
                                    ConnectionState.DISCONNECTED -> "Bluetooth HID Ready"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                text = "This device is visible as: \"${uiState.localDeviceName}\"",
                                fontSize = 11.sp,
                                color = CyanAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Primary Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Make Discoverable Button
                    Button(
                        onClick = {
                            val discoverableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                            }
                            if (context is Activity) {
                                context.startActivity(discoverableIntent)
                            }
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(40.dp)
                            .testTag("btn_make_discoverable"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black)
                    ) {
                        Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Make Discoverable", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Scan Nearby Button
                    Button(
                        onClick = {
                            if (uiState.isScanning) onStopScan() else onStartScan()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("btn_scan_nearby"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceBorder, contentColor = Color.White)
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Stop Scan", fontSize = 11.sp)
                        } else {
                            Icon(imageVector = Icons.Default.BluetoothSearching, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Scan Nearby", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Direct System Bluetooth Settings Button
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            })
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("btn_open_system_bluetooth"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp), tint = CyanAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Open Android Bluetooth Settings", fontSize = 11.sp)
                }
            }
        }

        // --- Android Tablet & Device Pairing Guide Card ---
        Surface(
            color = Color(0xFF0D1424),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Connecting to an Android Tablet or PC",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "1. Tap 'Make Discoverable' at the top of this screen.\n" +
                            "2. On your Tablet: Open Settings → Bluetooth and tap \"${uiState.localDeviceName}\".\n" +
                            "3. Symbol / Shift fix (e.g. ##33 → 3##3): Forget this phone on your tablet, tap 'Reset' below, and re-pair once. Also turn OFF 'Sticky Keys' in Tablet Accessibility / Physical Keyboard settings and choose 'English (US)'.\n" +
                            "4. Background active: Stays connected when minimized until you tap Disconnect or close the app.",
                    color = KeycapSecondaryText,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // --- Section: Paired / Bonded Devices ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paired Devices (${uiState.bondedDevices.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                IconButton(onClick = onRefreshDevices, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
            }

            if (uiState.bondedDevices.isEmpty()) {
                Surface(
                    color = KeycapDefault,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Paired Devices Yet",
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Make Discoverable' above, or 'Scan Nearby' to find and pair your other device.",
                            color = KeycapSecondaryText,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                uiState.bondedDevices.forEach { device ->
                    val isThisConnecting = uiState.connectionState == ConnectionState.CONNECTING &&
                            (uiState.connectingAddress == device.address || uiState.connectedDevice?.address == device.address)
                    DeviceRowItem(
                        device = device,
                        isConnecting = isThisConnecting,
                        onConnect = { onConnectDevice(device.address) },
                        onDisconnect = onDisconnectDevice,
                        onCancel = onCancelConnection,
                        onUnpair = { onUnpairDevice(device.address) }
                    )
                }
            }
        }

        // --- Section: Nearby Discovered Devices (From Scan) ---
        if (uiState.discoveredDevices.isNotEmpty() || uiState.isScanning) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Nearby Discovered Devices (${uiState.discoveredDevices.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        )
                        if (uiState.isScanning) {
                            Spacer(modifier = Modifier.width(6.dp))
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = CyanAccent)
                        }
                    }

                    if (uiState.isScanning) {
                        OutlinedButton(
                            onClick = onStopScan,
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(12.dp), tint = RoseDisconnected)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", fontSize = 10.sp, color = RoseDisconnected)
                        }
                    }
                }

                uiState.discoveredDevices.forEach { device ->
                    val isThisConnecting = uiState.connectionState == ConnectionState.CONNECTING &&
                            uiState.connectingAddress == device.address
                    DeviceRowItem(
                        device = device,
                        isConnecting = isThisConnecting,
                        onConnect = { onConnectDevice(device.address) },
                        onDisconnect = onDisconnectDevice,
                        onCancel = onCancelConnection,
                        onUnpair = null
                    )
                }
            }
        }

        // --- Section: Live HID Packet Telemetry Inspector ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live HID Telemetry (${uiState.protocolLabel} • ${uiState.shiftReportMode.label})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                val avgLatency = if (uiState.lastLatencyMs > 0f) "%.1f ms".format(uiState.lastLatencyMs) else "—"
                Text(
                    text = avgLatency,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold
                )
            }

            // 1-tap Diagnostic Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onRunShiftTest,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp).testTag("btn_test_shift_seq")
                ) {
                    Text("Test ##33", fontSize = 11.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onReleaseAllKeys,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp).testTag("btn_unstick_keys")
                ) {
                    Text("Unstick Keys", fontSize = 11.sp, color = Color.White)
                }
                OutlinedButton(
                    onClick = onOpenKeyboardSettings,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp).testTag("btn_open_shift_settings")
                ) {
                    Text("Shift Mode", fontSize = 11.sp, color = Color.White)
                }
                OutlinedButton(
                    onClick = onClearLogs,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("btn_clear_hid_logs")
                ) {
                    Text("Clear", fontSize = 10.sp, color = Color.Gray)
                }
            }

            Surface(
                color = Color(0xFF070B12),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                if (uiState.keystrokeLogs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Press any key or tap 'Test ##33' to inspect live HID packets...",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.keystrokeLogs.take(25).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (log.meta.isNotEmpty()) "${log.meta} " else "",
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = log.keyName,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = log.hexReport,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = KeycapSecondaryText
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (log.isSuccess) "%.0fms".format(log.latencyMs) else "FAIL",
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (log.isSuccess) EmeraldConnected else RoseDisconnected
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

@Composable
private fun DeviceRowItem(
    device: BluetoothDeviceInfo,
    isConnecting: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onCancel: () -> Unit = {},
    onUnpair: (() -> Unit)? = null
) {
    Surface(
        color = KeycapDefault,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (device.isConnected) EmeraldConnected else DarkSurfaceBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when (device.deviceType) {
                    "Computer" -> Icons.Default.Computer
                    "Phone / Tablet" -> Icons.Default.PhoneAndroid
                    "Smart TV / Audio" -> Icons.Default.Tv
                    else -> Icons.Default.DeviceHub
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (device.isConnected) EmeraldConnected.copy(alpha = 0.2f) else DarkSurfaceBorder,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (device.isConnected) EmeraldConnected else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = device.name,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${device.deviceType} • ${device.address}${if (!device.isBonded) " (Unpaired)" else ""}",
                        color = KeycapSecondaryText,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (device.isConnected) {
                Button(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDisconnected.copy(alpha = 0.2f), contentColor = RoseDisconnected),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(34.dp).testTag("btn_disconnect_${device.address.replace(":", "")}")
                ) {
                    Text("Disconnect", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            } else if (isConnecting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AmberConnecting)
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceBorder, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp).testTag("btn_cancel_connect")
                    ) {
                        Text("Cancel", fontSize = 10.sp)
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (device.isBonded && onUnpair != null) {
                        OutlinedButton(
                            onClick = onUnpair,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                            modifier = Modifier.height(34.dp).testTag("btn_unpair_${device.address.replace(":", "")}"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Reset", fontSize = 10.sp)
                        }
                    }

                    Button(
                        onClick = onConnect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (device.isBonded) CyanAccent else EmeraldConnected,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(34.dp).testTag("btn_connect_${device.address.replace(":", "")}")
                    ) {
                        Text(
                            text = if (device.isBonded) "Connect" else "Pair & Connect",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
