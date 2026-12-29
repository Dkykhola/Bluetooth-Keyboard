package com.example.ui.link

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.link.LinkState
import com.example.ui.theme.AmberConnecting
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText
import com.example.ui.theme.RoseDisconnected

@Composable
fun LinkDevicesScreen(
    uiState: LinkAppUiState,
    onConnectBluetooth: (String) -> Unit,
    onConnectWifi: (String) -> Unit,
    onCancelConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefreshPaired: () -> Unit,
    onTestHash33: () -> Unit,
    onTestAllSymbols: () -> Unit,
    onClearLogs: () -> Unit,
    onClearStatus: () -> Unit,
    onSwitchToTabletMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var wifiIpInput by remember(uiState.lastWifiIp) { mutableStateOf(uiState.lastWifiIp) }
    val isConnected = uiState.linkState == LinkState.CONNECTED
    val isConnecting = uiState.linkState == LinkState.CONNECTING

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Status Banner
        if (!uiState.statusMessage.isNullOrBlank()) {
            Surface(
                color = when (uiState.linkState) {
                    LinkState.CONNECTED -> EmeraldConnected.copy(alpha = 0.14f)
                    LinkState.CONNECTING -> AmberConnecting.copy(alpha = 0.14f)
                    else -> CyanAccent.copy(alpha = 0.1f)
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    when (uiState.linkState) {
                        LinkState.CONNECTED -> EmeraldConnected
                        LinkState.CONNECTING -> AmberConnecting
                        else -> CyanAccent.copy(alpha = 0.4f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        if (isConnecting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AmberConnecting)
                        } else {
                            Icon(
                                imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isConnected) EmeraldConnected else CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(uiState.statusMessage, fontSize = 12.sp, color = Color.White)
                    }
                    if (isConnecting) {
                        OutlinedButton(
                            onClick = onCancelConnect,
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Cancel", fontSize = 10.sp, color = Color.White)
                        }
                    } else {
                        IconButton(onClick = onClearStatus, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.Gray, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Connected Peer Summary
        if (isConnected) {
            Surface(
                color = EmeraldConnected.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldConnected),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Linked: ${uiState.connectedPeerName ?: "Tablet"}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${uiState.activeTransport?.label ?: "Link"} • Exact UTF-8 delivery active",
                            fontSize = 11.sp,
                            color = EmeraldConnected
                        )
                    }
                    Button(
                        onClick = onDisconnect,
                        colors = ButtonDefaults.buttonColors(containerColor = RoseDisconnected.copy(alpha = 0.2f), contentColor = RoseDisconnected),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_link_disconnect")
                    ) {
                        Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Disconnect", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick Guide Card
        Surface(
            color = Color(0xFF0D1424),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "How Phone ↔ Tablet Link Works",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.5.sp
                    )
                    OutlinedButton(
                        onClick = onSwitchToTabletMode,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("btn_switch_to_tablet")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tablet Mode", fontSize = 10.sp, color = CyanAccent)
                    }
                }
                Text(
                    text = "1. Install this same app on your tablet and pick 'Tablet — Keyboard Receiver'.\n" +
                        "2. On your tablet, enable & select 'BT Link Keyboard'.\n" +
                        "3. Connect below via Bluetooth (no Wi-Fi needed!) OR enter the tablet's Wi-Fi IP.\n" +
                        "4. Every symbol (# @ $ % & * + ? ~ { }) is delivered directly as exact UTF-8 text — zero Shift bugs!",
                    fontSize = 11.sp,
                    color = KeycapSecondaryText,
                    lineHeight = 16.sp
                )
            }
        }

        // Option A: Bluetooth SPP Link
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bluetooth Link (Paired Devices)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefreshPaired, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh paired devices", tint = CyanAccent, modifier = Modifier.size(17.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                })
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(13.dp), tint = CyanAccent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pair", fontSize = 10.sp, color = Color.White)
                    }
                }
            }

            if (uiState.pairedDevices.isEmpty()) {
                Surface(
                    color = KeycapDefault,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No paired devices yet. Tap 'Pair' to pair your phone and tablet in Bluetooth Settings once, then tap Refresh.",
                        fontSize = 11.sp,
                        color = KeycapSecondaryText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                uiState.pairedDevices.forEach { dev ->
                    val isThisPeer = isConnected && uiState.connectedPeerAddress == dev.address
                    Surface(
                        color = KeycapDefault,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isThisPeer) EmeraldConnected else DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(if (isThisPeer) EmeraldConnected.copy(alpha = 0.2f) else DarkSurfaceBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.TabletAndroid,
                                        contentDescription = null,
                                        tint = if (isThisPeer) EmeraldConnected else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(dev.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(dev.address, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = KeycapSecondaryText)
                                }
                            }
                            if (isThisPeer) {
                                Text("LINKED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldConnected)
                            } else {
                                Button(
                                    onClick = { onConnectBluetooth(dev.address) },
                                    enabled = !isConnecting,
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp).testTag("btn_bt_link_${dev.address.replace(":", "")}")
                                ) {
                                    Text("Link", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Option B: Wi-Fi / Hotspot Direct TCP Link
        Surface(
            color = KeycapDefault,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DarkSurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wi-Fi / Hotspot Direct Link", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = wifiIpInput,
                        onValueChange = { wifiIpInput = it },
                        singleLine = true,
                        placeholder = { Text("Tablet IP (e.g. 192.168.1.25)", fontSize = 11.sp, color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = DarkSurfaceBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("input_wifi_ip")
                    )

                    Button(
                        onClick = { onConnectWifi(wifiIpInput) },
                        enabled = wifiIpInput.isNotBlank() && !isConnecting,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(50.dp).testTag("btn_connect_wifi")
                    ) {
                        Text("Connect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Delivery Telemetry + 1-Tap Tests
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Delivery Telemetry", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    text = if (uiState.lastLatencyMs > 0f) "%.1f ms RTT".format(uiState.lastLatencyMs) else "—",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccent
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onTestHash33,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp).testTag("btn_link_test_hash33")
                ) {
                    Text("Test ##33", fontSize = 11.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onTestAllSymbols,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp).testTag("btn_link_test_symbols")
                ) {
                    Text("Test All Symbols", fontSize = 11.sp, color = Color.White)
                }
                OutlinedButton(
                    onClick = onClearLogs,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Clear", fontSize = 10.sp, color = Color.Gray)
                }
            }

            Surface(
                color = Color(0xFF070B12),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DarkSurfaceBorder),
                modifier = Modifier.fillMaxWidth().height(130.dp)
            ) {
                if (uiState.linkLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(130.dp), contentAlignment = Alignment.Center) {
                        Text("Tap any key or 'Test ##33' to verify live ACK delivery...", fontSize = 11.sp, color = Color.Gray, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.linkLogs.take(20).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${log.direction} ${log.label} ${log.detail}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (log.isError) RoseDisconnected else if (log.direction == "RX") EmeraldConnected else CyanAccent
                                )
                                Text(
                                    text = log.status,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (log.isError) RoseDisconnected else EmeraldConnected
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
