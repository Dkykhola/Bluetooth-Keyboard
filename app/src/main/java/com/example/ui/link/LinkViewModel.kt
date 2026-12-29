package com.example.ui.link

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef
import com.example.bluetooth.KeyboardPlatform
import com.example.bluetooth.KeyboardScale
import com.example.bluetooth.MacroShortcut
import com.example.bluetooth.TypingSpeed
import com.example.link.DeviceRole
import com.example.link.KeyEventMapper
import com.example.link.LinkLogEntry
import com.example.link.LinkManager
import com.example.link.LinkState
import com.example.link.PairedPeerDevice
import com.example.link.RemoteEditAction
import com.example.link.RemoteKeyAction
import com.example.link.TransportType
import com.example.ui.keyboard.KeyboardUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PhoneTab {
    KEYBOARD,
    FAST_TEXT,
    NUMPAD,
    LINK
}

private const val UI_PREFS = "bt_link_ui_prefs"
private const val KEY_PLATFORM = "keyboard_platform"
private const val KEY_SCALE = "keyboard_scale"

data class LinkAppUiState(
    val deviceRole: DeviceRole = DeviceRole.UNSET,
    val selectedTab: PhoneTab = PhoneTab.KEYBOARD,
    val linkState: LinkState = LinkState.IDLE,
    val activeTransport: TransportType? = null,
    val connectedPeerName: String? = null,
    val connectedPeerAddress: String? = null,
    val localDeviceName: String = "Android Device",
    val localIpAddresses: List<String> = emptyList(),
    val lastWifiIp: String = "",
    val isBluetoothEnabled: Boolean = true,
    val pairedDevices: List<PairedPeerDevice> = emptyList(),
    val statusMessage: String? = "Ready to link Phone & Tablet",
    val lastLatencyMs: Float = 0f,
    val linkLogs: List<LinkLogEntry> = emptyList(),
    val lastReceivedPreview: String = "",

    // Keyboard preferences & state (reused by QwertyKeyboardLayout)
    val activeModifiers: Byte = HidKeyCodes.MOD_NONE,
    val isCapsLock: Boolean = false,
    val isFnRowVisible: Boolean = false,
    val isNavClusterVisible: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val liveTypingEnabled: Boolean = true,
    val textToStream: String = "",
    val isTransmittingBatch: Boolean = false,
    val batchProgress: Float = 0f,
    val typingSpeed: TypingSpeed = TypingSpeed.INSTANT,
    val isKeyboardOnlyMode: Boolean = false,
    val keyboardPlatform: KeyboardPlatform = KeyboardPlatform.ANDROID,
    val keyboardScale: KeyboardScale = KeyboardScale.BALANCED,
    val customHeightScale: Float = 1.0f,
    val isAndroidSymbolMode: Boolean = false,
    val showSizeDialog: Boolean = false
) {
    /**
     * Adapter view so existing QwertyKeyboardLayout & KeyboardSettingsDialog keep working cleanly.
     */
    fun toKeyboardUiState(): KeyboardUiState = KeyboardUiState(
        activeModifiers = activeModifiers,
        isCapsLock = isCapsLock,
        isFnRowVisible = isFnRowVisible,
        isNavClusterVisible = isNavClusterVisible,
        hapticsEnabled = hapticsEnabled,
        liveTypingEnabled = liveTypingEnabled,
        textToStream = textToStream,
        isTransmittingBatch = isTransmittingBatch,
        batchProgress = batchProgress,
        typingSpeed = typingSpeed,
        lastLatencyMs = lastLatencyMs,
        isKeyboardOnlyMode = isKeyboardOnlyMode,
        keyboardPlatform = keyboardPlatform,
        keyboardScale = keyboardScale,
        customHeightScale = customHeightScale,
        isAndroidSymbolMode = isAndroidSymbolMode,
        showSizeDialog = showSizeDialog
    )
}

class LinkViewModel(application: Application) : AndroidViewModel(application) {

    val linkManager = LinkManager.getInstance(application.applicationContext)
    private val uiPrefs = application.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _uiState = MutableStateFlow(
        LinkAppUiState(
            keyboardPlatform = loadPlatform(),
            customHeightScale = uiPrefs.getFloat(KEY_SCALE, 1.0f).coerceIn(0.60f, 1.80f)
        )
    )
    val uiState: StateFlow<LinkAppUiState> = _uiState.asStateFlow()

    private var previousLiveText = ""

