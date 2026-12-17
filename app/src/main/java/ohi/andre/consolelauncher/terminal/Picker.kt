package ohi.andre.consolelauncher.terminal

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ohi.andre.consolelauncher.theming.TerminalColors

/**
 * A list to pick from that shows each choice as you go through it. [dark] says which version is shown; null if there
 * aren't two. [onShow] and [onPick] get the row and the version, which is null as long as it hasn't been switched.
 */
class Picker(
    val title: String,
    val rows: List<Row>,
    start: Int,
    dark: Boolean?,
    private val onShow: (Row, Boolean?) -> Unit,
    private val onPick: (Row, Boolean?) -> Unit,
    private val onCancel: () -> Unit,
) {
    class Row(
        val name: String,
        note: String? = null,
        val colors: (Boolean) -> TerminalColors? = { null },
        val typeface: (Context) -> Typeface? = { null },
    ) {
        /** What's beside the name. It may become known only later. */
        var note by mutableStateOf(note)
    }

    var selected by mutableIntStateOf(start.coerceIn(rows.indices))
        private set
    var dark by mutableStateOf(dark)
        private set
    private var switched = false

    fun select(index: Int) {
        val to = index.coerceIn(rows.indices)
        if (to == selected) return
        selected = to
        show()
    }

    fun move(by: Int) = select((selected + by).mod(rows.size))

    fun switchMode() {
        dark = !(dark ?: return)
        switched = true
        show()
    }

    private val mode get() = dark.takeIf { switched }
    private fun show() = onShow(rows[selected], mode)
    fun pick() = onPick(rows[selected], mode)
    fun cancel() = onCancel()
}

/** Where commands can open a [Picker]. */
interface PickerHost {
    fun openPicker(picker: Picker)
}

private val ROWS_HEIGHT = 340.dp

/** Takes the place of the prompt, so what's printed above shows what the choice looks like. */
@Composable
internal fun PickerArea(picker: Picker, style: TerminalStyle, actions: TerminalActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(picker) { focus.requestFocus() }
    val list = rememberLazyListState((picker.selected - 2).coerceAtLeast(0))
    LaunchedEffect(picker.selected) {
        val info = list.layoutInfo
        val row = info.visibleItemsInfo.firstOrNull { it.index == picker.selected }
        if (row == null || row.offset < 0 || row.offset + row.size > info.viewportEndOffset) list.scrollToItem((picker.selected - 2).coerceAtLeast(0))
    }
    // At most half the screen, so there's something left to see the choice on.
    val half = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height / 2).toDp() } - 80.dp

    Column(Modifier.fillMaxWidth().onPreviewKeyEvent { onKey(it, picker, actions) }.focusRequester(focus).focusable()) {
        Line(style)
        Row(Modifier.fillMaxWidth().padding(horizontal = GUTTER, vertical = 4.dp)) {
            BasicText(picker.title, Modifier.weight(1f), style = style.statusText.copy(color = style.input, fontWeight = FontWeight.Bold))
            val mode = picker.dark?.let { if (it) "dark  " else "light  " }.orEmpty()
            BasicText("$mode${picker.selected + 1}/${picker.rows.size}", style = style.statusText.copy(color = style.muted))
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = minOf(ROWS_HEIGHT, half.coerceAtLeast(60.dp))), list) {
            itemsIndexed(picker.rows) { i, row -> PickerRow(row, i == picker.selected, picker.dark ?: true, style) { if (i == picker.selected) actions.pick() else picker.select(i) } }
        }
        Line(style)
        Row(Modifier.fillMaxWidth()) {
            Key("↑", "Previous", style) { picker.move(-1) }
            Key("↓", "Next", style) { picker.move(1) }
            picker.dark?.let { dark -> Key(if (dark) "LIGHT" else "DARK", if (dark) "Use the light version" else "Use the dark version", style, picker::switchMode) }
            Key("ESC", "Cancel", style, actions::closePicker)
            Key("OK", "Use this one", style, actions::pick)
        }
    }
}

@Composable
private fun PickerRow(row: Picker.Row, selected: Boolean, dark: Boolean, style: TerminalStyle, onClick: () -> Unit) {
    val context = LocalContext.current
    val font = remember(row) { row.typeface(context)?.let { FontFamily(it) } }
    val color = if (selected) style.on(style.selection) else style.foreground
    Row(
        Modifier.fillMaxWidth().background(if (selected) style.selection else Color.Transparent)
            .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = GUTTER, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(if (selected) "> " else "  ", style = style.suggestion.copy(color = color, fontWeight = FontWeight.Bold))
        BasicText(row.name, Modifier.weight(1f), style = style.suggestion.copy(color = color, fontFamily = font ?: style.suggestion.fontFamily), maxLines = 1, overflow = TextOverflow.Ellipsis)
        row.note?.let { BasicText(it, style = style.suggestion.copy(color = if (selected) color else style.muted, fontFamily = font ?: style.suggestion.fontFamily), maxLines = 1) }
        remember(row, dark) { row.colors(dark) }?.let {
            Spacer(Modifier.size(GUTTER))
            Swatch(it)
        }
    }
}

/** A theme in small: its colours on its own background. */
@Composable
private fun Swatch(colors: TerminalColors) {
    val shown = remember(colors) { listOf(colors.foreground, colors.primary) + colors.ansi.subList(1, 7) }
    Box(Modifier.size(width = 104.dp, height = 18.dp).background(Color(colors.background)).drawBehind {
        val gap = 3.dp.toPx()
        val width = (size.width - gap * (shown.size + 1)) / shown.size
        shown.forEachIndexed { i, c -> drawRect(Color(c), Offset(gap + i * (width + gap), gap), Size(width, size.height - gap * 2)) }
    })
}

private fun onKey(event: KeyEvent, picker: Picker, actions: TerminalActions): Boolean {
    val action: () -> Unit = when (event.key) {
        Key.DirectionUp, Key.K -> ({ picker.move(-1) })
        Key.DirectionDown, Key.J -> ({ picker.move(1) })
        Key.Tab -> picker::switchMode
        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> actions::pick
        Key.Escape -> actions::closePicker
        else -> return false
    }
    if (event.type == KeyEventType.KeyDown) action()
    return true
}
