package ohi.andre.consolelauncher.terminal

/**
 * The escape codes programs use to colour their output. Colours and text styles are understood; everything else
 * (cursor movement, window titles) is dropped, since the output is a log and not a screen.
 */
object Ansi {
    /** Text attributes; a null colour is the terminal's own. */
    data class Style(
        val foreground: Int? = null,
        val background: Int? = null,
        val bold: Boolean = false,
        val dim: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val inverse: Boolean = false,
    )

    data class Run(val text: String, val style: Style)

    private const val ESC = '\u001B'
    private const val BELL = '\u0007'
    private const val TAB_WIDTH = 8

    /** False if [text] can be shown as it is. */
    fun needed(text: CharSequence): Boolean = text.any { it < ' ' && it != '\n' }

    /** [text] in stretches of one style. [palette] has the sixteen basic colours. */
    fun parse(text: String, palette: List<Int>): List<Run> {
        val runs = mutableListOf<Run>()
        val current = StringBuilder()
        var style = Style()
        var column = 0
        fun flush() {
            if (current.isNotEmpty()) runs += Run(current.toString(), style)
            current.clear()
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == ESC && text.getOrNull(i + 1) == '[' -> {
                    var end = i + 2
                    while (end < text.length && text[end] !in '@'..'~') end++
                    if (text.getOrNull(end) == 'm') {
                        flush()
                        style = apply(style, text.substring(i + 2, end), palette)
                    }
                    i = end
                }
                // Titles and links: ESC ] ... up to BEL or ESC \
                c == ESC && text.getOrNull(i + 1) == ']' -> {
                    i += 2
                    while (i < text.length && text[i] != BELL && text[i] != ESC) i++
                    if (text.getOrNull(i) == ESC) i++
                }
                c == ESC -> i++
                c == '\t' -> repeat(TAB_WIDTH - column % TAB_WIDTH) { current.append(' '); column++ }
                c == '\n' -> { current.append(c); column = 0 }
                c >= ' ' -> { current.append(c); column++ }
            }
            i++
        }
        flush()
        return runs
    }

    private fun apply(old: Style, codes: String, palette: List<Int>): Style {
        // Colons separate the parts of one colour in the newer notation: 38:2::255:0:0
        val n = codes.replace("::", ":").split(';', ':').map { it.toIntOrNull() ?: 0 }
        var style = old
        var i = 0
        while (i < n.size) {
            when (val code = n[i]) {
                0 -> style = Style()
                1 -> style = style.copy(bold = true)
                2 -> style = style.copy(dim = true)
                3 -> style = style.copy(italic = true)
                4 -> style = style.copy(underline = true)
                7 -> style = style.copy(inverse = true)
                9 -> style = style.copy(strike = true)
                22 -> style = style.copy(bold = false, dim = false)
                23 -> style = style.copy(italic = false)
                24 -> style = style.copy(underline = false)
                27 -> style = style.copy(inverse = false)
                29 -> style = style.copy(strike = false)
                in 30..37 -> style = style.copy(foreground = palette[code - 30])
                39 -> style = style.copy(foreground = null)
                in 40..47 -> style = style.copy(background = palette[code - 40])
                49 -> style = style.copy(background = null)
                in 90..97 -> style = style.copy(foreground = palette[code - 90 + 8])
                in 100..107 -> style = style.copy(background = palette[code - 100 + 8])
                38, 48 -> {
                    val (color, used) = extended(n.drop(i + 1), palette)
                    if (color != null) style = if (code == 38) style.copy(foreground = color) else style.copy(background = color)
                    i += used
                }
            }
            i++
        }
        return style
    }

    /** `5;n` (256 colours) or `2;r;g;b`, and how many numbers it took. */
    private fun extended(n: List<Int>, palette: List<Int>): Pair<Int?, Int> = when {
        n.size >= 2 && n[0] == 5 -> indexed(n[1], palette) to 2
        n.size >= 4 && n[0] == 2 -> rgb(n[1], n[2], n[3]) to 4
        else -> null to n.size
    }

    private fun indexed(n: Int, palette: List<Int>): Int? = when (n) {
        in 0..15 -> palette[n]
        in 16..231 -> {
            fun level(v: Int) = if (v == 0) 0 else 55 + v * 40
            val v = n - 16
            rgb(level(v / 36), level(v / 6 % 6), level(v % 6))
        }
        in 232..255 -> (8 + (n - 232) * 10).let { rgb(it, it, it) }
        else -> null
    }

    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    /** xterm's colours, for when the colours are the user's own and there's no palette. */
    val XTERM: List<Int> = listOf(
        0x000000, 0xCD0000, 0x00CD00, 0xCDCD00, 0x3B78FF, 0xCD00CD, 0x00CDCD, 0xE5E5E5,
        0x7F7F7F, 0xFF0000, 0x00FF00, 0xFFFF00, 0x5C5CFF, 0xFF00FF, 0x00FFFF, 0xFFFFFF,
    ).map { it or (0xFF shl 24) }
}
