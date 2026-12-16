package ohi.andre.consolelauncher.theming

import ohi.andre.consolelauncher.managers.xml.options.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LookColorsTest {
    private fun look(c: TerminalColors) =
        LookColors(OptionColors.printed.associateWith { OptionColors.of(it, c)!! }, c.background, c.foreground, c.text(c.error), c.ansi)

    private fun all(l: LookColors) = listOf(l.background, l.foreground) + l.options.values + l.error + l.ansi
    private val looks = BuiltInPalettes.all.flatMap { listOf(it.dark, it.light) }.map(::look)

    @Test fun everyColourCanBeToldApartAndLooksTheSame() = looks.forEach { look ->
        val before = all(look)
        val after = all(look.distinct())
        assertEquals(after.size, after.toSet().size)
        before.zip(after).forEach { (a, b) ->
            assertEquals(Argb.alpha(a), Argb.alpha(b))
            assertTrue(abs(Argb.red(a) - Argb.red(b)) <= 1 && abs(Argb.green(a) - Argb.green(b)) <= 1 && abs(Argb.blue(a) - Argb.blue(b)) <= 7)
        }
    }

    @Test fun printedTextGetsTheNewThemesColours() {
        val session = looks.first().distinct()
        looks.forEach { now ->
            val swaps = session.swapsTo(now)
            session.options.forEach { (option, color) -> assertEquals(option.label(), now.options[option], swaps[color]) }
            session.ansi.zip(now.ansi).forEach { (from, to) -> assertEquals(to, swaps[from]) }
            assertEquals(now.foreground, swaps[session.foreground])
            assertEquals(now.error, swaps[session.error])
            assertEquals(LookColors.dim(now.ansi[2], now.background), swaps[LookColors.dim(session.ansi[2], session.background)])
        }
    }

    @Test fun twoThingsInOneColourCanGoSeparateWays() {
        val same = LookColors(mapOf(Theme.time_color to 0xFF00FF00.toInt(), Theme.link_color to 0xFF00FF00.toInt()), 0, 1, 2, emptyList()).distinct()
        val other = LookColors(mapOf(Theme.time_color to 10, Theme.link_color to 20), 0, 1, 2, emptyList())
        val swaps = same.swapsTo(other)
        assertEquals(10, swaps[same.options[Theme.time_color]])
        assertEquals(20, swaps[same.options[Theme.link_color]])
    }
}