    init {
        linkManager.init()

        viewModelScope.launch { linkManager.deviceRole.collect { v -> _uiState.update { it.copy(deviceRole = v) } } }
        viewModelScope.launch { linkManager.linkState.collect { v -> _uiState.update { it.copy(linkState = v) } } }
        viewModelScope.launch { linkManager.activeTransport.collect { v -> _uiState.update { it.copy(activeTransport = v) } } }
        viewModelScope.launch { linkManager.connectedPeerName.collect { v -> _uiState.update { it.copy(connectedPeerName = v) } } }
        viewModelScope.launch { linkManager.connectedPeerAddress.collect { v -> _uiState.update { it.copy(connectedPeerAddress = v) } } }
        viewModelScope.launch { linkManager.localDeviceName.collect { v -> _uiState.update { it.copy(localDeviceName = v) } } }
        viewModelScope.launch { linkManager.localIpAddresses.collect { v -> _uiState.update { it.copy(localIpAddresses = v) } } }
        viewModelScope.launch { linkManager.lastWifiIp.collect { v -> _uiState.update { it.copy(lastWifiIp = v) } } }
        viewModelScope.launch { linkManager.isBluetoothEnabled.collect { v -> _uiState.update { it.copy(isBluetoothEnabled = v) } } }
        viewModelScope.launch { linkManager.pairedDevices.collect { v -> _uiState.update { it.copy(pairedDevices = v) } } }
        viewModelScope.launch { linkManager.statusMessage.collect { v -> _uiState.update { it.copy(statusMessage = v) } } }
        viewModelScope.launch { linkManager.lastLatencyMs.collect { v -> _uiState.update { it.copy(lastLatencyMs = v) } } }
        viewModelScope.launch { linkManager.logs.collect { v -> _uiState.update { it.copy(linkLogs = v) } } }
        viewModelScope.launch { linkManager.lastReceivedPreview.collect { v -> _uiState.update { it.copy(lastReceivedPreview = v) } } }

        // If tablet role was previously saved, resume listening automatically
        if (linkManager.deviceRole.value == DeviceRole.TABLET_RECEIVER) {
            linkManager.startListening()
        }
    }

    private fun loadPlatform(): KeyboardPlatform {
        val raw = uiPrefs.getString(KEY_PLATFORM, null)
        return KeyboardPlatform.entries.firstOrNull { it.name == raw } ?: KeyboardPlatform.ANDROID
    }

    fun selectRole(role: DeviceRole) {
        triggerHapticFeedback()
        linkManager.setDeviceRole(role)
    }

    fun resetRolePicker() {
        triggerHapticFeedback()
        linkManager.setDeviceRole(DeviceRole.UNSET)
    }

    fun setTab(tab: PhoneTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun triggerHapticFeedback() {
        if (!_uiState.value.hapticsEnabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(10)
            }
        } catch (_: Exception) {}
    }

    fun onKeyPress(keyDef: KeyDef) {
        triggerHapticFeedback()

        if (keyDef.isModifier) {
            toggleModifier(keyDef.modifierFlag)
            return
        }

        if (keyDef.keyCode == HidKeyCodes.KEY_CAPS_LOCK) {
            _uiState.update { it.copy(isCapsLock = !it.isCapsLock) }
            return
        }

        val state = _uiState.value
        val cmd = KeyEventMapper.mapKey(
            keyDef = keyDef,
            activeModifiers = state.activeModifiers,
            isCapsLock = state.isCapsLock
        )

        when (cmd) {
            is KeyEventMapper.Command.Text -> linkManager.sendText(cmd.value)
            is KeyEventMapper.Command.Key -> linkManager.sendKey(cmd.action)
            is KeyEventMapper.Command.Edit -> linkManager.sendEdit(cmd.action)
            KeyEventMapper.Command.None -> Unit
        }
    }

    fun toggleModifier(modFlag: Byte) {
        _uiState.update { state ->
            val current = state.activeModifiers.toInt()
            val flag = modFlag.toInt()
            val updated = if ((current and flag) != 0) current and flag.inv() else current or flag
            state.copy(activeModifiers = updated.toByte())
        }
    }

    fun clearModifiers() {
        _uiState.update { it.copy(activeModifiers = HidKeyCodes.MOD_NONE, isCapsLock = false) }
    }

    fun sendMacro(macro: MacroShortcut) {
        triggerHapticFeedback()
        val keyDef = KeyDef(macro.title, macro.keyCode, modifierFlag = macro.modifierMask)
        val cmd = KeyEventMapper.mapKey(keyDef, 0, false)
        when (cmd) {
            is KeyEventMapper.Command.Text -> linkManager.sendText(cmd.value)
            is KeyEventMapper.Command.Key -> linkManager.sendKey(cmd.action)
            is KeyEventMapper.Command.Edit -> linkManager.sendEdit(cmd.action)
            KeyEventMapper.Command.None -> Unit
        }
    }

