package com.example.link

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.Closeable
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "LinkManager"
private const val PREFS_NAME = "bt_link_prefs"
private const val KEY_DEVICE_ROLE = "device_role"
private const val KEY_LAST_WIFI_IP = "last_wifi_ip"
private const val MAX_LOG_ENTRIES = 60

/**
 * Unified Peer-to-Peer link engine between the Phone (Sender) and Tablet (Receiver).
 *
 * Supports both:
 *  - Bluetooth Classic RFCOMM (SPP) — works anywhere without Wi-Fi once paired
 *  - Wi-Fi / Hotspot Direct TCP — ultra-low latency on the same network
 */
class LinkManager(private val context: Context) {

    companion object {
        @Volatile
        private var instance: LinkManager? = null

        val SERVICE_UUID: UUID = UUID.fromString(LinkProtocol.APP_UUID_STRING)

        fun getInstance(context: Context): LinkManager {
            return instance ?: synchronized(this) {
                instance ?: LinkManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val seqGen = AtomicLong(1L)
    private val pendingAckTimes = ConcurrentHashMap<Long, Long>()
    private val incomingHandlers = CopyOnWriteArraySet<(LinkProtocol.Message) -> Boolean>()

    @Volatile
    private var btServerSocket: BluetoothServerSocket? = null
    @Volatile
    private var tcpServerSocket: ServerSocket? = null
    @Volatile
    private var activeCloseable: Closeable? = null
    @Volatile
    private var activeOutput: BufferedWriter? = null

    private var btAcceptJob: Job? = null
    private var tcpAcceptJob: Job? = null
    private var readerJob: Job? = null
    private var writerJob: Job? = null
    private var connectJob: Job? = null
    private var isReceiverRegistered = false

    private val outgoingChannel = Channel<LinkProtocol.Message>(Channel.UNLIMITED)

    private val _deviceRole = MutableStateFlow(loadRole())
    val deviceRole: StateFlow<DeviceRole> = _deviceRole.asStateFlow()

    private val _linkState = MutableStateFlow(LinkState.IDLE)
    val linkState: StateFlow<LinkState> = _linkState.asStateFlow()

    private val _activeTransport = MutableStateFlow<TransportType?>(null)
    val activeTransport: StateFlow<TransportType?> = _activeTransport.asStateFlow()

    private val _connectedPeerName = MutableStateFlow<String?>(null)
    val connectedPeerName: StateFlow<String?> = _connectedPeerName.asStateFlow()

    private val _connectedPeerAddress = MutableStateFlow<String?>(null)
    val connectedPeerAddress: StateFlow<String?> = _connectedPeerAddress.asStateFlow()

    private val _localDeviceName = MutableStateFlow(Build.MODEL ?: "Android Device")
    val localDeviceName: StateFlow<String> = _localDeviceName.asStateFlow()

    private val _localIpAddresses = MutableStateFlow<List<String>>(emptyList())
    val localIpAddresses: StateFlow<List<String>> = _localIpAddresses.asStateFlow()

    private val _lastWifiIp = MutableStateFlow(prefs.getString(KEY_LAST_WIFI_IP, "") ?: "")
    val lastWifiIp: StateFlow<String> = _lastWifiIp.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(bluetoothAdapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedPeerDevice>>(emptyList())
    val pairedDevices: StateFlow<List<PairedPeerDevice>> = _pairedDevices.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>("Ready to link Phone & Tablet")
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lastLatencyMs = MutableStateFlow(0f)
    val lastLatencyMs: StateFlow<Float> = _lastLatencyMs.asStateFlow()

    private val _logs = MutableStateFlow<List<LinkLogEntry>>(emptyList())
    val logs: StateFlow<List<LinkLogEntry>> = _logs.asStateFlow()

    private val _lastReceivedPreview = MutableStateFlow("")
    val lastReceivedPreview: StateFlow<String> = _lastReceivedPreview.asStateFlow()

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (enabled) {
                        updateLocalDeviceInfo()
                        refreshPairedDevices()
                        if (_deviceRole.value == DeviceRole.TABLET_RECEIVER && _linkState.value != LinkState.CONNECTED) {
                            startBluetoothListener()
                        }
                    } else if (_activeTransport.value == TransportType.BLUETOOTH_SPP) {
                        closeActiveConnection("Bluetooth turned off.")
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    refreshPairedDevices()
                }
            }
        }
    }

    private fun loadRole(): DeviceRole {
        val raw = prefs.getString(KEY_DEVICE_ROLE, null)
        return DeviceRole.entries.firstOrNull { it.name == raw } ?: DeviceRole.UNSET
    }

    fun init() {
        registerReceiverIfNeeded()
        startWriterWorker()
        updateLocalDeviceInfo()
        refreshLocalIps()
        refreshPairedDevices()
    }

    fun setDeviceRole(role: DeviceRole) {
        _deviceRole.value = role
        prefs.edit().putString(KEY_DEVICE_ROLE, role.name).apply()
        if (role == DeviceRole.TABLET_RECEIVER) {
            refreshLocalIps()
            startListening()
        } else {
            stopListening()
            refreshPairedDevices()
        }
    }

    fun registerIncomingHandler(handler: (LinkProtocol.Message) -> Boolean) {
        incomingHandlers.add(handler)
    }

    fun unregisterIncomingHandler(handler: (LinkProtocol.Message) -> Boolean) {
        incomingHandlers.remove(handler)
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun registerReceiverIfNeeded() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(btReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(btReceiver, filter)
            }
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.e(TAG, "Receiver registration failed", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun updateLocalDeviceInfo() {
        _isBluetoothEnabled.value = bluetoothAdapter?.isEnabled == true
        val btName = if (hasConnectPermission()) {
            try { bluetoothAdapter?.name } catch (_: Exception) { null }
        } else {
            null
        }
        _localDeviceName.value = btName?.takeIf { it.isNotBlank() } ?: (Build.MODEL ?: "Android Device")
    }

    fun refreshLocalIps() {
        val ips = mutableListOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress
                        if (!host.isNullOrBlank()) ips.add(host)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error discovering LAN IPs", e)
        }
        _localIpAddresses.value = ips.distinct()
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val adapter = bluetoothAdapter ?: return
        if (!hasConnectPermission()) return
        try {
            val list = (adapter.bondedDevices ?: emptySet()).map { dev ->
                PairedPeerDevice(
                    name = dev.name ?: dev.address,
                    address = dev.address,
                    deviceType = categoryFor(dev),
                    isBonded = true
                )
            }.sortedBy { it.name.lowercase(Locale.getDefault()) }
            _pairedDevices.value = list
        } catch (e: Exception) {
            Log.e(TAG, "Error reading paired devices", e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun categoryFor(device: BluetoothDevice): String {
        return try {
            when (device.bluetoothClass?.majorDeviceClass) {
                BluetoothClass.Device.Major.PHONE -> "Phone / Tablet"
                BluetoothClass.Device.Major.COMPUTER -> "Computer"
                else -> "Device"
            }
        } catch (_: Exception) {
            "Device"
        }
    }

    // =========================================================================
    // Tablet Receiver: Listen simultaneously on Bluetooth SPP & Wi-Fi TCP
    // =========================================================================

    fun startListening() {
        refreshLocalIps()
        if (_linkState.value != LinkState.CONNECTED) {
            _linkState.value = LinkState.LISTENING
        }
        startBluetoothListener()
        startTcpListener()
        LinkKeepAliveService.start(
            context,
            title = "BT Link Receiver Active",
            text = "Waiting for Phone connection (BT or Wi-Fi)"
        )
        _statusMessage.value = "Listening on Bluetooth (${_localDeviceName.value}) and Wi-Fi port ${LinkProtocol.DEFAULT_TCP_PORT}."
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothListener() {
        if (btAcceptJob?.isActive == true) return
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled || !hasConnectPermission()) return

        btAcceptJob = scope.launch {
            while (_deviceRole.value == DeviceRole.TABLET_RECEIVER) {
                var server: BluetoothServerSocket? = null
                try {
                    server = adapter.listenUsingRfcommWithServiceRecord("BTLinkKeyboard", SERVICE_UUID)
                    btServerSocket = server
                    Log.i(TAG, "BT SPP server listening...")
                    val socket = server.accept()
                    try { server.close() } catch (_: Exception) {}
                    btServerSocket = null

                    val peerName = if (hasConnectPermission()) socket.remoteDevice?.name ?: "Phone" else "Phone"
                    val peerAddr = socket.remoteDevice?.address ?: ""
                    attachConnectedStream(
                        closeable = socket,
                        inputStream = socket.inputStream,
                        outputStream = socket.outputStream,
                        transport = TransportType.BLUETOOTH_SPP,
                        peerName = peerName,
                        peerAddress = peerAddr
                    )
                    // Wait until this session finishes before re-listening
                    readerJob?.join()
                } catch (e: Exception) {
                    try { server?.close() } catch (_: Exception) {}
                    btServerSocket = null
                    if (_deviceRole.value != DeviceRole.TABLET_RECEIVER) break
                    Log.w(TAG, "BT accept loop closed: ${e.message}")
                    kotlinx.coroutines.delay(1500L)
                }
            }
        }
    }

    private fun startTcpListener() {
        if (tcpAcceptJob?.isActive == true) return
        tcpAcceptJob = scope.launch {
            try {
                val server = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(LinkProtocol.DEFAULT_TCP_PORT))
                }
                tcpServerSocket = server
                Log.i(TAG, "TCP server listening on port ${LinkProtocol.DEFAULT_TCP_PORT}")
                while (_deviceRole.value == DeviceRole.TABLET_RECEIVER && !server.isClosed) {
                    val socket = server.accept()
                    socket.tcpNoDelay = true
                    val peerAddr = socket.inetAddress?.hostAddress ?: "Wi-Fi"
                    attachConnectedStream(
                        closeable = socket,
                        inputStream = socket.getInputStream(),
                        outputStream = socket.getOutputStream(),
                        transport = TransportType.WIFI_TCP,
                        peerName = "Phone ($peerAddr)",
                        peerAddress = peerAddr
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "TCP accept loop ended: ${e.message}")
            } finally {
                try { tcpServerSocket?.close() } catch (_: Exception) {}
                tcpServerSocket = null
            }
        }
    }

    fun stopListening() {
        btAcceptJob?.cancel()
        tcpAcceptJob?.cancel()
        btAcceptJob = null
        tcpAcceptJob = null
        try { btServerSocket?.close() } catch (_: Exception) {}
        try { tcpServerSocket?.close() } catch (_: Exception) {}
        btServerSocket = null
        tcpServerSocket = null
        if (_linkState.value == LinkState.LISTENING) {
            _linkState.value = LinkState.IDLE
        }
    }

    // =========================================================================
    // Phone Sender: Connect to Tablet via Bluetooth SPP or Wi-Fi TCP
    // =========================================================================

    @SuppressLint("MissingPermission")
    fun connectBluetooth(address: String) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _statusMessage.value = "Please turn on Bluetooth first."
            return
        }
        if (!hasConnectPermission()) {
            _statusMessage.value = "Bluetooth Connect permission is required."
            return
        }

        connectJob?.cancel()
        closeActiveConnection(null)
        _linkState.value = LinkState.CONNECTING
        _statusMessage.value = "Connecting to tablet over Bluetooth..."

        connectJob = scope.launch {
            var socket: BluetoothSocket? = null
            try {
                try { adapter.cancelDiscovery() } catch (_: Exception) {}
                val device = adapter.getRemoteDevice(address)
                val peerName = device.name ?: address
                socket = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                socket.connect()

                attachConnectedStream(
                    closeable = socket,
                    inputStream = socket.inputStream,
                    outputStream = socket.outputStream,
                    transport = TransportType.BLUETOOTH_SPP,
                    peerName = peerName,
                    peerAddress = address
                )
            } catch (e: Exception) {
                try { socket?.close() } catch (_: Exception) {}
                Log.e(TAG, "BT SPP connect failed", e)
                _linkState.value = LinkState.IDLE
                _statusMessage.value = "Bluetooth link failed. Open this app on your tablet in Tablet Mode first, then retry (or use Wi-Fi)."
                addLog("TX", "BT CONNECT", address, "FAIL", isError = true)
            }
        }
    }

    fun connectWifi(rawHost: String, port: Int = LinkProtocol.DEFAULT_TCP_PORT) {
        val host = rawHost.trim()
        if (host.isEmpty()) {
            _statusMessage.value = "Enter the Tablet's IP address shown in Tablet Mode."
            return
        }
        prefs.edit().putString(KEY_LAST_WIFI_IP, host).apply()
        _lastWifiIp.value = host

        connectJob?.cancel()
        closeActiveConnection(null)
        _linkState.value = LinkState.CONNECTING
        _statusMessage.value = "Connecting to $host:$port over Wi-Fi..."

        connectJob = scope.launch {
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(host, port), 5000)

                attachConnectedStream(
                    closeable = socket,
                    inputStream = socket.getInputStream(),
                    outputStream = socket.getOutputStream(),
                    transport = TransportType.WIFI_TCP,
                    peerName = "Tablet ($host)",
                    peerAddress = "$host:$port"
                )
            } catch (e: Exception) {
                try { socket?.close() } catch (_: Exception) {}
                Log.e(TAG, "Wi-Fi connect failed", e)
                _linkState.value = LinkState.IDLE
                _statusMessage.value = "Wi-Fi connection failed ($host:$port). Check same Wi-Fi/hotspot and Tablet Mode open."
                addLog("TX", "WIFI CONNECT", host, "FAIL", isError = true)
            }
        }
    }

