package com.cimizh.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView

/** 键盘页面 */
enum class Page { LETTERS, SYMBOLS }

class CimizhImeService : InputMethodService() {

    private var dict: ImeDict? = null
    private val engine: ImeEngine by lazy { ImeEngine(dict!!) }

    /** 当前输入串（拼音或英文） */
    var input by mutableStateOf("")
        private set
    var candidates by mutableStateOf<List<Candidate>>(emptyList())
        private set
    var preedit by mutableStateOf("")
        private set
    var scheme by mutableStateOf(Scheme.SHUANGPIN)
        private set
    var chinese by mutableStateOf(true)
        private set
    var page by mutableStateOf(Page.LETTERS)
    var shifted by mutableStateOf(false)

    override fun onCreate() {
        super.onCreate()
        dict = ImeDict.load(this)
        engine.scheme = scheme
    }

    override fun onCreateInputView(): View {
        return ComposeView(this).apply {
            setContent {
                ImeTheme {
                    KeyboardScreen(service = this@CimizhImeService)
                }
            }
        }
    }

    // ---- 按键 ----

    fun onKey(ch: Char) {
        if (input.length >= 48) return
        if (chinese) {
            input += ch
            refresh()
        } else {
            currentInputConnection?.commitText(ch.toString(), 1)
        }
    }

    fun onBackspace() {
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
            refresh()
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    fun onSpace() {
        val first = candidates.firstOrNull()
        if (chinese && first != null) {
            pick(first)
        } else {
            if (input.isNotEmpty()) commitRaw()
            currentInputConnection?.commitText(" ", 1)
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

    fun toggleLanguage() {
        if (input.isNotEmpty()) commitRaw()
        chinese = !chinese
        refresh()
    }

    fun toggleSymbols() {
        page = if (page == Page.LETTERS) Page.SYMBOLS else Page.LETTERS
    }

    private fun refresh() {
        if (!chinese || input.isEmpty()) {
            candidates = emptyList()
            preedit = ""
            if (input.isEmpty()) currentInputConnection?.setComposingText("", 1)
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
        ic.setComposingText("", 1)
    }

    /** 符号页直接上屏符号，中断正在组合的拼音 */
    fun commitSymbol(ch: Char) {
        val ic = currentInputConnection ?: return
        if (input.isNotEmpty()) commitRaw()
        ic.commitText(ch.toString(), 1)
    }

    fun sendKey(code: Int) {
        sendDownUpKeyEvents(code)
    }

    /** 有候选项就先上屏首候选，否则发送回车 */
    fun pickOrSendEnter() {
        val first = candidates.firstOrNull()
        if (chinese && first != null) {
            pick(first)
        } else {
            if (input.isNotEmpty()) commitRaw()
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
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