    fun sendEdit(action: RemoteEditAction) {
        triggerHapticFeedback()
        linkManager.sendEdit(action)
    }

    fun sendKeyAction(action: RemoteKeyAction) {
        triggerHapticFeedback()
        linkManager.sendKey(action)
    }

    fun toggleFnRow() = _uiState.update { it.copy(isFnRowVisible = !it.isFnRowVisible) }
    fun toggleNavCluster() = _uiState.update { it.copy(isNavClusterVisible = !it.isNavClusterVisible) }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) triggerHapticFeedback()
    }

    fun toggleLiveTyping() = _uiState.update { it.copy(liveTypingEnabled = !it.liveTypingEnabled) }
    fun setTypingSpeed(speed: TypingSpeed) = _uiState.update { it.copy(typingSpeed = speed) }
    fun toggleKeyboardOnlyMode() = _uiState.update { it.copy(isKeyboardOnlyMode = !it.isKeyboardOnlyMode) }
    fun setKeyboardOnlyMode(enabled: Boolean) = _uiState.update { it.copy(isKeyboardOnlyMode = enabled) }
    fun toggleAndroidSymbolMode() = _uiState.update { it.copy(isAndroidSymbolMode = !it.isAndroidSymbolMode) }
    fun toggleShowSizeDialog(show: Boolean) = _uiState.update { it.copy(showSizeDialog = show) }

    fun setKeyboardPlatform(platform: KeyboardPlatform) {
        triggerHapticFeedback()
        uiPrefs.edit().putString(KEY_PLATFORM, platform.name).apply()
        _uiState.update { it.copy(keyboardPlatform = platform) }
    }

    fun setKeyboardScale(scale: KeyboardScale) {
        triggerHapticFeedback()
        uiPrefs.edit().putFloat(KEY_SCALE, scale.multiplier).apply()
        _uiState.update { it.copy(keyboardScale = scale, customHeightScale = scale.multiplier) }
    }

    fun setCustomHeightScale(scale: Float) {
        val clamped = scale.coerceIn(0.60f, 1.80f)
        uiPrefs.edit().putFloat(KEY_SCALE, clamped).apply()
        _uiState.update { it.copy(customHeightScale = clamped) }
    }

    fun onTextStreamInputChange(newText: String) {
        val oldText = previousLiveText
        previousLiveText = newText
        _uiState.update { it.copy(textToStream = newText) }

        if (_uiState.value.liveTypingEnabled) {
            val minLen = minOf(oldText.length, newText.length)
            var prefix = 0
            while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
            val deleteCount = oldText.length - prefix
            repeat(deleteCount) {
                linkManager.sendKey(RemoteKeyAction.BACKSPACE)
            }
            val added = newText.substring(prefix)
            if (added.isNotEmpty()) {
                linkManager.sendText(added)
            }
        }
    }

    fun transmitBatchText() {
        val text = _uiState.value.textToStream
        if (text.isEmpty()) return

        _uiState.update { it.copy(isTransmittingBatch = true, batchProgress = 0f) }
        viewModelScope.launch {
            val chunkSize = if (_uiState.value.typingSpeed == TypingSpeed.INSTANT) 12 else 2
            var sent = 0
            while (sent < text.length) {
                val end = minOf(sent + chunkSize, text.length)
                linkManager.sendText(text.substring(sent, end))
                sent = end
                _uiState.update { it.copy(batchProgress = sent.toFloat() / text.length) }
                delay(_uiState.value.typingSpeed.delayMs)
            }
            _uiState.update { it.copy(isTransmittingBatch = false, batchProgress = 1f) }
        }
    }

    fun clearTextStream() {
        previousLiveText = ""
        _uiState.update { it.copy(textToStream = "") }
    }

    fun connectBluetooth(address: String) = linkManager.connectBluetooth(address)
    fun connectWifi(host: String) = linkManager.connectWifi(host)
    fun cancelConnect() = linkManager.cancelConnect()
    fun disconnect() = linkManager.disconnect()
    fun startListening() = linkManager.startListening()
    fun refreshPairedAndInfo() {
        linkManager.updateLocalDeviceInfo()
        linkManager.refreshLocalIps()
        linkManager.refreshPairedDevices()
    }
    fun sendSymbolTest() = linkManager.sendSymbolDiagnosticTest()
    fun sendAllSymbolsTest() = linkManager.sendAllSymbolsTest()
    fun clearLogs() = linkManager.clearLogs()
    fun clearReceivedPreview() = linkManager.clearReceivedPreview()
    fun clearStatus() = linkManager.clearStatusMessage()
}
