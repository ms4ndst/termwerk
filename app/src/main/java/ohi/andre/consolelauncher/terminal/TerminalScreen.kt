@file:OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)

package ohi.andre.consolelauncher.terminal

import android.text.InputType
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import ohi.andre.consolelauncher.managers.suggestions.SuggestionsManager.Suggestion

/** What the screen asks the rest of the app to do. Positions are in pixels on the screen's own view. */
interface TerminalActions {
    fun submit()
    fun inputChanged(text: String)
    fun previousCommand()
    fun nextCommand()
    fun paste()
    fun clearInput()
    fun clearScreen()
    fun complete()
    fun use(suggestion: Suggestion)
    fun longPress(suggestion: Suggestion, x: Float, y: Float)
    /** A tap or long press on [entry] at character [offset]. False if there's nothing there that reacts. */
    fun tap(text: CharSequence, offset: Int): Boolean
    fun longPress(text: CharSequence, offset: Int, x: Float, y: Float): Boolean
    fun copyOutput(entry: Entry)
    /** Closes the picker, with what's selected or leaving things as they were. */
    fun pick()
    fun closePicker()
    /** Null if a double tap does nothing; taps are then handled right away. */
    val doubleTap: Runnable?
}

object TerminalUi {
    /** Puts the terminal into [parent]. [prefix] is the sign before the input: $, or # for root. */
    @JvmStatic
    fun show(parent: ViewGroup, state: TerminalState, style: () -> TerminalStyle, prefix: () -> String, actions: TerminalActions) {
        val view = ComposeView(parent.context)
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        view.setContent {
            val look = state.look
            TerminalScreen(state, remember(look) { style() }, prefix, actions)
        }
        parent.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }
}

internal val GUTTER = 8.dp

@Composable
private fun TerminalScreen(state: TerminalState, style: TerminalStyle, prefix: () -> String, actions: TerminalActions) {
    val base = LocalViewConfiguration.current
    val viewConfiguration = remember(base, style) {
        object : ViewConfiguration by base {
            override val longPressTimeoutMillis = if (style.longPressMs > 0) style.longPressMs else base.longPressTimeoutMillis
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides viewConfiguration) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Notes(state, style, actions)
            val picker = state.picker
            val prompt = @Composable { if (picker != null) PickerArea(picker, style, actions) else PromptArea(state, style, prefix, actions) }
            if (!style.promptAtBottom) {
                prompt()
                Line(style)
            }
            Scrollback(state, style, actions)
            if (style.promptAtBottom) prompt()
            StatusLines(state, style)
        }
    }
}

@Composable
internal fun Line(style: TerminalStyle) = Box(Modifier.fillMaxWidth().height(1.dp).background(style.outline))

// ---------------------------------------------------------------- notes

@Composable
private fun Notes(state: TerminalState, style: TerminalStyle, actions: TerminalActions) {
    val notes = state.status(Place.Notes)
    if (notes.isEmpty()) return
    val lineHeight = with(LocalDensity.current) { (style.statusText.fontSize * 1.4f).toDp() }
    val height = if (style.notesMaxLines > 0) Modifier.heightIn(max = lineHeight * style.notesMaxLines) else Modifier
    Column(height.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = GUTTER, vertical = 4.dp)) {
        notes.forEach { TouchText(it, style, style.statusText, actions, Modifier.fillMaxWidth()) }
    }
    Line(style)
}

// ---------------------------------------------------------------- what's been printed

