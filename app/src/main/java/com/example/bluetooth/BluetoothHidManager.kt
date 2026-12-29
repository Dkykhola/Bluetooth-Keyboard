package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

private const val TAG = "BluetoothHidManager"
private const val PREFS_NAME = "bt_hid_prefs"
private const val KEY_SHIFT_MODE = "shift_report_mode"
private const val KEY_DESCRIPTOR_PROFILE = "hid_descriptor_profile"

/**
 * Rebuilt Bluetooth HID Device manager with:
 * 1. Strict FIFO single-consumer Channel (zero out-of-order Dispatchers.IO races)
 * 2. USB HID 1.11 compliant descriptors (0x81,0x03 / 0x91,0x03 padding, matching SDP subclass)
 * 3. Selectable Shift encoding (Standard Combined / Split Mod-First / Keycode 0xE1 in slot 2)
 * 4. Selectable Descriptor profile (Combo vs Keyboard-Only Boot-compatible with Report ID 0)
 * 5. Proper onGetReport / onSetReport / onSetProtocol handling
 * 6. Honest telemetry (exact reportId, protocol mode, hex bytes, real sendReport result)
 */
class BluetoothHidManager(private val context: Context) {

    companion object {
        @Volatile
        private var instance: BluetoothHidManager? = null

        fun getInstance(context: Context): BluetoothHidManager {
            return instance ?: synchronized(this) {
                instance ?: BluetoothHidManager(context.applicationContext).also { instance = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                instance = null
            }
        }

        const val DEFAULT_KEY_HOLD_MS = 28L
        const val DEFAULT_MODIFIER_SETTLE_MS = 24L
        const val DEFAULT_KEY_GAP_MS = 18L
        const val SEND_RETRY_DELAY_MS = 10L
        const val SEND_MAX_RETRIES = 2
        private const val MAX_LOG_ITEMS = 60

        /**
         * Compatibility shim used by unit tests and legacy callers.
         */
        fun buildKeyboardReportSequence(keyCode: Byte, modifiers: Byte): List<ByteArray> {
            return HidReportProtocol.buildKeyTapSequence(
                keyCode = keyCode,
                modifiers = modifiers,
                mode = ShiftReportMode.COMBINED
            ).map { it.payload }
        }
    }

    private sealed class HidCommand {
        data class KeyTap(
            val keyCode: Byte,
            val modifiers: Byte,
            val holdMs: Long,
            val settleMs: Long,
            val gapMs: Long,
            val labelOverride: String? = null
        ) : HidCommand()

        data class KeyHold(val keyCode: Byte, val modifiers: Byte) : HidCommand()
        data object ReleaseAll : HidCommand()
        data class ConsumerTap(val usageCode: Short, val durationMs: Long) : HidCommand()
        data class MouseMotion(val dx: Byte, val dy: Byte, val wheel: Byte) : HidCommand()
        data class MouseButton(val buttonMask: Byte, val isDown: Boolean) : HidCommand()
        data object WarmUp : HidCommand()
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val executor = Executors.newSingleThreadExecutor()
    private val commandChannel = Channel<HidCommand>(Channel.UNLIMITED)
    private var workerJob: Job? = null

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    @Volatile
    private var hidDevice: BluetoothHidDevice? = null
    @Volatile
    private var targetDevice: BluetoothDevice? = null
    private var pendingConnectDevice: BluetoothDevice? = null
    private var pendingRegisterProfile: Boolean = false
    private var connectionTimeoutJob: Job? = null

    @Volatile
    private var lastKeyboardReport: ByteArray = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
    @Volatile
    private var lastConsumerReport: ByteArray = byteArrayOf(0, 0)
    @Volatile
    private var lastMouseReport: ByteArray = byteArrayOf(0, 0, 0, 0)
    @Volatile
    private var keyboardLedState: Byte = 0
    @Volatile
    private var activeProtocol: Byte = BluetoothHidDevice.PROTOCOL_REPORT_MODE
    private var activeMouseButtonMask: Byte = 0
    private var isReceiverRegistered = false

    private val _connectingAddress = MutableStateFlow<String?>(null)
    val connectingAddress: StateFlow<String?> = _connectingAddress.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceInfo?>(null)
    val connectedDevice: StateFlow<BluetoothDeviceInfo?> = _connectedDevice.asStateFlow()

    private val _isHidRegistered = MutableStateFlow(false)
    val isHidRegistered: StateFlow<Boolean> = _isHidRegistered.asStateFlow()

    private val _isBluetoothSupported = MutableStateFlow(bluetoothAdapter != null)
    val isBluetoothSupported: StateFlow<Boolean> = _isBluetoothSupported.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(bluetoothAdapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _bondedDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val bondedDevices: StateFlow<List<BluetoothDeviceInfo>> = _bondedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>("Ready to pair as Bluetooth HID keyboard")
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _localDeviceName = MutableStateFlow("Android Keyboard")
    val localDeviceName: StateFlow<String> = _localDeviceName.asStateFlow()

    private val _keystrokeLogs = MutableStateFlow<List<KeystrokeLogItem>>(emptyList())
    val keystrokeLogs: StateFlow<List<KeystrokeLogItem>> = _keystrokeLogs.asStateFlow()

    private val _lastLatencyMs = MutableStateFlow(0f)
    val lastLatencyMs: StateFlow<Float> = _lastLatencyMs.asStateFlow()

    private val _shiftReportMode = MutableStateFlow(loadShiftMode())
    val shiftReportMode: StateFlow<ShiftReportMode> = _shiftReportMode.asStateFlow()

    private val _descriptorProfile = MutableStateFlow(loadDescriptorProfile())
    val descriptorProfile: StateFlow<HidDescriptorProfile> = _descriptorProfile.asStateFlow()

    private val _protocolLabel = MutableStateFlow("REPORT")
    val protocolLabel: StateFlow<String> = _protocolLabel.asStateFlow()

    private fun loadShiftMode(): ShiftReportMode {
        val saved = prefs.getString(KEY_SHIFT_MODE, null)
        return ShiftReportMode.entries.firstOrNull { it.name == saved } ?: ShiftReportMode.COMBINED
    }

    private fun loadDescriptorProfile(): HidDescriptorProfile {
        val saved = prefs.getString(KEY_DESCRIPTOR_PROFILE, null)
        return HidDescriptorProfile.entries.firstOrNull { it.name == saved } ?: HidDescriptorProfile.COMBO
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = extractDeviceExtra(intent)
                    if (device != null && hasConnectPermission()) {
                        val name = device.name ?: "Nearby Bluetooth Device"
                        val address = device.address
                        val isBonded = device.bondState == BluetoothDevice.BOND_BONDED
                        val devType = getDeviceCategory(device)

                        _discoveredDevices.update { current ->
                            if (current.any { it.address == address }) {
                                current
                            } else {
                                current + BluetoothDeviceInfo(
                                    name = name,
                                    address = address,
                                    isConnected = false,
                                    isBonded = isBonded,
                                    deviceType = devType
                                )
                            }
                        }
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                    _statusMessage.value = "Scanning for nearby devices..."
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                    val count = _discoveredDevices.value.size
                    _statusMessage.value = if (count == 0) {
                        "Scan finished. No new nearby devices found."
                    } else {
                        "Scan finished. Found $count nearby devices."
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = extractDeviceExtra(intent)
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val devName = if (hasConnectPermission()) device?.name ?: "Device" else "Device"

                    when (bondState) {
                        BluetoothDevice.BOND_BONDING -> {
                            _statusMessage.value = "Pairing with $devName... Confirm PIN on both devices."
                            _connectionState.value = ConnectionState.CONNECTING
                        }

                        BluetoothDevice.BOND_BONDED -> {
                            _statusMessage.value = "Paired with $devName! Connecting HID service..."
                            refreshBondedDevices()
                            if (device != null && (pendingConnectDevice == null || pendingConnectDevice?.address == device.address)) {
                                targetDevice = device
                                pendingConnectDevice = null
                                connectToBondedDevice(device)
                            }
                        }

                        BluetoothDevice.BOND_NONE -> {
                            _statusMessage.value = "Pairing with $devName was cancelled or unpaired."
                            if (targetDevice?.address == device?.address) {
                                targetDevice = null
                                _connectedDevice.value = null
                                _connectionState.value = ConnectionState.DISCONNECTED
                            }
                            _connectingAddress.value = null
                            pendingConnectDevice = null
                            refreshBondedDevices()
                        }
                    }
                }

                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                        BluetoothAdapter.STATE_ON -> {
                            _isBluetoothEnabled.value = true
                            _statusMessage.value = "Bluetooth enabled. Registering HID service..."
                            updateLocalName()
                            setupHidProfile()
                            refreshBondedDevices()
                        }

                        BluetoothAdapter.STATE_OFF -> {
                            _isBluetoothEnabled.value = false
                            _isHidRegistered.value = false
                            _connectingAddress.value = null
                            _connectionState.value = ConnectionState.DISCONNECTED
                            _connectedDevice.value = null
                            targetDevice = null
                            _statusMessage.value = "Bluetooth is turned off."
                        }
                    }
                }
            }
        }
    }