    fun cancelConnect() {
        connectJob?.cancel()
        connectJob = null
        if (_linkState.value == LinkState.CONNECTING) {
            _linkState.value = if (_deviceRole.value == DeviceRole.TABLET_RECEIVER) LinkState.LISTENING else LinkState.IDLE
            _statusMessage.value = "Connection attempt cancelled."
        }
    }

    fun disconnect() {
        connectJob?.cancel()
        connectJob = null
        closeActiveConnection("Disconnected.")
        LinkKeepAliveService.stop(context)
        if (_deviceRole.value == DeviceRole.TABLET_RECEIVER) {
            _linkState.value = LinkState.LISTENING
        }
    }

    private fun attachConnectedStream(
        closeable: Closeable,
        inputStream: InputStream,
        outputStream: OutputStream,
        transport: TransportType,
        peerName: String,
        peerAddress: String
    ) {
        // Close any previous client stream safely
        try { activeCloseable?.close() } catch (_: Exception) {}
        readerJob?.cancel()

        activeCloseable = closeable
        activeOutput = BufferedWriter(OutputStreamWriter(outputStream, StandardCharsets.UTF_8))
        _activeTransport.value = transport
        _connectedPeerName.value = peerName
        _connectedPeerAddress.value = peerAddress
        _linkState.value = LinkState.CONNECTED
        _statusMessage.value = "Linked to $peerName via ${transport.label}!"

        LinkKeepAliveService.start(
            context,
            title = "BT Link Connected (${transport.label})",
            text = "Linked with $peerName"
        )

        // Exchange friendly device names immediately
        outgoingChannel.trySend(LinkProtocol.Message.Hello(_localDeviceName.value, _deviceRole.value.name))
        outgoingChannel.trySend(LinkProtocol.Message.Ping(System.nanoTime()))

        readerJob = scope.launch {
            val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8))
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = LinkProtocol.decode(line) ?: continue
                    handleIncomingMessage(msg)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Reader loop ended: ${e.message}")
            } finally {
                val msg = if (_deviceRole.value == DeviceRole.TABLET_RECEIVER) {
                    "Phone disconnected. Listening for reconnection..."
                } else {
                    "Disconnected from $peerName."
                }
                closeActiveConnection(msg)
                if (_deviceRole.value == DeviceRole.TABLET_RECEIVER) {
                    _linkState.value = LinkState.LISTENING
                }
            }
        }
    }

    private fun closeActiveConnection(message: String?) {
        try { activeOutput?.close() } catch (_: Exception) {}
        try { activeCloseable?.close() } catch (_: Exception) {}
        activeOutput = null
        activeCloseable = null
        pendingAckTimes.clear()
        _activeTransport.value = null
        _connectedPeerName.value = null
        _connectedPeerAddress.value = null
        _linkState.value = LinkState.IDLE
        if (message != null) {
            _statusMessage.value = message
        }
    }

    private fun handleIncomingMessage(msg: LinkProtocol.Message) {
        when (msg) {
            is LinkProtocol.Message.Hello -> {
                if (msg.deviceName.isNotBlank()) {
                    _connectedPeerName.value = msg.deviceName
                }
            }

            is LinkProtocol.Message.Ack -> {
                val sentAt = pendingAckTimes.remove(msg.seq)
                if (sentAt != null) {
                    val rttMs = ((System.nanoTime() - sentAt) / 1_000_000f).coerceAtLeast(0.5f)
                    _lastLatencyMs.value = rttMs
                    addLog("RX", "ACK #${msg.seq}", "%.1f ms".format(rttMs), "ACK")
                }
            }

            is LinkProtocol.Message.Ping -> {
                outgoingChannel.trySend(LinkProtocol.Message.Pong(msg.ts))
            }

            is LinkProtocol.Message.Pong -> {
                val rttMs = ((System.nanoTime() - msg.ts) / 1_000_000f).coerceAtLeast(0.5f)
                _lastLatencyMs.value = rttMs
            }

            is LinkProtocol.Message.Text -> {
                var handled = false
                for (handler in incomingHandlers) {
                    if (handler(msg)) handled = true
                }
                _lastReceivedPreview.update { prev ->
                    (prev + msg.text).takeLast(120)
                }
                addLog("RX", "TXT", "\"${formatPreview(msg.text)}\"", if (handled) "OK" else "NO KB", isError = !handled)
                outgoingChannel.trySend(LinkProtocol.Message.Ack(msg.seq))
            }

            is LinkProtocol.Message.Key -> {
                var handled = false
                for (handler in incomingHandlers) {
                    if (handler(msg)) handled = true
                }
                addLog("RX", "KEY", msg.action.name, if (handled) "OK" else "NO KB", isError = !handled)
                outgoingChannel.trySend(LinkProtocol.Message.Ack(msg.seq))
            }

            is LinkProtocol.Message.Edit -> {
                var handled = false
                for (handler in incomingHandlers) {
                    if (handler(msg)) handled = true
                }
                addLog("RX", "EDIT", msg.action.name, if (handled) "OK" else "NO KB", isError = !handled)
                outgoingChannel.trySend(LinkProtocol.Message.Ack(msg.seq))
            }
        }
    }

    private fun startWriterWorker() {
        if (writerJob?.isActive == true) return
        writerJob = scope.launch {
            for (msg in outgoingChannel) {
                val writer = activeOutput
                if (writer == null) {
                    if (msg is LinkProtocol.Message.Text || msg is LinkProtocol.Message.Key || msg is LinkProtocol.Message.Edit) {
                        addLog("TX", msgSummary(msg), "Not linked", "FAIL", isError = true)
                    }
                    continue
                }
                try {
                    val encoded = LinkProtocol.encode(msg)
                    if (msg is LinkProtocol.Message.Text) pendingAckTimes[msg.seq] = System.nanoTime()
                    if (msg is LinkProtocol.Message.Key) pendingAckTimes[msg.seq] = System.nanoTime()
                    if (msg is LinkProtocol.Message.Edit) pendingAckTimes[msg.seq] = System.nanoTime()

                    writer.write(encoded)
                    writer.write("\n")
                    writer.flush()

                    if (msg is LinkProtocol.Message.Text) {
                        addLog("TX", "TXT #${msg.seq}", "\"${formatPreview(msg.text)}\"", "SENT")
                    } else if (msg is LinkProtocol.Message.Key) {
                        addLog("TX", "KEY #${msg.seq}", msg.action.name, "SENT")
                    } else if (msg is LinkProtocol.Message.Edit) {
                        addLog("TX", "EDIT #${msg.seq}", msg.action.name, "SENT")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Socket write failed", e)
                    addLog("TX", msgSummary(msg), e.message ?: "Write error", "FAIL", isError = true)
                    closeActiveConnection("Connection lost while sending.")
                }
            }
        }
    }

    // =========================================================================
    // Public Transmission API (Phone Sender -> Tablet Receiver)
    // =========================================================================

    fun sendText(text: String) {
        if (text.isEmpty()) return
        startWriterWorker()
        outgoingChannel.trySend(LinkProtocol.Message.Text(seqGen.getAndIncrement(), text))
    }

    fun sendKey(action: RemoteKeyAction) {
        startWriterWorker()
        outgoingChannel.trySend(LinkProtocol.Message.Key(seqGen.getAndIncrement(), action))
    }

    fun sendEdit(action: RemoteEditAction) {
        startWriterWorker()
        outgoingChannel.trySend(LinkProtocol.Message.Edit(seqGen.getAndIncrement(), action))
    }

    fun sendSymbolDiagnosticTest() {
        sendText("##33")
    }

    fun sendAllSymbolsTest() {
        sendText("@#$%&*-+()!\"':;/?=_~<>[]{}\\")
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun clearReceivedPreview() {
        _lastReceivedPreview.value = ""
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun msgSummary(msg: LinkProtocol.Message): String = when (msg) {
        is LinkProtocol.Message.Text -> "TXT \"${formatPreview(msg.text)}\""
        is LinkProtocol.Message.Key -> "KEY ${msg.action.name}"
        is LinkProtocol.Message.Edit -> "EDIT ${msg.action.name}"
        is LinkProtocol.Message.Hello -> "HELLO"
        is LinkProtocol.Message.Ack -> "ACK"
        is LinkProtocol.Message.Ping -> "PING"
        is LinkProtocol.Message.Pong -> "PONG"
    }

    private fun formatPreview(s: String): String {
        return s.replace("\n", "↵").replace("\t", "⇥").take(18)
    }

    private fun addLog(direction: String, label: String, detail: String, status: String, isError: Boolean = false) {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val entry = LinkLogEntry(
            id = System.nanoTime(),
            timeFormatted = time,
            direction = direction,
            label = label,
            detail = detail,
            status = status,
            isError = isError
        )
        _logs.update { current ->
            val updated = ArrayList<LinkLogEntry>(minOf(current.size + 1, MAX_LOG_ENTRIES))
            updated.add(entry)
            val limit = minOf(current.size, MAX_LOG_ENTRIES - 1)
            for (i in 0 until limit) updated.add(current[i])
            updated
        }
    }
}
