package com.example.link

enum class DeviceRole(val label: String) {
    UNSET("Choose Mode"),
    PHONE_SENDER("Phone (Keyboard)"),
    TABLET_RECEIVER("Tablet (Receiver)")
}

enum class TransportType(val label: String) {
    BLUETOOTH_SPP("Bluetooth"),
    WIFI_TCP("Wi-Fi")
}

enum class LinkState {
    IDLE,
    LISTENING,
    CONNECTING,
    CONNECTED
}

enum class RemoteKeyAction {
    BACKSPACE,
    DELETE,
    ENTER,
    TAB,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    HOME,
    END,
    PAGE_UP,
    PAGE_DOWN,
    ESC
}

enum class RemoteEditAction {
    COPY,
    PASTE,
    CUT,
    SELECT_ALL,
    UNDO,
    REDO
}

data class PairedPeerDevice(
    val name: String,
    val address: String,
    val deviceType: String = "Device",
    val isBonded: Boolean = true
)

data class LinkLogEntry(
    val id: Long,
    val timeFormatted: String,
    val direction: String, // "TX" or "RX"
    val label: String,
    val detail: String,
    val status: String, // "SENT", "ACK", "OK", "FAIL"
    val isError: Boolean = false
)
