package ohi.andre.consolelauncher.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastfetchTest {
    private fun lines(columns: Int) = Fastfetch.layout("me@phone", listOf("OS" to "Android 15", "Host" to "A very long name for a phone, really"), columns)
        .let { Ansi.parse(it, Ansi.XTERM) }.joinToString("") { it.text }.lines()

    @Test fun nothingIsWiderThanTheScreen() {
        for (columns in listOf(24, 30, 37, 43, 80)) assertTrue("$columns", lines(columns).all { it.length <= columns })
    }

    @Test fun theLogoIsLeftOutWhenItDoesntFit() {
        assertTrue(lines(43)[3].startsWith("/   o   o   \\"))
        assertTrue(lines(43)[0].endsWith("me@phone"))
        assertEquals("me@phone", lines(30)[0])
        assertFalse(lines(30).any { "o   o" in it })
    }

    @Test fun factsAreShort() {
        assertEquals("5m", Fastfetch.uptime(5 * 60_000L))
        assertEquals("2h 0m", Fastfetch.uptime(120 * 60_000L))
        assertEquals("3d 0h 1m", Fastfetch.uptime((3 * 1440 + 1) * 60_000L))
        assertEquals("1.5 / 225 GiB", Fastfetch.usage(3L shl 29, 225L shl 30))
        assertEquals("Fairphone FP5", Fastfetch.host("Fairphone", "FP5"))
        assertEquals("Google Pixel", Fastfetch.host("google", "Google Pixel"))
    }
}