    private fun extractDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            super.onAppStatusChanged(pluggedDevice, registered)
            Log.d(TAG, "HID onAppStatusChanged: registered=$registered, plugged=${pluggedDevice?.address}")
            _isHidRegistered.value = registered
            if (registered) {
                pendingRegisterProfile = false
                val profileName = _descriptorProfile.value.label
                _statusMessage.value = "HID ready ($profileName). Make phone discoverable to pair."
                checkAlreadyConnectedDevices()
                pendingConnectDevice?.let { dev ->
                    if (hasConnectPermission()) {
                        connectToBondedDevice(dev)
                    }
                }
            } else {
                if (pendingRegisterProfile) {
                    pendingRegisterProfile = false
                    registerHidApp()
                } else {
                    _statusMessage.value = "HID service unregistered. Re-registering..."
                }
            }

            if (pluggedDevice != null) {
                targetDevice = pluggedDevice
                _connectingAddress.value = null
                updateConnectedDevice(pluggedDevice, ConnectionState.CONNECTED)
                val devName = if (hasConnectPermission()) pluggedDevice.name ?: "Device" else "Device"
                BluetoothKeyboardService.start(context, devName)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            super.onConnectionStateChanged(device, state)
            val devName = if (hasConnectPermission()) device?.name ?: "Device" else "Device"
            Log.d(TAG, "HID onConnectionStateChanged: device=${device?.address}, state=$state")
            connectionTimeoutJob?.cancel()

            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    activeProtocol = BluetoothHidDevice.PROTOCOL_REPORT_MODE
                    _protocolLabel.value = "REPORT"
                    lastKeyboardReport = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
                    targetDevice = device
                    _connectingAddress.value = null
                    updateConnectedDevice(device, ConnectionState.CONNECTED)
                    refreshBondedDevices()
                    _statusMessage.value = "Connected to $devName! Ready to type."
                    BluetoothKeyboardService.start(context, devName)
                    // Send a clean all-zero state report so host starts with zero stuck modifiers
                    releaseAllKeys()
                }

