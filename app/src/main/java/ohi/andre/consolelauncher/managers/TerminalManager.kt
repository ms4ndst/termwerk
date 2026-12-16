package ohi.andre.consolelauncher.managers

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.view.View
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.terminal.Ansi
import ohi.andre.consolelauncher.terminal.TerminalState
import ohi.andre.consolelauncher.terminal.TerminalText
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.tuils.LongClickableSpan
import ohi.andre.consolelauncher.tuils.Tuils
import ohi.andre.consolelauncher.tuils.interfaces.CommandExecuter

/** The prompt and what's printed: runs what's typed, formats output, keeps the command history. */
class TerminalManager(
    @JvmField val mContext: Context,
    private val state: TerminalState,
    private val mainPack: MainPack,
    private val executer: CommandExecuter,
) {
    private val main = Handler(Looper.getMainLooper())

    private val prefix = XMLPrefsManager.get(Ui.input_prefix)
    private val rootPrefix = XMLPrefsManager.get(Ui.input_root_prefix)
    /** The default has the date too, which takes half of a narrow screen; %t1 is the time alone. */
    private val inputFormat = XMLPrefsManager.get(Behavior.input_format).let {
        val default = it == Behavior.input_format.defaultValue() && XMLPrefsManager.get(Behavior.time_format) == Behavior.time_format.defaultValue()
        if (default) "[%t1] %p %i" else it
    }
    private val outputFormat = XMLPrefsManager.get(Behavior.output_format)
    private val inputColor = XMLPrefsManager.getColor(Theme.input_color)
    private val outputColor = XMLPrefsManager.getColor(Theme.output_color)
    private val background = XMLPrefsManager.getColor(Theme.bg_color)
    private val ansi = ThemeEngine.colors?.ansi ?: Ansi.XTERM

    private val clickCommands = XMLPrefsManager.getBoolean(Behavior.click_commands)
    private val longClickCommands = XMLPrefsManager.getBoolean(Behavior.long_click_commands)
    private val clearAfterCommands = XMLPrefsManager.getInt(Behavior.clear_after_cmds)
    private val clearAfterMs = XMLPrefsManager.getInt(Behavior.clear_after_seconds) * 1000L
    private val maxLines = XMLPrefsManager.getInt(Behavior.max_lines).takeIf { it > 0 } ?: TerminalState.MAX_LINES

    private val history = ArrayDeque<String>()
    private var historyAt = -1
    private var commandCount = 0

    /** What a suggestion stood for (an app, say), as long as the input still says what the suggestion put there. */
    private var attached: Pair<String, Any>? = null

    private val clearTask = object : Runnable {
        override fun run() {
            clear()
            main.postDelayed(this, clearAfterMs)
        }
    }

    init {
        if (clearAfterMs > 0) main.postDelayed(clearTask, clearAfterMs)
        updatePrompt()
    }

    fun dispose() = main.removeCallbacksAndMessages(null)

    // ------------------------------------------------------------ the prompt

    val promptPrefix: String get() = if (state.isRoot) rootPrefix else prefix

    private fun updatePrompt() {
        state.segments = Tuils.getPromptSegments(mainPack.currentDirectory.absolutePath)
    }

    fun setHint(hint: String?) { state.hint = hint }

    fun setDefaultHint() {
        state.hint = null
        updatePrompt()
    }

    fun onRoot() { main.post { state.isRoot = true } }
    fun onStandard() { main.post { state.isRoot = false } }

    var input: String
        get() = state.input.text.toString()
        set(value) = setInput(value, null)

    fun setInput(input: String, obj: Any?) {
        attached = obj?.let { input.trim() to it }
        state.setInputText(input)
    }

    fun requestInputFocus() = state.requestFocus()

    /** Runs what's in the input. */
    fun simulateEnter() {
        val typed = input
        val command = typed.trim()
        val obj = attached?.takeIf { it.first == command }?.second

        if (typed.isNotEmpty()) {
            commandCount++
            if (clearAfterCommands > 0 && commandCount % clearAfterCommands == 0) clear()

            print(formatCommand(typed), isCommand = true)

            if (history.size == HISTORY_SIZE) history.removeFirst()
            history.addLast(command)
            historyAt = -1
        }

        // Not through an intent: launching a second app that way shows the first one again.
        executer.execute(command, obj)

        input = ""
        if (state.hint == null) updatePrompt()
        requestInputFocus()
    }

    fun onBackPressed() {
        if (history.isEmpty() || historyAt == 0) return
        historyAt = (if (historyAt == -1) history.size else historyAt) - 1
        input = history[historyAt]
    }

    fun onNextPressed() {
        if (historyAt == -1 || historyAt >= history.size) return
        historyAt++
        input = history.getOrElse(historyAt) { "" }
    }

    fun paste() {
        val text = Tuils.getTextFromClipboard(mContext)
        if (!text.isNullOrEmpty()) input += text
    }

    // ------------------------------------------------------------ what's printed

    fun setOutput(output: CharSequence?, type: Int) {
        if (output.isNullOrEmpty()) return
        when (type) {
            CATEGORY_INPUT -> print(formatCommand(output.toString()), isCommand = true)
            CATEGORY_OUTPUT -> {
                val text = TerminalText.fromAnsi(output.toString(), ansi, outputColor, background)
                print(TextUtils.replace(outputFormat, bothCases(FORMAT_OUTPUT, FORMAT_NEWLINE), arrayOf(text, "\n", text, "\n")))
            }
            CATEGORY_NO_COLOR -> print(output)
        }
    }

    fun setOutput(color: Int, output: CharSequence?) {
        if (output.isNullOrEmpty()) return
        val text = SpannableString(output)
        text.setSpan(ForegroundColorSpan(if (color == NO_COLOR) outputColor else color), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        print(text, isError = color == ThemeEngine.errorColor())
    }

    private fun formatCommand(command: String): CharSequence {
        val sign = if (state.isRoot || command.startsWith("su ")) rootPrefix else prefix
        val format = SpannableString(inputFormat)
        format.setSpan(ForegroundColorSpan(inputColor), 0, format.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (clickCommands || longClickCommands) {
            format.setSpan(CommandSpan(command), 0, format.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return TextUtils.replace(
            TimeManager.instance.replace(format),
            bothCases(FORMAT_INPUT, FORMAT_PREFIX, FORMAT_NEWLINE), arrayOf(command, sign, "\n", command, sign, "\n"),
        )
    }

    /** A printed command: a tap runs it again as if it was typed, a long press puts it in the input. */
    private inner class CommandSpan(private val command: String) : LongClickableSpan(null as Any?) {
        override fun onClick(widget: View) {
            if (!clickCommands) return
            val typed = input
            input = command
            simulateEnter()
            input = typed
        }

        override fun onLongClick(widget: View) {
            if (!longClickCommands) return
            vibrate(widget.context)
            input = command
        }
    }

    private fun print(text: CharSequence, isCommand: Boolean = false, isError: Boolean = false) {
        val end = text.indexOfLast { it != '\n' } + 1
        if (end == 0) return
        val trimmed = text.subSequence(0, end)
        // Always posted, also from the main thread, so things stay in the order they were printed.
        main.post { state.add(trimmed, isCommand, isError, maxLines) }
    }

    val terminalText: String get() = state.text

    fun clear() {
        main.post { state.clear() }
        history.clear()
        historyAt = -1
        commandCount = 0
    }

    companion object {
        const val CATEGORY_INPUT = 10
        const val CATEGORY_OUTPUT = 11
        const val CATEGORY_NO_COLOR = 20
        const val NO_COLOR = Int.MAX_VALUE

        const val FORMAT_INPUT = "%i"
        const val FORMAT_OUTPUT = "%o"
        const val FORMAT_PREFIX = "%p"
        const val FORMAT_NEWLINE = "%n"

        private const val HISTORY_SIZE = 40

        private fun bothCases(vararg codes: String): Array<String> = arrayOf(*codes, *codes.map { it.uppercase() }.toTypedArray())
    }
}
