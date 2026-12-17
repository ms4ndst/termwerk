package ohi.andre.consolelauncher.terminal

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ohi.andre.consolelauncher.managers.suggestions.SuggestionsManager.Suggestion

/** One piece of the scrollback. A command and the output up to the next command share a [block]. */
class Entry(val id: Long, val block: Int, val text: CharSequence, val isCommand: Boolean, val isError: Boolean) {
    val lines = text.count { it == '\n' } + 1
}

/** Where a piece of information goes. [Main] is the right side of the status line, [Start] its left side, [More] the line above it. */
enum class Place { Session, Start, Main, More, Notes }

class StatusItem(val place: Place, val order: Float, val text: CharSequence)

/** What the terminal shows. Written by TerminalManager, SuggestionsManager and UIManager, on the main thread only. */
class TerminalState {
    /** Newest last. */
    val entries = mutableStateListOf<Entry>()
    private var nextId = 0L
    private var block = 0
    private var lineCount = 0

    val input = TextFieldState()
    /** Shown while the input is empty, when a command asks for something. */
    var hint by mutableStateOf<String?>(null)
    /** The coloured pieces above the input: who, where. */
    var segments by mutableStateOf(emptyList<String>())
    var isRoot by mutableStateOf(false)

    var suggestions by mutableStateOf(emptyList<Suggestion>())

    private val status = mutableStateMapOf<String, StatusItem>()

    /** Counts up when the theme changes. */
    var look by mutableIntStateOf(0)
        private set
    fun restyle() { look++ }

    /** Shown instead of the prompt while it's open. */
    var picker by mutableStateOf<Picker?>(null)

    /** Counts up when the input should get the focus, or the keyboard. */
    var focusRequests by mutableIntStateOf(0)
        private set
    var keyboardRequests by mutableIntStateOf(0)
        private set

    fun requestFocus() { focusRequests++ }
    fun requestKeyboard() { keyboardRequests++ }

    fun add(text: CharSequence, isCommand: Boolean = false, isError: Boolean = false, maxLines: Int = MAX_LINES) {
        if (isCommand) block++
        val entry = Entry(nextId++, block, text, isCommand, isError)
        entries += entry
        lineCount += entry.lines
        while (lineCount > maxLines && entries.size > 1) lineCount -= entries.removeAt(0).lines
    }

    fun clear() {
        entries.clear()
        lineCount = 0
    }

    /** Everything printed since the command that [entry] belongs to, without the command itself. */
    fun outputOf(entry: Entry): String = entries.filter { it.block == entry.block && !it.isCommand }.joinToString("\n") { it.text }

    val text: String get() = entries.joinToString("\n") { it.text }

    fun setInputText(text: String) = input.setTextAndPlaceCursorAtEnd(text)

    /** The rest of the first suggestion, if it continues what's typed. */
    val ghost: String by derivedStateOf {
        val typed = input.text.toString()
        val first = suggestions.firstOrNull()?.takeIf { it.type != Suggestion.TYPE_CONTACT }?.getText()
        if (typed.isNotEmpty() && first != null && first.startsWith(typed, ignoreCase = true)) first.drop(typed.length) else ""
    }

    /** Null or empty [text] removes the item. */
    fun setStatus(key: String, place: Place, order: Float, text: CharSequence?) {
        if (text.isNullOrBlank()) status.remove(key) else status[key] = StatusItem(place, order, text.trimEnd())
    }

    fun status(place: Place): List<CharSequence> = status.entries.filter { it.value.place == place }
        .sortedWith(compareBy({ it.value.order }, { it.key })).map { it.value.text }

    companion object {
        /** Enough to scroll back through, without growing forever on a launcher that never closes. */
        const val MAX_LINES = 5000
    }
}
