package ohi.andre.consolelauncher.theming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteImportTest {
    private fun ok(file: String, text: String) =
        (PaletteImport.parse(file, text) as? PaletteImport.Result.Ok)?.palette ?: error("not parsed: ${PaletteImport.parse(file, text)}")
    private fun c(hex: String) = Argb.opaque(hex)

    @Test fun noctaliaSchemeWithBothModes() {
        val p = ok("ignored.json", """
            { "name": "Everforest", "font": "Victor Mono",
              "dark":  { "mPrimary": "#A7C080", "mSurface": "#2D353B", "mOnSurface": "#D3C6AA", "mSurfaceVariant": "#343F44", "mOutline": "#475258" },
              "light": { "mPrimary": "#8DA101", "mSurface": "#FDF6E3", "mOnSurface": "#5C6A72" }, }
        """)
        assertEquals("Everforest", p.name)
        assertEquals("Victor Mono", p.font)
        assertEquals(c("2D353B"), p.dark.background)
        assertEquals(c("343F44"), p.dark.surface)
        assertEquals(c("475258"), p.dark.outline)
        assertEquals(c("FDF6E3"), p.light.background)
        assertEquals(p.light.primary, p.light.secondary) // missing roles are derived
    }

    @Test fun plainKeysAndOneMode() {
        val p = ok("my_theme.json", """{ "primary": "#ff8800", "surface": "#101010", "on_surface": "#eeeeee" }""")
        assertEquals("my theme", p.name)
        assertSame(p.dark, p.light)
        assertEquals(c("EEEEEE"), p.dark.foreground)
    }

    @Test fun base16UsesItsOwnTerminalColoursAndDerivesTheOtherMode() {
        val hex = "282828 3c3836 504945 665c54 bdae93 d5c4a1 ebdbb2 fbf1c7 fb4934 fe8019 fabd2f b8bb26 8ec07c 83a598 d3869b d65d0e".split(" ")
        val yaml = "system: \"base16\"\nname: \"Gruvbox dark, medium\"\nvariant: \"dark\"\npalette:\n" +
            hex.mapIndexed { i, h -> "  base0%X: \"#%s\"".format(i, h) }.joinToString("\n")
        val p = ok("gruvbox.yaml", yaml)
        assertEquals("Gruvbox dark, medium", p.name)
        assertEquals(c("282828"), p.dark.background)
        assertEquals(c("FB4934"), p.dark.red)
        assertEquals(c("B8BB26"), p.dark.green)
        assertEquals(c("FABD2F"), p.dark.yellow)
        assertEquals(c("83A598"), p.dark.blue)
        assertEquals(c("FBF1C7"), p.light.background) // flipped ramp
        assertEquals(c("504945"), p.light.foreground)
    }

    @Test fun windowsTerminalScheme() {
        val p = ok("x.json", """
            { "name": "Campbell", "background": "#0C0C0C", "foreground": "#CCCCCC", "cursorColor": "#FFFFFF", "selectionBackground": "#264F78",
              "black": "#0C0C0C", "red": "#C50F1F", "green": "#13A10E", "yellow": "#C19C00", "blue": "#0037DA", "purple": "#881798",
              "cyan": "#3A96DD", "white": "#CCCCCC", "brightBlack": "#767676", "brightRed": "#E74856", "brightGreen": "#16C60C",
              "brightYellow": "#F9F1A5", "brightBlue": "#3B78FF", "brightPurple": "#B4009E", "brightCyan": "#61D6D6", "brightWhite": "#F2F2F2" }
        """)
        assertEquals(c("881798"), p.dark.magenta)
        assertEquals(c("F2F2F2"), p.dark.ansi[15])
        assertEquals(c("FFFFFF"), p.dark.cursor)
        assertEquals(c("264F78"), p.dark.selection)
    }

    @Test fun badFilesSayWhy() {
        val missing = PaletteImport.parse("x.yaml", "base00: \"000000\"\nbase01: \"111111\"")
        assertTrue(missing is PaletteImport.Result.Error && "base02" in missing.message)
        assertTrue(PaletteImport.parse("x.json", """{ "hello": 1 }""") is PaletteImport.Result.Error)
        assertTrue(PaletteImport.parse("x.json", "not json") is PaletteImport.Result.Error)
        val short = PaletteImport.parse("x.json", """{ "background": "#000000", "foreground": "#ffffff", "brightBlack": "#111111" }""")
        assertTrue(short is PaletteImport.Result.Error && "brightWhite" in short.message)
    }
}
