package ohi.andre.consolelauncher.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnsiTest {
    private val palette = List(16) { it }
    private fun parse(s: String) = Ansi.parse(s, palette)
    private fun text(s: String) = parse(s).joinToString("") { it.text }

    @Test fun plainTextNeedsNothing() {
        assertFalse(Ansi.needed("total 4\nåäö ✓"))
        assertTrue(Ansi.needed("\u001B[31mred"))
        assertTrue(Ansi.needed("a\tb"))
    }

    @Test fun coloursUseThePalette() {
        val runs = parse("\u001B[1;31mred\u001B[0m plain \u001B[92;44mx")
        assertEquals(listOf("red", " plain ", "x"), runs.map { it.text })
        assertEquals(Ansi.Style(foreground = 1, bold = true), runs[0].style)
        assertEquals(Ansi.Style(), runs[1].style)
        assertEquals(Ansi.Style(foreground = 10, background = 4), runs[2].style)
    }

    @Test fun extendedColours() {
        val red = 0xFFFF0000.toInt()
        assertEquals(red, parse("\u001B[38;2;255;0;0mx")[0].style.foreground)
        assertEquals(red, parse("\u001B[38:2::255:0:0mx")[0].style.foreground)
        assertEquals(red, parse("\u001B[38;5;196mx")[0].style.foreground)
        assertEquals(3, parse("\u001B[48;5;3mx")[0].style.background)
        // what follows a colour still counts
        assertTrue(parse("\u001B[38;5;196;1mx")[0].style.bold)
    }

    @Test fun otherCodesAreDropped() {
        assertEquals("ab", text("a\u001B[2K\u001B[1;1Hb"))
        assertEquals("link", text("\u001B]8;;http://x\u001B\\link\u001B]8;;\u0007"))
        assertEquals("ok", text("\rok\b"))
    }

    @Test fun unfinishedAndOddCodesDontCrash() {
        for (s in listOf("\u001B", "\u001B[", "\u001B[31", "\u001B]0;t", "\u001B[38m", "\u001B[38;5mx", "\u001B[38;2;1mx", "\u001B[;mx", "\u001B[999mx", "\u001B[38;5;999mx")) parse(s)
    }

    @Test fun tabsLineUp() {
        assertEquals("a       b\nabc     d", text("a\tb\nabc\td"))
    }
}
