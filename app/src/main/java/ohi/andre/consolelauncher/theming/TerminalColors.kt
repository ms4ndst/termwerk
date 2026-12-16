package ohi.andre.consolelauncher.theming

import kotlin.math.abs
import kotlin.math.min

/**
 * Everything a theme colours, as ARGB ints. The interface roles match scrollwerk's, so its palette files work here
 * too; [ansi] is a terminal's own sixteen: black, red, green, yellow, blue, magenta, cyan, white, then the bright ones.
 */
data class TerminalColors(
    val background: Int,
    val foreground: Int,
    /** Slightly raised from the background: suggestions, the status line. */
    val surface: Int,
    /** Secondary text: hints, the working directory. */
    val muted: Int,
    /** Thin borders. */
    val outline: Int,
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val error: Int,
    val cursor: Int,
    val selection: Int,
    val ansi: List<Int>,
) {
    init { require(ansi.size == 16) { "expected 16 ANSI colours, got ${ansi.size}" } }

    val isDark: Boolean get() = Argb.luminance(background) < 0.5

    val red get() = ansi[1]
    val green get() = ansi[2]
    val yellow get() = ansi[3]
    val blue get() = ansi[4]
    val magenta get() = ansi[5]
    val cyan get() = ansi[6]

    /** [color] as text on this background: unchanged if it's readable, else nudged towards the foreground. */
    fun text(color: Int, on: Int = background): Int = Argb.readable(color, on, foreground, MIN_CONTRAST)

    companion object {
        /** WCAG's minimum for large text; enough for status lines without washing out pastel schemes. */
        const val MIN_CONTRAST = 3.0

        fun of(
            background: Int, foreground: Int, surface: Int, muted: Int, outline: Int,
            primary: Int, secondary: Int, tertiary: Int, error: Int,
            cursor: Int = primary, selection: Int = Argb.mix(background, primary, 0.3f), ansi: List<Int>? = null,
        ) = TerminalColors(
            background, foreground, surface, muted, outline, primary, secondary, tertiary, error, cursor, selection,
            ansi ?: AnsiColors.derive(background, foreground, muted, listOf(primary, secondary, tertiary), error),
        )

        /** Interface colours from a plain terminal scheme. */
        fun fromAnsi(background: Int, foreground: Int, ansi: List<Int>, cursor: Int = foreground, selection: Int? = null) = of(
            background, foreground,
            surface = Argb.mix(background, foreground, 0.08f),
            muted = Argb.mix(foreground, background, 0.35f),
            outline = Argb.mix(background, foreground, 0.2f),
            primary = ansi[4], secondary = ansi[5], tertiary = ansi[6], error = ansi[1],
            cursor = cursor, selection = selection ?: Argb.mix(background, foreground, 0.25f), ansi = ansi,
        )
    }
}

object AnsiColors {
    // red, green, yellow, blue, magenta, cyan
    private val HUES = floatArrayOf(0f, 120f, 50f, 215f, 300f, 180f)

    /**
     * Sixteen terminal colours for a palette that has none: each hue takes the closest of the palette's own
     * [accents], else one is made at the accents' usual saturation and lightness so it fits in.
     */
    fun derive(background: Int, foreground: Int, muted: Int, accents: List<Int>, error: Int): List<Int> {
        val dark = Argb.luminance(background) < 0.5
        val vivid = (accents + error).map(Argb::hsl).filter { it[1] > 0.2f }
        val saturation = (vivid.map { it[1] }.average().takeUnless { it.isNaN() } ?: 0.6).toFloat().coerceIn(0.35f, 0.85f)
        val lightness = if (dark) 0.68f else 0.40f
        val normal = HUES.mapIndexed { i, hue ->
            val own = if (i == 0) error else accents
                .filter { val c = Argb.hsl(it); c[1] > 0.2f && distance(c[0], hue) < 25f }
                .minByOrNull { distance(Argb.hsl(it)[0], hue) }
            Argb.readable(own ?: Argb.fromHsl(hue, saturation, lightness), background, foreground, TerminalColors.MIN_CONTRAST)
        }
        val black = if (dark) Argb.mix(background, foreground, 0.12f) else foreground
        val white = if (dark) Argb.mix(foreground, background, 0.15f) else Argb.mix(background, foreground, 0.2f)
        val brightWhite = if (dark) foreground else Argb.mix(background, foreground, 0.1f)
        return listOf(black) + normal + white + listOf(muted) + normal.map { Argb.mix(it, foreground, 0.2f) } + brightWhite
    }

    private fun distance(a: Float, b: Float) = abs(a - b).let { min(it, 360 - it) }
}

/**
 * A palette with both modes; a scheme published for one mode only looks the same in both.
 * [font] names the font that goes with it; null = the default terminal font.
 */
class NamedPalette(val name: String, val dark: TerminalColors, light: TerminalColors?, val font: String? = null) {
    val light: TerminalColors = light ?: dark

    fun colors(dark: Boolean) = if (dark) this.dark else light
}
