package com.example.ui.keyboard

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bluetooth.BluetoothDeviceInfo
import com.example.bluetooth.BluetoothHidManager
import com.example.bluetooth.BluetoothKeyboardService
import com.example.bluetooth.ConnectionState
import com.example.bluetooth.HidDescriptorProfile
import com.example.bluetooth.HidKeyCodes
import com.example.bluetooth.KeyDef
import com.example.bluetooth.KeyboardPlatform
import com.example.bluetooth.KeyboardScale
import com.example.bluetooth.KeyboardTab
import com.example.bluetooth.KeystrokeLogItem
import com.example.bluetooth.MacroShortcut
import com.example.bluetooth.ShiftReportMode
import com.example.bluetooth.TypingSpeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KeyboardUiState(
    val selectedTab: KeyboardTab = KeyboardTab.KEYBOARD,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDevice: BluetoothDeviceInfo? = null,
    val isHidRegistered: Boolean = false,
    val isBluetoothEnabled: Boolean = true,
    val isBluetoothSupported: Boolean = true,
    val bondedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val discoveredDevices: List<BluetoothDeviceInfo> = emptyList(),
    val isScanning: Boolean = false,
    val statusMessage: String? = "Ready to pair as Bluetooth HID keyboard",
    val localDeviceName: String = "Android Keyboard",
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
    val keystrokeLogs: List<KeystrokeLogItem> = emptyList(),
    val lastLatencyMs: Float = 0f,
    val showPairingGuide: Boolean = false,
    val isKeyboardOnlyMode: Boolean = false,
    val keyboardPlatform: KeyboardPlatform = KeyboardPlatform.WINDOWS,
    val keyboardScale: KeyboardScale = KeyboardScale.BALANCED,
    val customHeightScale: Float = 1.0f,
    val isAndroidSymbolMode: Boolean = false,
    val showSizeDialog: Boolean = false,
    val connectingAddress: String? = null,
    val shiftReportMode: ShiftReportMode = ShiftReportMode.COMBINED,
    val descriptorProfile: HidDescriptorProfile = HidDescriptorProfile.COMBO,
    val protocolLabel: String = "REPORT"
)

class KeyboardViewModel(application: Application) : AndroidViewModel(application) {

    val hidManager = BluetoothHidManager.getInstance(application.applicationContext)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    private var previousLiveText = ""

    init {
        hidManager.init()

        viewModelScope.launch { hidManager.connectionState.collect { v -> _uiState.update { it.copy(connectionState = v) } } }
        viewModelScope.launch { hidManager.connectedDevice.collect { v -> _uiState.update { it.copy(connectedDevice = v) } } }
        viewModelScope.launch { hidManager.isHidRegistered.collect { v -> _uiState.update { it.copy(isHidRegistered = v) } } }
        viewModelScope.launch { hidManager.isBluetoothEnabled.collect { v -> _uiState.update { it.copy(isBluetoothEnabled = v) } } }
        viewModelScope.launch { hidManager.bondedDevices.collect { v -> _uiState.update { it.copy(bondedDevices = v) } } }
        viewModelScope.launch { hidManager.keystrokeLogs.collect { v -> _uiState.update { it.copy(keystrokeLogs = v) } } }
        viewModelScope.launch { hidManager.lastLatencyMs.collect { v -> _uiState.update { it.copy(lastLatencyMs = v) } } }
        viewModelScope.launch { hidManager.discoveredDevices.collect { v -> _uiState.update { it.copy(discoveredDevices = v) } } }
        viewModelScope.launch { hidManager.isScanning.collect { v -> _uiState.update { it.copy(isScanning = v) } } }
        viewModelScope.launch { hidManager.statusMessage.collect { v -> _uiState.update { it.copy(statusMessage = v) } } }
        viewModelScope.launch { hidManager.localDeviceName.collect { v -> _uiState.update { it.copy(localDeviceName = v) } } }
        viewModelScope.launch { hidManager.connectingAddress.collect { v -> _uiState.update { it.copy(connectingAddress = v) } } }
        viewModelScope.launch { hidManager.shiftReportMode.collect { v -> _uiState.update { it.copy(shiftReportMode = v) } } }
        viewModelScope.launch { hidManager.descriptorProfile.collect { v -> _uiState.update { it.copy(descriptorProfile = v) } } }
        viewModelScope.launch { hidManager.protocolLabel.collect { v -> _uiState.update { it.copy(protocolLabel = v) } } }
    }

