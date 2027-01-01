package com.cimizh.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView

class CimizhImeService : InputMethodService() {

    private var dict: ImeDict? = null
    private val engine: ImeEngine by lazy { ImeEngine(dict!!) }

    /** 当前输入串 */
    var input by mutableStateOf("")
        private set
    var candidates by mutableStateOf<List<Candidate>>(emptyList())
        private set
    var preedit by mutableStateOf("")
        private set
    var scheme by mutableStateOf(Scheme.SHUANGPIN)
        private set
    var shifted by mutableStateOf(false)
    var symbols by mutableStateOf(false)

    override fun onCreate() {
        super.onCreate()
        dict = ImeDict.load(this)
        engine.scheme = scheme
    }

    override fun onCreateInputView(): View {
        val view = ComposeView(this).apply {
            setContent {
                ImeTheme {
                    KeyboardScreen(service = this@CimizhImeService)
                }
            }
        }
        return view
    }

    // ---- 按键 ----

    fun onKey(ch: Char) {
        if (input.length >= 48) return
        input += ch
        refresh()
    }

    fun onBackspace() {
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
            refresh()
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    fun clearInput() {
        input = ""
        refresh()
    }

    fun toggleScheme() {
        scheme = if (scheme == Scheme.SHUANGPIN) Scheme.QUANPIN else Scheme.SHUANGPIN
        engine.scheme = scheme
        refresh()
    }

    private fun refresh() {
        if (input.isEmpty()) {
            candidates = emptyList()
            preedit = ""
            currentInputConnection?.setComposingText("", 1)
            return
        }
        val r = engine.candidates(input)
        candidates = r.candidates
        preedit = r.preedit
        currentInputConnection?.setComposingText(preedit, 1)
    }

    /** 选词上屏 */
    fun pick(c: Candidate) {
        val ic = currentInputConnection ?: return
        ic.commitText(c.word, 1)
        input = ""
        candidates = emptyList()
        preedit = ""
        ic.setComposingText("", 1)
    }

    /** 直接上屏原始输入 */
    fun commitRaw() {
        val ic = currentInputConnection ?: return
        if (input.isNotEmpty()) ic.commitText(input, 1)
        input = ""
        candidates = emptyList()
        preedit = ""
    }

    fun sendKey(code: Int) {
        sendDownUpKeyEvents(code)
    }

    /** 有候选就先上屏首候选，否则发送回车 */
    fun pickOrSendEnter() {
        val first = candidates.firstOrNull()
        if (first != null) {
            pick(first)
        } else {
            if (input.isNotEmpty()) commitRaw()
            sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_ENTER)
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        input = ""
        candidates = emptyList()
        preedit = ""
    }

    override fun onFinishInput() {
        super.onFinishInput()
        input = ""
        candidates = emptyList()
    }
}
