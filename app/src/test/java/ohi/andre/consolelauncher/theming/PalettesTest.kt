package ohi.andre.consolelauncher.theming

import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PalettesTest {
    private val palettes = BuiltInPalettes.all
    private val variants = palettes.flatMap { listOf("${it.name} dark" to it.dark, "${it.name} light" to it.light) }

    @Test fun scrollwerksSixteenAreHereAndNamesAreUnique() {
        val names = palettes.map { it.name }
        assertEquals(names.distinct(), names)
        listOf("Ayu", "Catppuccin", "Dracula", "Eldritch", "Everforest", "Gruvbox", "Kanagawa", "Monokai Pro", "Noctalia", "Nord", "One",
            "Oxocarbon", "Rosé Pine", "Solarized", "Synthwave '84", "Tokyo-Night").forEach { assertTrue(it, it in names) }
    }

    @Test fun everyPalettesFontIsBundled() {
        val fonts = TerminalFonts.bundled.map { it.label }
        palettes.forEach { assertTrue("${it.name}: ${it.font}", it.font in fonts) }
        assertTrue(TerminalFonts.DEFAULT in fonts)
    }

    @Test fun darkIsDarkAndLightIsLight() {
        palettes.forEach { p ->
            assertTrue(p.name, p.dark.isDark)
            if (p.light !== p.dark) assertFalse(p.name, p.light.isDark)
        }
    }

    @Test fun everyTextColourIsReadableInEveryPalette() {
        val onBackground = Theme.entries.filter { OptionColors.covers(it) } -
            setOf(Theme.bg_color, Theme.overlay_color, Theme.statusbar_color, Theme.navigationbar_color, Theme.mark_color, Theme.cursor_color)
        val onChip = Suggestions.entries.filter { it.name.endsWith("_text_color") }
        variants.forEach { (name, c) ->
            onBackground.forEach { assertReadable("$name ${it.name}", OptionColors.of(it, c)!!, c.background) }
            onChip.forEach { assertReadable("$name ${it.name}", OptionColors.of(it, c)!!, c.surface) }
            assertReadable("$name marked text", c.foreground, c.selection)
        }
    }

    private fun assertReadable(what: String, color: Int, on: Int) {
        val ratio = Argb.contrast(color, on)
        assertTrue("$what: contrast %.2f".format(ratio), ratio >= 3.0)
    }

    @Test fun everyColourOptionIsThemedExceptBoxesAndShadows() {
        val leftAlone = (Theme.entries + Suggestions.entries).filter { it.type() == XMLPrefsSave.COLOR && !OptionColors.covers(it) }.map { it.name }
        assertTrue(leftAlone.toString(), leftAlone.all { it.endsWith("_bg") || it.endsWith("_bgrectcolor") || it.endsWith("_shadow_color") })
    }

    @Test fun derivedAnsiColoursHaveTheRightHues() {
        val c = palettes.single { it.name == "Noctalia" }.dark
        val expected = mapOf("green" to (c.green to 120f), "yellow" to (c.yellow to 55f), "blue" to (c.blue to 220f), "magenta" to (c.magenta to 300f))
        expected.forEach { (name, v) ->
            val hue = Argb.hsl(v.first)[0]
            val off = kotlin.math.abs(hue - v.second).let { minOf(it, 360 - it) }
            assertTrue("$name has hue $hue", off <= 40)
        }
    }

    @Test fun colourMaths() {
        assertEquals(0xFF112233.toInt(), Argb.parse("#112233"))
        assertEquals(0x80112233.toInt(), Argb.parse("80112233"))
        listOf("", "#12", "red", "#GG0000", "-12345").forEach { assertEquals(it, null, Argb.parse(it)) }
        assertEquals("#FF112233", Argb.hex(0xFF112233.toInt()))
        assertEquals(21.0, Argb.contrast(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        val teal = 0xFF2E8B8B.toInt()
        val hsl = Argb.hsl(teal)
        assertEquals(teal, Argb.fromHsl(hsl[0], hsl[1], hsl[2]))
        assertNotNull(Argb.hsl(0xFFFFFFFF.toInt()))
    }
}