    fun setTab(tab: KeyboardTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun triggerHapticFeedback() {
        if (!_uiState.value.hapticsEnabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(12)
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
            hidManager.sendKeyboardKey(HidKeyCodes.KEY_CAPS_LOCK)
            return
        }

        if (keyDef.keyCode == HidKeyCodes.KEY_NONE && keyDef.modifierFlag == HidKeyCodes.MOD_NONE) {
            return
        }

        // Combine sticky UI modifiers with key's intrinsic modifier (e.g., Shift for # / @)
        val state = _uiState.value
        var effectiveModifiers = state.activeModifiers.toInt() or keyDef.modifierFlag.toInt()
        if (state.isCapsLock && keyDef.keyCode in HidKeyCodes.KEY_A..HidKeyCodes.KEY_Z) {
            effectiveModifiers = effectiveModifiers xor HidKeyCodes.MOD_LEFT_SHIFT.toInt()
        }

        hidManager.sendKeyboardKey(keyDef.keyCode, effectiveModifiers.toByte())
    }

    fun onKeyHold(keyDef: KeyDef) {
        triggerHapticFeedback()
        val effectiveModifiers = (_uiState.value.activeModifiers.toInt() or keyDef.modifierFlag.toInt()).toByte()
        hidManager.sendKeyHold(keyDef.keyCode, effectiveModifiers)
    }

    fun onKeyRelease() {
        hidManager.releaseAllKeys()
    }

    fun toggleModifier(modFlag: Byte) {
        triggerHapticFeedback()
        _uiState.update { state ->
            val current = state.activeModifiers.toInt()
            val flag = modFlag.toInt()
            val updated = if ((current and flag) != 0) current and flag.inv() else current or flag
            state.copy(activeModifiers = updated.toByte())
        }
    }

    fun clearModifiers() {
        triggerHapticFeedback()
        _uiState.update { it.copy(activeModifiers = HidKeyCodes.MOD_NONE, isCapsLock = false) }
        hidManager.releaseAllKeys()
    }

    fun releaseAllHostKeys() {
        triggerHapticFeedback()
        _uiState.update { it.copy(activeModifiers = HidKeyCodes.MOD_NONE) }
        hidManager.releaseAllKeys()
    }

    fun runShiftDiagnosticTest() {
        triggerHapticFeedback()
        _uiState.update { it.copy(activeModifiers = HidKeyCodes.MOD_NONE) }
        hidManager.sendShiftDiagnosticTest()
    }

    fun clearLogs() {
        hidManager.clearLogs()
    }

    fun setShiftReportMode(mode: ShiftReportMode) {
        triggerHapticFeedback()
        hidManager.setShiftReportMode(mode)
    }

    fun setDescriptorProfile(profile: HidDescriptorProfile) {
        triggerHapticFeedback()
        hidManager.setDescriptorProfile(profile)
    }

    fun toggleFnRow() {
        _uiState.update { it.copy(isFnRowVisible = !it.isFnRowVisible) }
    }

    fun toggleNavCluster() {
        _uiState.update { it.copy(isNavClusterVisible = !it.isNavClusterVisible) }
    }

    fun toggleHaptics() {
        val newHaptics = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = newHaptics) }
        if (newHaptics) triggerHapticFeedback()
    }

    fun toggleLiveTyping() {
        _uiState.update { it.copy(liveTypingEnabled = !it.liveTypingEnabled) }
    }

    fun setTypingSpeed(speed: TypingSpeed) {
        _uiState.update { it.copy(typingSpeed = speed) }
    }

    fun togglePairingGuide(show: Boolean) {
        _uiState.update { it.copy(showPairingGuide = show) }
    }

    fun toggleKeyboardOnlyMode() {
        triggerHapticFeedback()
        _uiState.update { it.copy(isKeyboardOnlyMode = !it.isKeyboardOnlyMode) }
    }

    fun setKeyboardOnlyMode(enabled: Boolean) {
        _uiState.update { it.copy(isKeyboardOnlyMode = enabled) }
    }

    fun setKeyboardPlatform(platform: KeyboardPlatform) {
        triggerHapticFeedback()
        _uiState.update { it.copy(keyboardPlatform = platform) }
    }

    fun setKeyboardScale(scale: KeyboardScale) {
        triggerHapticFeedback()
        _uiState.update { it.copy(keyboardScale = scale, customHeightScale = scale.multiplier) }
    }

    fun setCustomHeightScale(scale: Float) {
        _uiState.update { it.copy(customHeightScale = scale.coerceIn(0.60f, 1.80f)) }
    }

    fun toggleAndroidSymbolMode() {
        triggerHapticFeedback()
        val enteringSymbols = !_uiState.value.isAndroidSymbolMode
        _uiState.update { it.copy(isAndroidSymbolMode = enteringSymbols) }
        if (enteringSymbols) {
            hidManager.warmUpLink()
        }
    }

    fun toggleShowSizeDialog(show: Boolean) {
        _uiState.update { it.copy(showSizeDialog = show) }
    }

    fun sendMacro(macro: MacroShortcut) {
        triggerHapticFeedback()
        hidManager.sendKeyboardKey(macro.keyCode, macro.modifierMask, durationMs = 30L)
    }

    fun sendMediaKey(usageCode: Short) {
        triggerHapticFeedback()
        hidManager.sendConsumerKey(usageCode)
    }

    fun sendMouseMotion(dx: Float, dy: Float) {
        val bX = (dx.coerceIn(-127f, 127f)).toInt().toByte()
        val bY = (dy.coerceIn(-127f, 127f)).toInt().toByte()
        hidManager.sendMouseMotion(bX, bY)
    }

    fun sendMouseWheel(scrollDelta: Float) {
        val bWheel = (scrollDelta.coerceIn(-127f, 127f)).toInt().toByte()
        hidManager.sendMouseMotion(0, 0, wheel = bWheel)
    }

    fun sendMouseButton(buttonMask: Byte, isDown: Boolean) {
        triggerHapticFeedback()
        hidManager.sendMouseButton(buttonMask, isDown)
    }

    fun onTextStreamInputChange(newText: String) {
        val oldText = previousLiveText
        previousLiveText = newText
        _uiState.update { it.copy(textToStream = newText) }

        if (_uiState.value.liveTypingEnabled) {
            // Safe common-prefix diff handles autocorrect, replacements, and deletions accurately
            val minLen = minOf(oldText.length, newText.length)
            var prefix = 0
            while (prefix < minLen && oldText[prefix] == newText[prefix]) {
                prefix++
            }
            val deleteCount = oldText.length - prefix
            repeat(deleteCount) {
                hidManager.sendKeyboardKey(HidKeyCodes.KEY_BACKSPACE)
            }
            val added = newText.substring(prefix)
            for (char in added) {
                val mapping = HidKeyCodes.charToHid(char)
                if (mapping != null) {
                    hidManager.sendKeyboardKey(mapping.second, mapping.first)
                }
            }
        }
    }

    fun transmitBatchText() {
        val text = _uiState.value.textToStream
        if (text.isEmpty()) return

        _uiState.update { it.copy(isTransmittingBatch = true, batchProgress = 0f) }
        viewModelScope.launch {
            hidManager.sendTextStream(text, _uiState.value.typingSpeed) { current, total ->
                _uiState.update { it.copy(batchProgress = current.toFloat() / total) }
            }
            _uiState.update { it.copy(isTransmittingBatch = false, batchProgress = 1f) }
        }
    }

    fun clearTextStream() {
        previousLiveText = ""
        _uiState.update { it.copy(textToStream = "") }
    }

    fun connectDevice(address: String) = hidManager.connectToDevice(address)
    fun cancelConnection() = hidManager.cancelConnection()
    fun unpairDevice(address: String) = hidManager.unpairDevice(address)

    fun disconnectDevice() {
        hidManager.disconnect()
        BluetoothKeyboardService.stop(getApplication<Application>().applicationContext)
    }

    fun refreshBondedDevices() = hidManager.refreshBondedDevices()
    fun startScan() = hidManager.startScan()
    fun stopScan() = hidManager.stopScan()
    fun clearStatusMessage() = hidManager.clearStatusMessage()

    override fun onCleared() {
        super.onCleared()
        // Connection persists across minimize via BluetoothKeyboardService until Disconnect or task removal.
    }
}