@Composable
private fun ColumnScope.Scrollback(state: TerminalState, style: TerminalStyle, actions: TerminalActions) {
    val list = rememberLazyListState()
    val entries = state.entries
    val newest = entries.lastOrNull()?.id
    LaunchedEffect(newest) { list.scrollToItem(0) }
    val keyboard = WindowInsets.isImeVisible
    LaunchedEffect(keyboard) { if (keyboard && style.autoScroll) list.scrollToItem(0) }

    // Upside down, so it stays at the newest line when the keyboard or the suggestions take up room.
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth().pointerInput(actions) {
            detectTapGestures(onDoubleTap = actions.doubleTap?.let { d -> { _ -> d.run() } }, onTap = { state.requestKeyboard() })
        },
        state = list,
        reverseLayout = true,
        verticalArrangement = if (style.promptAtBottom) Arrangement.Bottom else Arrangement.Top,
    ) {
        items(entries.size, key = { entries[entries.lastIndex - it].id }) { i ->
            val at = entries.lastIndex - i
            EntryRow(entries[at], first = at == 0, style, actions, onBlankTap = state::requestKeyboard)
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, first: Boolean, style: TerminalStyle, actions: TerminalActions, onBlankTap: () -> Unit) {
    val inBlock = entry.block > 0 && !entry.isCommand
    Column(Modifier.fillMaxWidth()) {
        if (entry.isCommand && !first) Box(Modifier.padding(top = 6.dp)) { Line(style) }
        val edge = when {
            entry.isError -> style.error
            inBlock -> style.outline
            else -> Color.Transparent
        }
        TouchText(
            entry.text,
            style,
            if (entry.isCommand) style.text.copy(fontWeight = FontWeight.Bold) else style.text,
            actions,
            Modifier.fillMaxWidth()
                .padding(top = if (entry.isCommand) 6.dp else 0.dp)
                .drawBehind { drawRect(edge, Offset(GUTTER.toPx() / 2, 0f), Size(1.dp.toPx(), size.height)) }
                .padding(start = if (inBlock || entry.isError) GUTTER * 2 else GUTTER, end = GUTTER),
            onBlankTap = onBlankTap,
            onBlankLongPress = { actions.copyOutput(entry) },
        )
    }
}

/** Text whose links and commands react to being tapped. */
@Composable
private fun TouchText(
    text: CharSequence, style: TerminalStyle, textStyle: androidx.compose.ui.text.TextStyle, actions: TerminalActions, modifier: Modifier,
    onBlankTap: () -> Unit = {}, onBlankLongPress: () -> Unit = {},
) {
    val density = LocalDensity.current
    val annotated = remember(text, density, style) { TerminalText.annotate(text, density, style.recolor) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val blankTap by rememberUpdatedState(onBlankTap)
    val blankLongPress by rememberUpdatedState(onBlankLongPress)
    /** The character at [p], or null beside the text. */
    fun offsetAt(p: Offset): Int? {
        val l = layout ?: return null
        val line = l.getLineForVerticalPosition(p.y)
        return if (p.x > l.getLineRight(line)) null else l.getOffsetForPosition(p)
    }
    BasicText(
        annotated,
        modifier.onPlaced { place = it }.pointerInput(text, actions) {
            detectTapGestures(
                onDoubleTap = actions.doubleTap?.let { d -> { _ -> d.run() } },
                onLongPress = { p ->
                    val at = (place?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero) + p
                    if (offsetAt(p)?.let { actions.longPress(text, it, at.x, at.y) } != true) blankLongPress()
                },
                onTap = { p -> if (offsetAt(p)?.let { actions.tap(text, it) } != true) blankTap() },
            )
        },
        style = textStyle,
        onTextLayout = { layout = it },
    )
}

// ---------------------------------------------------------------- prompt, suggestions, extra keys

@Composable
private fun PromptArea(state: TerminalState, style: TerminalStyle, prefix: () -> String, actions: TerminalActions) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        if (state.segments.isNotEmpty() || state.isRoot) Segments(state, style)
        InputLine(state, style, prefix, actions)
        if (style.showSuggestions && state.suggestions.isNotEmpty()) SuggestionGrid(state.suggestions, style, actions)
        val typing by remember { androidx.compose.runtime.derivedStateOf { state.input.text.isNotEmpty() } }
        if (style.showKeys && (typing || !style.hideKeysWithoutInput)) ExtraKeys(style, actions)
    }
}