                BluetoothProfile.STATE_CONNECTING -> {
                    _connectionState.value = ConnectionState.CONNECTING
                    _connectingAddress.value = device?.address
                    _statusMessage.value = "Connecting to $devName..."
                }

                BluetoothProfile.STATE_DISCONNECTING -> {
                    _connectionState.value = ConnectionState.DISCONNECTING
                    _statusMessage.value = "Disconnecting from $devName..."
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (targetDevice?.address == device?.address) {
                        targetDevice = null
                        _connectedDevice.value = null
                    }
                    activeProtocol = BluetoothHidDevice.PROTOCOL_REPORT_MODE
                    _protocolLabel.value = "REPORT"
                    lastKeyboardReport = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
                    _connectingAddress.value = null
                    _connectionState.value = ConnectionState.DISCONNECTED
                    refreshBondedDevices()
                    _statusMessage.value = "Disconnected from $devName."
                    BluetoothKeyboardService.stop(context)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            super.onGetReport(device, type, id, bufferSize)
            val hid = hidDevice ?: return
            if (!hasConnectPermission() || device == null) return
            when (type) {
                BluetoothHidDevice.REPORT_TYPE_INPUT -> {
                    val data = when (id.toInt()) {
                        HidReportProtocol.REPORT_ID_NONE,
                        HidReportProtocol.REPORT_ID_KEYBOARD -> lastKeyboardReport
                        HidReportProtocol.REPORT_ID_CONSUMER -> lastConsumerReport
                        HidReportProtocol.REPORT_ID_MOUSE -> lastMouseReport
                        else -> {
                            hid.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                            return
                        }
                    }
                    hid.replyReport(device, type, id, data)
                }

                BluetoothHidDevice.REPORT_TYPE_OUTPUT -> {
                    hid.replyReport(device, type, id, byteArrayOf(keyboardLedState))
                }

                else -> {
                    hid.reportError(device, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            super.onSetReport(device, type, id, data)
            if (type == BluetoothHidDevice.REPORT_TYPE_OUTPUT && data != null && data.isNotEmpty()) {
                keyboardLedState = data[0]
            }
            if (hasConnectPermission() && device != null) {
                hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
            super.onSetProtocol(device, protocol)
            activeProtocol = protocol
            _protocolLabel.value = if (protocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE) "BOOT" else "REPORT"
            Log.i(TAG, "HID onSetProtocol: ${_protocolLabel.value} ($protocol)")
            logKeystroke(
                keyName = "PROTO ${_protocolLabel.value}",
                report = byteArrayOf(protocol),
                latency = 0f,
                isSuccess = true,
                meta = "HOST"
            )
            if (hasConnectPermission() && device != null) {
                hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
            }
        }
    }

    private val profileServiceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                Log.d(TAG, "HID_DEVICE profile proxy connected")
                hidDevice = proxy as? BluetoothHidDevice
                registerHidApp()
                checkAlreadyConnectedDevices()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                Log.d(TAG, "HID_DEVICE profile proxy disconnected")
                hidDevice = null
                _isHidRegistered.value = false
            }
        }
    }

    fun init() {
        startCommandWorker()
        checkBluetoothStatus()
        updateLocalName()
        registerBroadcastReceiver()
        refreshBondedDevices()
        setupHidProfile()
    }

