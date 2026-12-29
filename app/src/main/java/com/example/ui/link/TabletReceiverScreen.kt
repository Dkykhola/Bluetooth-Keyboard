package com.example.ui.link

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.link.LinkProtocol
import com.example.link.LinkState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.KeycapDefault
import com.example.ui.theme.KeycapSecondaryText
import com.example.ui.theme.RoseDisconnected

@Composable
fun TabletReceiverScreen(
    uiState: LinkAppUiState,
    onStartListening: () -> Unit,
    onDisconnect: () -> Unit,
    onRefreshInfo: () -> Unit,
    onClearPreview: () -> Unit,
    onSwitchRole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isImeEnabled by remember { mutableStateOf(checkImeEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkImeSelected(context)) }
    var testInput by remember { mutableStateOf("") }
    var copiedIp by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isImeEnabled = checkImeEnabled(context)
                isImeSelected = checkImeSelected(context)
                onRefreshInfo()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isConnected = uiState.linkState == LinkState.CONNECTED

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Bar
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (isConnected) EmeraldConnected else DarkSurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                (if (isConnected) EmeraldConnected else CyanAccent).copy(alpha = 0.16f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TabletAndroid,
                            contentDescription = null,
                            tint = if (isConnected) EmeraldConnected else CyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isConnected) "Linked to ${uiState.connectedPeerName ?: "Phone"}" else "Tablet Receiver Ready",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = when (uiState.linkState) {
                                LinkState.CONNECTED -> "Connected via ${uiState.activeTransport?.label ?: "Link"} • Exact UTF-8 mode"
                                LinkState.LISTENING -> "Listening on Bluetooth & Wi-Fi port ${LinkProtocol.DEFAULT_TCP_PORT}"
                                LinkState.CONNECTING -> "Connecting..."
                                LinkState.IDLE -> "Tap Start Listening below"
                            },
                            fontSize = 11.sp,
                            color = if (isConnected) EmeraldConnected else KeycapSecondaryText
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSwitchRole,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_switch_to_phone")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Phone Mode", fontSize = 11.sp, color = CyanAccent)
                }
            }
        }

        // 3-Step Tablet Setup Card
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Tablet Setup (Do Once)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                SetupStepRow(
                    stepNumber = "1",
                    title = "Enable \"BT Link Keyboard\"",
                    description = if (isImeEnabled) "Enabled in tablet settings." else "Open Keyboard Settings and turn ON 'BT Link Keyboard'.",
                    isDone = isImeEnabled,
                    buttonText = if (isImeEnabled) "Open" else "Enable",
                    testTag = "btn_enable_ime"
                ) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    } catch (_: Exception) {}
                }

                SetupStepRow(
                    stepNumber = "2",
                    title = "Select \"BT Link Keyboard\"",
                    description = if (isImeSelected) "Active! Ready to type into any app." else "Pick 'BT Link Keyboard' as your current keyboard.",
                    isDone = isImeSelected,
                    buttonText = "Select",
                    testTag = "btn_select_ime"
                ) {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                }

                // Step 3: Connection Info (Bluetooth Name + Wi-Fi IP)
                Surface(
                    color = KeycapDefault,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. Connect From Your Phone",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            IconButton(onClick = onRefreshInfo, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = CyanAccent, modifier = Modifier.size(18.dp))
                            }
                        }

                        Text(
                            text = "Bluetooth name: \"${uiState.localDeviceName}\" (pair once in Bluetooth settings, works without Wi-Fi).",
                            fontSize = 11.sp,
                            color = KeycapSecondaryText
                        )

                        val primaryIp = uiState.localIpAddresses.firstOrNull()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF070B12))
                                .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (primaryIp != null) "Wi-Fi: $primaryIp" else "Wi-Fi: Not connected (use Bluetooth)",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (primaryIp != null) CyanAccent else Color.Gray
                                )
                            }

                            if (primaryIp != null) {
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cb?.setPrimaryClip(ClipData.newPlainText("Tablet IP", primaryIp))
                                        copiedIp = true
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp), tint = CyanAccent)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (copiedIp) "Copied" else "Copy", fontSize = 10.sp, color = CyanAccent)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isConnected) {
                                Button(
                                    onClick = onDisconnect,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseDisconnected.copy(alpha = 0.2f), contentColor = RoseDisconnected),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).testTag("btn_tablet_disconnect")
                                ) {
                                    Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Disconnect", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = onStartListening,
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).testTag("btn_tablet_listen")
                                ) {
                                    if (uiState.linkState == LinkState.LISTENING) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.Black)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Listening (Restart)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    } else {
                                        Text("Start Listening", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Built-in Live Test Box (tap here and test ##33 from phone!)
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DarkSurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Test Box (Tap & Type From Phone)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    OutlinedButton(
                        onClick = {
                            testInput = ""
                            onClearPreview()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Clear", fontSize = 10.sp, color = Color.Gray)
                    }
                }

                OutlinedTextField(
                    value = testInput,
                    onValueChange = { testInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .testTag("tablet_test_input"),
                    placeholder = {
                        Text(
                            "Tap here, then press Test ##33 or any symbol on your phone...",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldConnected,
                        unfocusedBorderColor = DarkSurfaceBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                if (uiState.lastReceivedPreview.isNotEmpty()) {
                    Text(
                        text = "Last received stream: ${uiState.lastReceivedPreview}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = EmeraldConnected
                    )
                }
            }
        }

        // Received Activity Log
        Surface(
            color = Color(0xFF070B12),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DarkSurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Recent Received Events",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (uiState.linkLogs.isEmpty()) {
                    Text(
                        text = "Waiting for incoming text or keys from your phone...",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                } else {
                    uiState.linkLogs.take(12).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.direction} ${log.label} ${log.detail}",
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (log.isError) RoseDisconnected else CyanAccent
                            )
                            Text(
                                text = log.status,
                                fontSize = 10.sp,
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

@Composable
private fun SetupStepRow(
    stepNumber: String,
    title: String,
    description: String,
    isDone: Boolean,
    buttonText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDone) EmeraldConnected.copy(alpha = 0.09f) else KeycapDefault)
            .border(1.dp, if (isDone) EmeraldConnected.copy(alpha = 0.5f) else DarkSurfaceBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isDone) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = EmeraldConnected, modifier = Modifier.size(22.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(CyanAccent.copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, CyanAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stepNumber, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
                }
            }
            Column {
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(description, fontSize = 10.5.sp, color = KeycapSecondaryText, lineHeight = 14.sp)
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDone) DarkSurfaceBorder else CyanAccent,
                contentColor = if (isDone) Color.White else Color.Black
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(buttonText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun checkImeEnabled(context: Context): Boolean {
    return try {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        imm.enabledInputMethodList.any { it.packageName == context.packageName }
    } catch (_: Exception) {
        false
    }
}

private fun checkImeSelected(context: Context): Boolean {
    return try {
        val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        defaultIme.startsWith(context.packageName)
    } catch (_: Exception) {
        false
    }
}