/** The filled, arrow-shaped pieces of a shell prompt. Drawn, so they don't need a font with those symbols. */
@Composable
private fun Segments(state: TerminalState, style: TerminalStyle) {
    val parts = (if (state.isRoot) listOf("root" to style.error) else emptyList()) +
        state.segments.mapIndexed { i, s -> s to if (i == 0 && state.segments.size > 1) style.input else style.selection }
    Row(Modifier.fillMaxWidth().padding(start = GUTTER, end = GUTTER, bottom = 2.dp)) {
        parts.forEachIndexed { i, (text, color) ->
            BasicText(
                text,
                Modifier.weight(1f, fill = false).drawBehind {
                    val tip = size.height / 3
                    val arrow = Path().apply {
                        moveTo(0f, 0f); lineTo(size.width - tip, 0f); lineTo(size.width, size.height / 2)
                        lineTo(size.width - tip, size.height); lineTo(0f, size.height)
                        if (i > 0) lineTo(tip, size.height / 2)
                        close()
                    }
                    drawPath(arrow, color)
                }.padding(start = if (i == 0) 6.dp else 12.dp, end = 12.dp, top = 1.dp, bottom = 1.dp),
                style = style.statusText.copy(color = style.on(color)),
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis,
            )
        }
    }
}

@Composable
private fun InputLine(state: TerminalState, style: TerminalStyle, prefix: () -> String, actions: TerminalActions) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val window = LocalWindowInfo.current
    val measurer = rememberTextMeasurer()
    val scroll = rememberScrollState()
    var focused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<(() -> TextLayoutResult?)?>(null) }
    var cursorOn by remember { mutableStateOf(true) }
    val textStyle = style.text.copy(color = style.input)
    val cell = remember(textStyle) { measurer.measure("0", textStyle).size.width }

    LaunchedEffect(Unit) { snapshotFlow { state.input.text.toString() }.collectLatest { actions.inputChanged(it) } }
    // Compose only connects to the keyboard on focus if it may also open it. Without auto_show_keyboard that has to
    // wait until someone asks for it.
    var mayOpen by remember { mutableStateOf(style.autoShowKeyboard) }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(window.isWindowFocused) { if (!window.isWindowFocused) mayOpen = style.autoShowKeyboard }
    LaunchedEffect(state.focusRequests) { focus.requestFocus() }
    LaunchedEffect(state.keyboardRequests) {
        if (state.keyboardRequests == 0) return@LaunchedEffect
        // Coming back from an app, this is asked for before the window can have a keyboard.
        snapshotFlow { window.isWindowFocused }.first { it }
        if (!mayOpen) {
            mayOpen = true
            focusManager.clearFocus()
            withFrameNanos { }
        }
        focus.requestFocus()
        keyboard?.show()
    }
    // Blinks while in use, then stays on: a launcher shouldn't keep redrawing while nobody types.
    LaunchedEffect(focused, window.isWindowFocused, style.blinkingCursor) {
        if (!focused || !window.isWindowFocused || !style.blinkingCursor) { cursorOn = true; return@LaunchedEffect }
        snapshotFlow { state.input.text to state.input.selection }.collectLatest {
            repeat(BLINKS) {
                cursorOn = true; delay(BLINK_MS)
                cursorOn = false; delay(BLINK_MS)
            }
            cursorOn = true
        }
    }

    Row(Modifier.fillMaxWidth().padding(horizontal = GUTTER, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(prefix().trimEnd() + " ", style = textStyle.copy(fontWeight = FontWeight.Bold, color = if (state.isRoot) style.error else style.input))
        InterceptPlatformTextInput({ request, next ->
            next.startInputMethod(object : PlatformTextInputMethodRequest {
                override fun createInputConnection(outAttributes: EditorInfo) = request.createInputConnection(outAttributes).also {
                    outAttributes.inputType = outAttributes.inputType or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_FULLSCREEN
                }
            })
        }) {
            BasicTextField(
                state.input,
                Modifier.weight(1f).focusRequester(focus).onFocusChanged { focused = it.isFocused }
                    .onPreviewKeyEvent { onKey(it, state, actions) },
                textStyle = textStyle,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Go, showKeyboardOnFocus = mayOpen),
                onKeyboardAction = { actions.submit() },
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(Color.Transparent),
                scrollState = scroll,
                onTextLayout = { layout = it },
                decorator = { field ->
                    Box(Modifier.fillMaxWidth().clipToBounds().drawBehind {
                        val result = layout?.invoke() ?: return@drawBehind
                        val length = result.layoutInput.text.length
                        val at = state.input.selection.end.coerceIn(0, length)
                        val box = result.getCursorRect(at)
                        val x = box.left - scroll.value
                        // Past the end: the rest of the suggestion that Tab would fill in.
                        if (at == length && length == state.input.text.length && state.ghost.isNotEmpty()) {
                            val room = size.width - x
                            if (room > cell) drawText(
                                measurer.measure(state.ghost, textStyle.copy(color = style.muted), TextOverflow.Clip, softWrap = false, maxLines = 1),
                                topLeft = Offset(x, 0f),
                            )
                        }
                        val width = if (at < length && result.getCursorRect(at + 1).left > box.left) result.getCursorRect(at + 1).left - box.left else cell.toFloat()
                        val block = Size(width, box.height)
                        val inUse = focused && window.isWindowFocused
                        when {
                            style.thinCursor -> if (!inUse || cursorOn) {
                                drawRect(style.cursor, Offset(x, box.top), Size(2.dp.toPx(), box.height), alpha = if (inUse) 1f else 0.45f)
                            }
                            !inUse -> drawRect(style.cursor, Offset(x, box.top), block, style = Stroke(1.dp.toPx()))
                            // Over a letter it's see-through, so the letter can still be read.
                            cursorOn -> drawRect(style.cursor, Offset(x, box.top), block, alpha = if (at < length || state.ghost.isNotEmpty()) 0.45f else 1f)
                        }
                    }) {
                        val hint = state.hint
                        if (hint != null && state.input.text.isEmpty()) {
                            BasicText(hint, Modifier.padding(start = with(LocalDensity.current) { (cell * 1.5f).toDp() }), style = textStyle.copy(color = style.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        field()
                    }
                },
            )
        }
        if (style.showEnter) {
            BasicText(
                "⏎",
                Modifier.clickable(role = Role.Button, onClick = actions::submit).padding(horizontal = 12.dp, vertical = 4.dp).semantics { contentDescription = "Run" },
                style = textStyle.copy(color = style.enter),
            )
        }
    }
}

private const val BLINK_MS = 530L
private const val BLINKS = 12

/** A hardware keyboard's shell keys. */
private fun onKey(event: KeyEvent, state: TerminalState, actions: TerminalActions): Boolean {
    val action: () -> Unit = when {
        event.key == Key.Tab -> actions::complete
        event.key == Key.DirectionUp || event.isCtrlPressed && event.key == Key.P -> actions::previousCommand
        event.key == Key.DirectionDown || event.isCtrlPressed && event.key == Key.N -> actions::nextCommand
        event.key == Key.DirectionRight && state.ghost.isNotEmpty() && state.input.selection.end == state.input.text.length -> actions::complete
        event.isCtrlPressed && event.key == Key.L -> actions::clearScreen
        event.isCtrlPressed && event.key == Key.U -> actions::clearInput
        else -> return false
    }
    if (event.type == KeyEventType.KeyDown) action()
    return true
}

private const val SUGGESTION_ROWS = 3

/** Like a shell's completion list: aligned columns, the first one is what Tab takes. */
@Composable
private fun SuggestionGrid(suggestions: List<Suggestion>, style: TerminalStyle, actions: TerminalActions) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val letter = remember(style) { measurer.measure("0", style.suggestion).size }
    val rowHeight = with(density) { (letter.height + 18.dp.toPx()).toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = GUTTER)) {
        val longest = suggestions.maxOf { it.text.length }.coerceAtMost(24) + 2
        val columns = (constraints.maxWidth / (longest * letter.width)).coerceIn(2, 4)
        val rows = (suggestions.size + columns - 1) / columns
        val grid = rememberLazyGridState()
        LaunchedEffect(suggestions) { grid.scrollToItem(0) }
        LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxWidth().height(rowHeight * rows.coerceAtMost(SUGGESTION_ROWS)), grid) {
            itemsIndexed(suggestions) { i, s ->
                val (front, back) = remember(s, style) { style.colors(s) }
                val fill = back ?: if (i == 0) style.selection else Color.Transparent
                var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
                val text = remember(s) {
                    AnnotatedString.Builder(s.text).apply {
                        for (p in s.matched) if (p < s.text.length) addStyle(SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline), p, p + 1)
                    }.toAnnotatedString()
                }
                Box(
                    Modifier.height(rowHeight).onPlaced { place = it }.combinedClickable(
                        role = Role.Button,
                        onLongClick = if (s.type == Suggestion.TYPE_CONTACT) ({
                            val at = place?.positionInRoot() ?: Offset.Zero
                            actions.longPress(s, at.x, at.y)
                        }) else null,
                    ) { actions.use(s) }.padding(end = 4.dp, top = 3.dp, bottom = 3.dp).background(fill).padding(horizontal = 4.dp),
                    Alignment.CenterStart,
                ) {
                    BasicText(text, style = style.suggestion.copy(color = front), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ExtraKeys(style: TerminalStyle, actions: TerminalActions) {
    Line(style)
    Row(Modifier.fillMaxWidth()) {
        Key("TAB", "Complete", style, actions::complete)
        Key("↑", "Previous command", style, actions::previousCommand)
        Key("↓", "Next command", style, actions::nextCommand)
        Key("PASTE", "Paste", style, actions::paste)
        Key("CLR", "Clear the input", style, actions::clearInput)
    }
}

@Composable
internal fun androidx.compose.foundation.layout.RowScope.Key(label: String, description: String, style: TerminalStyle, onClick: () -> Unit) = BasicText(
    label,
    Modifier.weight(1f).clickable(role = Role.Button, onClick = onClick).padding(vertical = 11.dp).semantics { contentDescription = description },
    style = style.statusText.copy(color = style.keys, textAlign = TextAlign.Center),
    maxLines = 1,
)

// ---------------------------------------------------------------- status line

@Composable
private fun StatusLines(state: TerminalState, style: TerminalStyle) {
    val session = state.status(Place.Session)
    val start = state.status(Place.Start)
    val main = state.status(Place.Main)
    val more = state.status(Place.More)
    val density = LocalDensity.current
    Column(Modifier.fillMaxWidth().background(style.surface)) {
        if (more.isNotEmpty()) {
            val scroll = rememberScrollState()
            Row(Modifier.fadingEdges(scroll).horizontalScroll(scroll).padding(horizontal = GUTTER, vertical = 2.dp)) {
                StatusItems(more, style, density)
            }
        }
        if (session.isNotEmpty() || start.isNotEmpty() || main.isNotEmpty()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            session.forEach {
                BasicText(
                    it.toString(),
                    Modifier.weight(1f, fill = false).background(style.session).padding(horizontal = GUTTER, vertical = 2.dp),
                    style = style.statusText.copy(color = style.on(style.session), fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.weight(1f).padding(start = GUTTER, top = 2.dp, bottom = 2.dp)) { StatusItems(start, style, density) }
            Row(Modifier.padding(horizontal = GUTTER, vertical = 2.dp)) { StatusItems(main, style, density) }
        }
    }
}

/** Fades out the sides there's more to scroll to. */
private fun Modifier.fadingEdges(scroll: ScrollState) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val edge = 40.dp.toPx()
    if (scroll.canScrollBackward) drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, edge), size = Size(edge, size.height), blendMode = BlendMode.DstIn,
    )
    if (scroll.canScrollForward) drawRect(
        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - edge, size.width), Offset(size.width - edge, 0f), Size(edge, size.height), blendMode = BlendMode.DstIn,
    )
}

@Composable
private fun StatusItems(items: List<CharSequence>, style: TerminalStyle, density: androidx.compose.ui.unit.Density) = items.forEachIndexed { i, item ->
    if (i > 0) BasicText(" │ ", style = style.statusText.copy(color = style.outline))
    BasicText(remember(item, density, style) { TerminalText.annotate(item, density, style.recolor) }, style = style.statusText, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
}