    private fun startCommandWorker() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch {
            for (cmd in commandChannel) {
                try {
                    processCommand(cmd)
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing HID command $cmd", e)
                }
            }
        }
    }

    private suspend fun processCommand(cmd: HidCommand) {
        when (cmd) {
            is HidCommand.KeyTap -> {
                val startTime = System.nanoTime()
                val isBoot = activeProtocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE
                val reportId = HidReportProtocol.keyboardReportId(_descriptorProfile.value, isBoot)
                val sequence = HidReportProtocol.buildKeyTapSequence(
                    keyCode = cmd.keyCode,
                    modifiers = cmd.modifiers,
                    mode = _shiftReportMode.value,
                    isBootMode = isBoot,
                    holdMs = cmd.holdMs,
                    modifierSettleMs = cmd.settleMs,
                    gapMs = cmd.gapMs
                )

                var primaryReport = HidReportProtocol.EMPTY_KEYBOARD_REPORT
                var allOk = true
                for (step in sequence) {
                    val sent = sendRawKeyboardReportWithRetry(reportId, step.payload)
                    if (step.tag == "DOWN") {
                        primaryReport = step.payload
                    }
                    if (!sent) {
                        allOk = false
                    }
                    if (step.delayAfterMs > 0L) {
                        delay(step.delayAfterMs)
                    }
                }

                val latencyMs = ((System.nanoTime() - startTime) / 1_000_000f).coerceAtLeast(0.5f)
                _lastLatencyMs.value = latencyMs

                val effectiveModeTag = if (isBoot) "BOOT" else when (_shiftReportMode.value) {
                    ShiftReportMode.COMBINED -> "STD"
                    ShiftReportMode.SPLIT_MOD -> "SPL"
                    ShiftReportMode.KEY_ARRAY -> "E1"
                }
                val keyName = cmd.labelOverride ?: formatKeyName(cmd.keyCode, cmd.modifiers)
                logKeystroke(
                    keyName = keyName,
                    report = primaryReport,
                    latency = latencyMs,
                    isSuccess = allOk,
                    meta = "ID$reportId:$effectiveModeTag"
                )
            }

            is HidCommand.KeyHold -> {
                val isBoot = activeProtocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE
                val reportId = HidReportProtocol.keyboardReportId(_descriptorProfile.value, isBoot)
                val useKeyArray = !isBoot && _shiftReportMode.value == ShiftReportMode.KEY_ARRAY
                val report = HidReportProtocol.buildKeyboardReport(cmd.keyCode, cmd.modifiers, useKeyArray)
                val sent = sendRawKeyboardReportWithRetry(reportId, report)
                logKeystroke(
                    keyName = "HOLD ${formatKeyName(cmd.keyCode, cmd.modifiers)}",
                    report = report,
                    latency = 0.5f,
                    isSuccess = sent,
                    meta = "ID$reportId"
                )
            }

            is HidCommand.ReleaseAll -> {
                val isBoot = activeProtocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE
                val reportId = HidReportProtocol.keyboardReportId(_descriptorProfile.value, isBoot)
                val empty = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
                // Send twice with a tiny pause when clearing stuck modifiers on noisy links
                val sent = sendRawKeyboardReportWithRetry(reportId, empty)
                if (_descriptorProfile.value == HidDescriptorProfile.COMBO) {
                    sendRawReport(HidReportProtocol.REPORT_ID_MOUSE, byteArrayOf(0, 0, 0, 0))
                    activeMouseButtonMask = 0
                }
                logKeystroke(
                    keyName = "RELEASE ALL",
                    report = empty,
                    latency = 0.5f,
                    isSuccess = sent,
                    meta = "ID$reportId"
                )
            }

            is HidCommand.ConsumerTap -> {
                if (_descriptorProfile.value == HidDescriptorProfile.KEYBOARD_ONLY) {
                    logKeystroke(
                        keyName = "MEDIA SKIP",
                        report = byteArrayOf(0, 0),
                        latency = 0f,
                        isSuccess = false,
                        meta = "KB-ONLY"
                    )
                    return
                }
                val startTime = System.nanoTime()
                val down = byteArrayOf(
                    (cmd.usageCode.toInt() and 0xFF).toByte(),
                    ((cmd.usageCode.toInt() shr 8) and 0xFF).toByte()
                )
                val up = byteArrayOf(0, 0)
                lastConsumerReport = down
                val sentDown = sendRawReport(HidReportProtocol.REPORT_ID_CONSUMER, down)
                delay(cmd.durationMs)
                lastConsumerReport = up
                val sentUp = sendRawReport(HidReportProtocol.REPORT_ID_CONSUMER, up)
                val latencyMs = ((System.nanoTime() - startTime) / 1_000_000f).coerceAtLeast(0.5f)
                _lastLatencyMs.value = latencyMs
                logKeystroke(
                    keyName = "MEDIA 0x${Integer.toHexString(cmd.usageCode.toInt())}",
                    report = down,
                    latency = latencyMs,
                    isSuccess = sentDown && sentUp,
                    meta = "ID2"
                )
            }

            is HidCommand.MouseMotion -> {
                if (_descriptorProfile.value == HidDescriptorProfile.KEYBOARD_ONLY) return
                val report = byteArrayOf(activeMouseButtonMask, cmd.dx, cmd.dy, cmd.wheel)
                lastMouseReport = report
                sendRawReport(HidReportProtocol.REPORT_ID_MOUSE, report)
            }

            is HidCommand.MouseButton -> {
                if (_descriptorProfile.value == HidDescriptorProfile.KEYBOARD_ONLY) return
                activeMouseButtonMask = if (cmd.isDown) {
                    (activeMouseButtonMask.toInt() or cmd.buttonMask.toInt()).toByte()
                } else {
                    (activeMouseButtonMask.toInt() and cmd.buttonMask.toInt().inv()).toByte()
                }
                val report = byteArrayOf(activeMouseButtonMask, 0, 0, 0)
                lastMouseReport = report
                sendRawReport(HidReportProtocol.REPORT_ID_MOUSE, report)
                if (cmd.isDown) delay(16L)
            }

            is HidCommand.WarmUp -> {
                val isBoot = activeProtocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE
                val reportId = HidReportProtocol.keyboardReportId(_descriptorProfile.value, isBoot)
                val empty = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
                lastKeyboardReport = empty
                sendRawReport(reportId, empty)
            }
        }
    }

    fun setShiftReportMode(mode: ShiftReportMode) {
        _shiftReportMode.value = mode
        prefs.edit().putString(KEY_SHIFT_MODE, mode.name).apply()
        val hint = if (mode == ShiftReportMode.KEY_ARRAY) {
            "Keycode 0xE1 Shift enabled. If symbols still fail, Reset/Unpair and re-pair your tablet once."
        } else {
            "Shift packet mode set to ${mode.label}."
        }
        _statusMessage.value = hint
    }

    @SuppressLint("MissingPermission")
    fun setDescriptorProfile(profile: HidDescriptorProfile) {
        if (_descriptorProfile.value == profile) return
        _descriptorProfile.value = profile
        prefs.edit().putString(KEY_DESCRIPTOR_PROFILE, profile.name).apply()

        val hid = hidDevice
        if (hid != null && hasConnectPermission()) {
            try {
                pendingRegisterProfile = true
                if (_isHidRegistered.value) {
                    hid.unregisterApp()
                } else {
                    pendingRegisterProfile = false
                    registerHidApp()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error switching HID descriptor profile", e)
                pendingRegisterProfile = false
            }
        }
        _statusMessage.value = "Switched to ${profile.label}. Reset/Unpair & re-pair your tablet to apply the new descriptor."
    }

    private fun registerBroadcastReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(bluetoothReceiver, filter)
            }
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.e(TAG, "Error registering broadcast receiver", e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateLocalName() {
        if (hasConnectPermission()) {
            try {
                val name = bluetoothAdapter?.name
                if (!name.isNullOrBlank()) {
                    _localDeviceName.value = name
                }
            } catch (_: Exception) {}
        }
    }

    fun checkBluetoothStatus() {
        val adapter = bluetoothAdapter
        _isBluetoothSupported.value = adapter != null
        _isBluetoothEnabled.value = adapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    private fun checkAlreadyConnectedDevices() {
        val hid = hidDevice ?: return
        if (!hasConnectPermission()) return
        try {
            val connectedList = hid.connectedDevices
            if (!connectedList.isNullOrEmpty()) {
                val dev = connectedList.first()
                targetDevice = dev
                _connectingAddress.value = null
                updateConnectedDevice(dev, ConnectionState.CONNECTED)
                val devName = dev.name ?: dev.address
                _statusMessage.value = "Connected to $devName! Keystrokes transmit live."
                BluetoothKeyboardService.start(context, devName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking connected devices", e)
        }
    }

    fun setupHidProfile(onReady: (() -> Unit)? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            _statusMessage.value = "Bluetooth Keyboard HID requires Android 9 (API 28) or higher."
            return
        }

        val adapter = bluetoothAdapter
        if (adapter == null) {
            _statusMessage.value = "Bluetooth hardware not detected."
            return
        }
        if (!adapter.isEnabled) {
            _statusMessage.value = "Bluetooth is disabled. Please turn on Bluetooth."
            return
        }

        val currentHid = hidDevice
        if (currentHid != null && _isHidRegistered.value) {
            onReady?.invoke()
            return
        }

        if (currentHid != null && !_isHidRegistered.value) {
            registerHidApp()
            return
        }

        try {
            adapter.getProfileProxy(context, profileServiceListener, BluetoothProfile.HID_DEVICE)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting HID_DEVICE profile proxy", e)
            _statusMessage.value = "Error connecting to Bluetooth HID service: ${e.localizedMessage}"
        }
    }

    @SuppressLint("MissingPermission")
    fun registerHidApp() {
        val hid = hidDevice ?: return
        if (_isHidRegistered.value || !hasConnectPermission()) return

        val profile = _descriptorProfile.value
        val (subclass, descriptor) = when (profile) {
            HidDescriptorProfile.COMBO ->
                BluetoothHidDevice.SUBCLASS1_COMBO to HidReportProtocol.COMBO_DESCRIPTOR
            HidDescriptorProfile.KEYBOARD_ONLY ->
                BluetoothHidDevice.SUBCLASS1_KEYBOARD to HidReportProtocol.KEYBOARD_ONLY_DESCRIPTOR
        }

        val sdp = BluetoothHidDeviceAppSdpSettings(
            "BT Keyboard Controller",
            "Low-Latency Bluetooth HID Keyboard",
            "BT Keyboard",
            subclass,
            descriptor
        )

        try {
            // Null QoS allows optimal L2CAP defaults across Android tablets, Windows, macOS, and Linux
            val registered = hid.registerApp(sdp, null, null, executor, hidCallback)
            Log.i(TAG, "hid.registerApp(${profile.name}, subclass=0x${Integer.toHexString(subclass.toInt() and 0xFF)}) returned $registered")
        } catch (e: Exception) {
            Log.e(TAG, "Exception registering HID app", e)
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _statusMessage.value = "Please turn on Bluetooth to scan for devices."
            return
        }
        if (!hasScanPermission()) {
            _statusMessage.value = "Bluetooth Scan permission required."
            return
        }

        _discoveredDevices.value = emptyList()
        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            adapter.startDiscovery()
            _statusMessage.value = "Scanning for nearby Bluetooth devices..."
        } catch (e: Exception) {
            Log.e(TAG, "Error starting discovery", e)
            _statusMessage.value = "Could not start scan: ${e.localizedMessage}"
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val adapter = bluetoothAdapter ?: return
        if (hasScanPermission()) {
            try {
                adapter.cancelDiscovery()
                _isScanning.value = false
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        val adapter = bluetoothAdapter ?: return
        if (!hasConnectPermission()) return

        try {
            val bonded = adapter.bondedDevices ?: emptySet()
            _bondedDevices.value = bonded.map { dev ->
                val isConn = targetDevice?.address == dev.address &&
                    _connectionState.value == ConnectionState.CONNECTED
                BluetoothDeviceInfo(
                    name = dev.name ?: "Device ${dev.address.takeLast(5)}",
                    address = dev.address,
                    isConnected = isConn,
                    isBonded = true,
                    deviceType = getDeviceCategory(dev)
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException reading bonded devices", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _statusMessage.value = "Please turn on Bluetooth first."
            return
        }
        if (!hasConnectPermission()) {
            _statusMessage.value = "Bluetooth Connect permission required."
            return
        }

        stopScan()

        try {
            val device = adapter.getRemoteDevice(address)
            val devName = device.name ?: address

            if (device.bondState != BluetoothDevice.BOND_BONDED) {
                _statusMessage.value = "Pairing with $devName... Confirm PIN on both devices."
                pendingConnectDevice = device
                _connectingAddress.value = address
                _connectionState.value = ConnectionState.CONNECTING
                val bondInitiated = device.createBond()
                if (!bondInitiated) {
                    _statusMessage.value = "Could not start pairing with $devName. Open Bluetooth settings."
                    _connectingAddress.value = null
                    _connectionState.value = ConnectionState.DISCONNECTED
                }
                return
            }

            connectToBondedDevice(device)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to $address", e)
            _connectingAddress.value = null
            _statusMessage.value = "Connection error: ${e.localizedMessage}"
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToBondedDevice(device: BluetoothDevice) {
        val devName = device.name ?: device.address

        if (!hasConnectPermission()) {
            _statusMessage.value = "Bluetooth Connect permission required."
            _connectionState.value = ConnectionState.DISCONNECTED
            return
        }

        val hid = hidDevice
        if (hid == null || !_isHidRegistered.value) {
            _statusMessage.value = "Starting HID profile for $devName..."
            pendingConnectDevice = device
            setupHidProfile {
                doConnectToBondedDevice(device)
            }
            if (hid != null) {
                registerHidApp()
            }
            return
        }

        doConnectToBondedDevice(device)
    }

    @SuppressLint("MissingPermission")
    private fun doConnectToBondedDevice(device: BluetoothDevice) {
        val devName = device.name ?: device.address
        val hid = hidDevice
        if (hid == null) {
            _statusMessage.value = "HID Service not available. Please toggle Bluetooth."
            _connectionState.value = ConnectionState.DISCONNECTED
            return
        }

        targetDevice = device
        _connectingAddress.value = device.address

        val currentState = try {
            hid.getConnectionState(device)
        } catch (_: Exception) {
            BluetoothProfile.STATE_DISCONNECTED
        }

        if (currentState == BluetoothProfile.STATE_CONNECTED) {
            _connectingAddress.value = null
            updateConnectedDevice(device, ConnectionState.CONNECTED)
            _statusMessage.value = "Connected to $devName! Ready to type."
            BluetoothKeyboardService.start(context, devName)
            return
        }

        _connectionState.value = ConnectionState.CONNECTING

        try {
            val success = hid.connect(device)
            Log.d(TAG, "hid.connect(${device.address}) returned $success")

            connectionTimeoutJob?.cancel()
            val timeoutMs = if (success) 30_000L else 45_000L
            _statusMessage.value = if (success) {
                "Connecting to $devName... (Or tap '${_localDeviceName.value}' on your tablet)"
            } else {
                "Waiting for $devName: Open Bluetooth Settings on your tablet and tap '${_localDeviceName.value}'."
            }

            connectionTimeoutJob = scope.launch {
                delay(timeoutMs)
                if (_connectionState.value == ConnectionState.CONNECTING) {
                    _connectingAddress.value = null
                    _connectionState.value = ConnectionState.DISCONNECTED
                    _statusMessage.value = "Connection timed out. On '$devName', open Bluetooth Settings and tap '${_localDeviceName.value}'."
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling hid.connect", e)
            _connectingAddress.value = null
            _statusMessage.value = "Could not connect to $devName: ${e.localizedMessage}."
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    fun cancelConnection() {
        connectionTimeoutJob?.cancel()
        pendingConnectDevice = null
        _connectingAddress.value = null
        if (_connectionState.value == ConnectionState.CONNECTING) {
            _connectionState.value = ConnectionState.DISCONNECTED
            _statusMessage.value = "Connection attempt cancelled."
        }
    }

    @SuppressLint("MissingPermission")
    fun unpairDevice(address: String) {
        val adapter = bluetoothAdapter ?: return
        try {
            val dev = adapter.getRemoteDevice(address)
            val devName = dev.name ?: address
            val method = dev.javaClass.getMethod("removeBond")
            method.invoke(dev)
            if (targetDevice?.address == address) {
                disconnect()
            }
            refreshBondedDevices()
            _statusMessage.value = "Unpaired $devName. Forget it on your tablet too, then pair fresh."
        } catch (e: Exception) {
            Log.e(TAG, "Error unpairing device", e)
            _statusMessage.value = "Could not unpair device: ${e.localizedMessage}"
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        connectionTimeoutJob?.cancel()
        pendingConnectDevice = null
        _connectingAddress.value = null
        val hid = hidDevice
        val dev = targetDevice
        if (hid != null && dev != null && hasConnectPermission()) {
            try {
                // Ensure no modifier is left stuck on the host before disconnecting
                val reportId = HidReportProtocol.keyboardReportId(
                    _descriptorProfile.value,
                    activeProtocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE
                )
                hid.sendReport(dev, reportId, HidReportProtocol.EMPTY_KEYBOARD_REPORT)
                hid.disconnect(dev)
            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting", e)
            }
        }
        targetDevice = null
        _connectedDevice.value = null
        _connectionState.value = ConnectionState.DISCONNECTED
        lastKeyboardReport = HidReportProtocol.EMPTY_KEYBOARD_REPORT.copyOf()
        refreshBondedDevices()
        _statusMessage.value = "Keyboard disconnected."
    }

    @SuppressLint("MissingPermission")
    private fun updateConnectedDevice(device: BluetoothDevice?, state: ConnectionState) {
        _connectionState.value = state
        if (device != null && hasConnectPermission()) {
            try {
                _connectedDevice.value = BluetoothDeviceInfo(
                    name = device.name ?: "Connected Device",
                    address = device.address,
                    isConnected = state == ConnectionState.CONNECTED,
                    isBonded = true,
                    deviceType = getDeviceCategory(device)
                )
            } catch (_: SecurityException) {
                _connectedDevice.value = BluetoothDeviceInfo("Connected Device", device.address, true)
            }
        } else {
            _connectedDevice.value = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun getDeviceCategory(device: BluetoothDevice): String {
        return try {
            when (device.bluetoothClass?.majorDeviceClass) {
                BluetoothClass.Device.Major.COMPUTER -> "Computer"
                BluetoothClass.Device.Major.PHONE -> "Phone / Tablet"
                BluetoothClass.Device.Major.AUDIO_VIDEO -> "Smart TV / Audio"
                else -> "Device"
            }
        } catch (_: Exception) {
            "Device"
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearLogs() {
        _keystrokeLogs.value = emptyList()
    }

    // =========================================================================
    // Public Transmission API (strict FIFO via commandChannel)
    // =========================================================================

    fun sendKeyboardKey(
        keyCode: Byte,
        modifiers: Byte = HidKeyCodes.MOD_NONE,
        durationMs: Long = DEFAULT_KEY_HOLD_MS
    ) {
        startCommandWorker()
        commandChannel.trySend(
            HidCommand.KeyTap(
                keyCode = keyCode,
                modifiers = modifiers,
                holdMs = durationMs,
                settleMs = DEFAULT_MODIFIER_SETTLE_MS,
                gapMs = DEFAULT_KEY_GAP_MS
            )
        )
    }

    fun sendKeyHold(keyCode: Byte, modifiers: Byte = HidKeyCodes.MOD_NONE) {
        startCommandWorker()
        commandChannel.trySend(HidCommand.KeyHold(keyCode, modifiers))
    }

    fun releaseAllKeys() {
        startCommandWorker()
        commandChannel.trySend(HidCommand.ReleaseAll)
    }

    fun warmUpLink() {
        startCommandWorker()
        commandChannel.trySend(HidCommand.WarmUp)
    }

    /**
     * Diagnostic helper: queues exactly "##33" through the real HID pipeline so the user
     * can instantly verify Shift transitions in one tap after changing Shift mode or re-pairing.
     */
    fun sendShiftDiagnosticTest() {
        startCommandWorker()
        commandChannel.trySend(HidCommand.ReleaseAll)
        val seq = listOf(
            Triple("#", HidKeyCodes.KEY_3, HidKeyCodes.MOD_LEFT_SHIFT),
            Triple("#", HidKeyCodes.KEY_3, HidKeyCodes.MOD_LEFT_SHIFT),
            Triple("3", HidKeyCodes.KEY_3, HidKeyCodes.MOD_NONE),
            Triple("3", HidKeyCodes.KEY_3, HidKeyCodes.MOD_NONE)
        )
        seq.forEach { (label, code, mod) ->
            commandChannel.trySend(
                HidCommand.KeyTap(
                    keyCode = code,
                    modifiers = mod,
                    holdMs = 32L,
                    settleMs = 26L,
                    gapMs = 24L,
                    labelOverride = "TEST $label"
                )
            )
        }
    }

    fun sendConsumerKey(usageCode: Short, durationMs: Long = 28L) {
        startCommandWorker()
        commandChannel.trySend(HidCommand.ConsumerTap(usageCode, durationMs))
    }

    fun sendMouseMotion(dx: Byte, dy: Byte, wheel: Byte = 0) {
        startCommandWorker()
        commandChannel.trySend(HidCommand.MouseMotion(dx, dy, wheel))
    }

    fun sendMouseButton(buttonMask: Byte, isDown: Boolean) {
        startCommandWorker()
        commandChannel.trySend(HidCommand.MouseButton(buttonMask, isDown))
    }

    fun sendTextStream(
        text: String,
        speed: TypingSpeed,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ) {
        startCommandWorker()
        scope.launch {
            val total = text.length
            val settleMs = speed.delayMs.coerceAtLeast(DEFAULT_MODIFIER_SETTLE_MS)
            val holdMs = speed.delayMs.coerceAtLeast(22L)
            val gapMs = speed.delayMs.coerceAtLeast(16L)
            for (i in text.indices) {
                val char = text[i]
                val mapping = HidKeyCodes.charToHid(char)
                if (mapping != null) {
                    val (mod, code) = mapping
                    commandChannel.send(
                        HidCommand.KeyTap(
                            keyCode = code,
                            modifiers = mod,
                            holdMs = holdMs,
                            settleMs = settleMs,
                            gapMs = gapMs
                        )
                    )
                }
                onProgress(i + 1, total)
                delay(speed.delayMs.coerceAtLeast(10L))
            }
        }
    }

    private suspend fun sendRawKeyboardReportWithRetry(reportId: Int, report: ByteArray): Boolean {
        repeat(SEND_MAX_RETRIES + 1) { attempt ->
            lastKeyboardReport = report.copyOf()
            if (sendRawReport(reportId, report)) return true
            if (attempt < SEND_MAX_RETRIES) {
                delay(SEND_RETRY_DELAY_MS)
            }
        }
        return false
    }

    @SuppressLint("MissingPermission")
    private fun sendRawReport(reportId: Int, report: ByteArray): Boolean {
        val hid = hidDevice
        val dev = targetDevice
        if (hid == null || dev == null || !hasConnectPermission()) {
            return false
        }
        return try {
            hid.sendReport(dev, reportId, report)
        } catch (e: Exception) {
            Log.e(TAG, "sendReport(id=$reportId) error", e)
            false
        }
    }

    private fun logKeystroke(
        keyName: String,
        report: ByteArray,
        latency: Float,
        isSuccess: Boolean,
        meta: String = ""
    ) {
        val hex = report.joinToString(separator = " ") { "%02X".format(it) }
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val item = KeystrokeLogItem(
            id = System.nanoTime(),
            timeFormatted = time,
            keyName = keyName,
            hexReport = "[$hex]",
            latencyMs = latency,
            isSuccess = isSuccess,
            meta = meta
        )
        _keystrokeLogs.update { current ->
            val updated = ArrayList<KeystrokeLogItem>(minOf(current.size + 1, MAX_LOG_ITEMS))
            updated.add(item)
            val limit = minOf(current.size, MAX_LOG_ITEMS - 1)
            for (i in 0 until limit) {
                updated.add(current[i])
            }
            updated
        }
    }

    private fun formatKeyName(code: Byte, mod: Byte): String {
        val modStr = buildString {
            val m = mod.toInt() and 0xFF
            if ((m and HidKeyCodes.MOD_LEFT_CTRL.toInt()) != 0) append("Ctrl+")
            if ((m and (HidKeyCodes.MOD_LEFT_SHIFT.toInt() or HidKeyCodes.MOD_RIGHT_SHIFT.toInt())) != 0) append("Shift+")
            if ((m and (HidKeyCodes.MOD_LEFT_ALT.toInt() or HidKeyCodes.MOD_RIGHT_ALT.toInt())) != 0) append("Alt+")
            if ((m and (HidKeyCodes.MOD_LEFT_GUI.toInt() or (HidKeyCodes.MOD_RIGHT_GUI.toInt() and 0xFF))) != 0) append("Win+")
        }
        val keyStr = when (code) {
            in HidKeyCodes.KEY_A..HidKeyCodes.KEY_Z -> ('A' + (code - HidKeyCodes.KEY_A)).toString()
            in HidKeyCodes.KEY_1..HidKeyCodes.KEY_9 -> ('1' + (code - HidKeyCodes.KEY_1)).toString()
            HidKeyCodes.KEY_0 -> "0"
            HidKeyCodes.KEY_ENTER -> "Enter"
            HidKeyCodes.KEY_ESC -> "Esc"
            HidKeyCodes.KEY_BACKSPACE -> "Bksp"
            HidKeyCodes.KEY_TAB -> "Tab"
            HidKeyCodes.KEY_SPACE -> "Space"
            HidKeyCodes.KEY_MINUS -> "-"
            HidKeyCodes.KEY_EQUAL -> "="
            HidKeyCodes.KEY_LEFT_BRACKET -> "["
            HidKeyCodes.KEY_RIGHT_BRACKET -> "]"
            HidKeyCodes.KEY_BACKSLASH -> "\\"
            HidKeyCodes.KEY_SEMICOLON -> ";"
            HidKeyCodes.KEY_APOSTROPHE -> "'"
            HidKeyCodes.KEY_GRAVE -> "`"
            HidKeyCodes.KEY_COMMA -> ","
            HidKeyCodes.KEY_DOT -> "."
            HidKeyCodes.KEY_SLASH -> "/"
            HidKeyCodes.KEY_DELETE -> "Del"
            HidKeyCodes.KEY_UP_ARROW -> "Up"
            HidKeyCodes.KEY_DOWN_ARROW -> "Down"
            HidKeyCodes.KEY_LEFT_ARROW -> "Left"
            HidKeyCodes.KEY_RIGHT_ARROW -> "Right"
            else -> "0x%02X".format(code)
        }
        return "$modStr$keyStr"
    }

    @SuppressLint("MissingPermission")
    fun onDestroy() {
        connectionTimeoutJob?.cancel()
        pendingConnectDevice = null
        _connectingAddress.value = null
        commandChannel.close()
        workerJob?.cancel()
        scope.cancel()

        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(bluetoothReceiver)
                isReceiverRegistered = false
            } catch (_: Exception) {}
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (hasConnectPermission()) {
                    hidDevice?.unregisterApp()
                }
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up HID proxy", e)
        }
        executor.shutdownNow()
        hidDevice = null
        _isHidRegistered.value = false
        targetDevice = null
        _connectedDevice.value = null
        _connectionState.value = ConnectionState.DISCONNECTED
        resetInstance()
    }
}
