package com.example.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.link.LinkManager
import com.example.link.LinkProtocol
import com.example.link.LinkState
import com.example.link.RemoteEditAction
import com.example.link.RemoteKeyAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Tablet-side InputMethodService ("BT Link Keyboard").
 *
 * Receives exact UTF-8 text and key commands from the linked Phone app over Bluetooth SPP
 * or Wi-Fi TCP and commits them directly via InputConnection.commitText() — completely
 * eliminating Bluetooth HID descriptors and Shift-modifier bugs!
 */
class RemoteInputMethodService : InputMethodService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var linkManager: LinkManager

    private var statusDotView: View? = null
    private var statusTextView: TextView? = null
    private var listenerRegistered = false

    private val messageConsumer: (LinkProtocol.Message) -> Boolean = { msg ->
        when (msg) {
            is LinkProtocol.Message.Text -> {
                mainHandler.post { commitExactText(msg.text) }
                true
            }

            is LinkProtocol.Message.Key -> {
                mainHandler.post { performKeyAction(msg.action) }
                true
            }

            is LinkProtocol.Message.Edit -> {
                mainHandler.post { performEditAction(msg.action) }
                true
            }

            else -> false
        }
    }

    override fun onCreate() {
        super.onCreate()
        linkManager = LinkManager.getInstance(applicationContext)
        linkManager.init()
        linkManager.registerIncomingHandler(messageConsumer)
        listenerRegistered = true

        // Auto-start listening when the tablet selects BT Link Keyboard
        if (linkManager.linkState.value == LinkState.IDLE) {
            linkManager.startListening()
        }

        scope.launch {
            combine(
                linkManager.linkState,
                linkManager.connectedPeerName,
                linkManager.activeTransport
            ) { state, peer, transport ->
                Triple(state, peer, transport)
            }.collect { (state, peer, transport) ->
                updateToolbarStatus(state, peer, transport?.label)
            }
        }
    }

    override fun onCreateInputView(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0B1120"))
            setPadding(dp(12), dp(8), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                marginEnd = dp(8)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#38BDF8"))
            }
        }
        statusDotView = dot
        bar.addView(dot)

        val statusTv = TextView(this).apply {
            text = "BT Link Keyboard • Waiting for phone..."
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        statusTextView = statusTv
        bar.addView(statusTv)

        bar.addView(createQuickButton("Space") { commitExactText(" ") })
        bar.addView(createQuickButton("⌫") { performKeyAction(RemoteKeyAction.BACKSPACE) })
        bar.addView(createQuickButton("↵") { performKeyAction(RemoteKeyAction.ENTER) })
        bar.addView(createQuickButton("Switch KB", accent = true) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        })

        updateToolbarStatus(
            linkManager.linkState.value,
            linkManager.connectedPeerName.value,
            linkManager.activeTransport.value?.label
        )
        return bar
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!listenerRegistered) {
            linkManager.registerIncomingHandler(messageConsumer)
            listenerRegistered = true
        }
        if (linkManager.linkState.value == LinkState.IDLE) {
            linkManager.startListening()
        }
    }

    override fun onDestroy() {
        if (listenerRegistered) {
            linkManager.unregisterIncomingHandler(messageConsumer)
            listenerRegistered = false
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun commitExactText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    private fun performKeyAction(action: RemoteKeyAction) {
        val ic = currentInputConnection ?: return
        when (action) {
            RemoteKeyAction.BACKSPACE -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else {
                    val deleted = ic.deleteSurroundingText(1, 0)
                    if (!deleted) {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    }
                }
            }

            RemoteKeyAction.DELETE -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else {
                    val deleted = ic.deleteSurroundingText(0, 1)
                    if (!deleted) {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_FORWARD_DEL)
                    }
                }
            }

            RemoteKeyAction.ENTER -> {
                val info = currentInputEditorInfo
                val imeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
                val isNoEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                val isMultiLine = ((info?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
                if (!isNoEnterAction && !isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(imeAction)
                } else {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                }
            }

            RemoteKeyAction.TAB -> sendDownUpKeyEvents(KeyEvent.KEYCODE_TAB)
            RemoteKeyAction.UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP)
            RemoteKeyAction.DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN)
            RemoteKeyAction.LEFT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
            RemoteKeyAction.RIGHT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
            RemoteKeyAction.HOME -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_HOME)
            RemoteKeyAction.END -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_END)
            RemoteKeyAction.PAGE_UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_PAGE_UP)
            RemoteKeyAction.PAGE_DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_PAGE_DOWN)
            RemoteKeyAction.ESC -> sendDownUpKeyEvents(KeyEvent.KEYCODE_ESCAPE)
        }
    }

    private fun performEditAction(action: RemoteEditAction) {
        val ic = currentInputConnection ?: return
        when (action) {
            RemoteEditAction.COPY -> ic.performContextMenuAction(android.R.id.copy)
            RemoteEditAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            RemoteEditAction.CUT -> ic.performContextMenuAction(android.R.id.cut)
            RemoteEditAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            RemoteEditAction.UNDO -> ic.performContextMenuAction(android.R.id.undo)
            RemoteEditAction.REDO -> ic.performContextMenuAction(android.R.id.redo)
        }
    }

    private fun updateToolbarStatus(state: LinkState, peerName: String?, transportLabel: String?) {
        mainHandler.post {
            val dotColor = when (state) {
                LinkState.CONNECTED -> Color.parseColor("#10B981")
                LinkState.CONNECTING -> Color.parseColor("#F59E0B")
                LinkState.LISTENING -> Color.parseColor("#38BDF8")
                LinkState.IDLE -> Color.parseColor("#64748B")
            }
            (statusDotView?.background as? GradientDrawable)?.setColor(dotColor)
            statusTextView?.text = when (state) {
                LinkState.CONNECTED -> "Linked: ${peerName ?: "Phone"}${if (transportLabel != null) " ($transportLabel)" else ""}"
                LinkState.CONNECTING -> "Connecting..."
                LinkState.LISTENING -> "Waiting for phone to connect..."
                LinkState.IDLE -> "Link idle — open BT Keyboard app"
            }
        }
    }

    private fun createQuickButton(label: String, accent: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(if (accent) Color.BLACK else Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(40)
            ).apply {
                marginStart = dp(6)
            }
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(if (accent) Color.parseColor("#38BDF8") else Color.parseColor("#1E293B"))
                if (!accent) {
                    setStroke(dp(1), Color.parseColor("#334155"))
                }
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
