package ohi.andre.consolelauncher.theming

import android.content.ContextWrapper
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ThemeEngineTest {
    @get:Rule val tmp = TemporaryFolder()
    private val context = ContextWrapper(null)
    private val config get() = File(tmp.root, "config.json")

    private fun load(firstRun: Boolean = true) = ThemeEngine.load(context, tmp.root, firstRun)
    private fun color(hex: String) = "#FF$hex"

    @Test fun firstStartGetsAPaletteAndWritesTheConfig() {
        load()
        assertTrue(ThemeEngine.isActive)
        assertEquals("Catppuccin", ThemeEngine.currentPalette)
        assertEquals(color("1E1E2E"), ThemeEngine.valueOf(Theme.bg_color))
        assertTrue(config.readText().contains("\"palette\": \"Catppuccin\""))
        assertTrue(ThemeEngine.errors.isEmpty())
    }

    @Test fun updatingKeepsTheColoursPeopleHave() {
        load(firstRun = false)
        assertFalse(ThemeEngine.isActive)
        assertNull(ThemeEngine.valueOf(Theme.bg_color))
        assertNull(ThemeEngine.typeface(context))
        assertFalse(ThemeEngine.write(context, Theme.input_color, "#FF0000"))
    }

    @Test fun suggestionsFollowThePaletteToo() {
        load()
        ThemeEngine.setPalette(context, "Gruvbox")
        assertEquals(color("3C3836"), ThemeEngine.valueOf(Suggestions.apps_bg_color))
        assertNull(ThemeEngine.valueOf(Suggestions.suggestions_size))
    }

    @Test fun switchingRemembersThePreviousAndSurvivesARestart() {
        load()
        ThemeEngine.setPalette(context, "Nord")
        load()
        assertEquals("Nord", ThemeEngine.currentPalette)
        assertEquals("Catppuccin", ThemeEngine.theme.previous)
        ThemeEngine.setPalette(context, "nord") // again: nothing to go back to changes
        assertEquals("Catppuccin", ThemeEngine.theme.previous)
    }

    @Test fun lightMode() {
        load()
        ThemeEngine.update(context) { it.copy(mode = LauncherConfig.Mode.Light) }
        assertEquals(color("EFF1F5"), ThemeEngine.valueOf(Theme.bg_color))
        assertFalse(ThemeEngine.isDark)
    }

    @Test fun aPreviewIsntSavedAndGoesAwayAgain() {
        load()
        val before = config.readText()
        ThemeEngine.preview(context) { ThemeEngine.withPalette(it, "Nord") }
        ThemeEngine.preview(context) { ThemeEngine.withPalette(it, "Gruvbox") }
        assertEquals("Gruvbox", ThemeEngine.currentPalette)
        assertEquals(before, config.readText())
        ThemeEngine.cancelPreview()
        assertEquals("Catppuccin", ThemeEngine.currentPalette)
        ThemeEngine.cancelPreview() // nothing to cancel
        assertEquals("Catppuccin", ThemeEngine.currentPalette)
    }

    @Test fun savingAfterPreviewsRemembersTheThemeFromBefore() {
        load()
        ThemeEngine.preview(context) { ThemeEngine.withPalette(it, "Nord") }
        ThemeEngine.preview(context) { ThemeEngine.withPalette(it, "Gruvbox") }
        ThemeEngine.setPalette(context, "Gruvbox")
        ThemeEngine.cancelPreview()
        assertEquals("Gruvbox", ThemeEngine.currentPalette)
        assertEquals("Catppuccin", ThemeEngine.theme.previous)
        load()
        assertEquals("Gruvbox", ThemeEngine.currentPalette)
    }

    @Test fun singleColoursOverrideThePaletteUntilResetOrSwitched() {
        load()
        val own = ThemeEngine.valueOf(Theme.input_color)
        assertTrue(ThemeEngine.write(context, Theme.input_color, "#123456"))
        assertEquals(color("123456"), ThemeEngine.valueOf(Theme.input_color))
        assertTrue(ThemeEngine.write(context, Theme.input_color, Theme.input_color.defaultValue())) // config reset
        assertEquals(own, ThemeEngine.valueOf(Theme.input_color))

        ThemeEngine.write(context, Theme.input_color, "#123456")
        ThemeEngine.setPalette(context, "Nord")
        assertTrue(ThemeEngine.theme.colors.isEmpty())
    }

    @Test fun aBrokenEditKeepsTheLastGoodThemeAndIsNeverLost() {
        load()
        ThemeEngine.setPalette(context, "Nord")
        config.writeText("{ \"theme\": { \"palette\": ")
        load()
        assertEquals("Nord", ThemeEngine.currentPalette)
        assertTrue(ThemeEngine.errors.single().startsWith("config.json:"))
        ThemeEngine.setPalette(context, "One")
        assertEquals("{ \"theme\": { \"palette\": ", File(tmp.root, "config.json.broken").readText())
        assertTrue(LauncherConfig.parse(config.readText()).isSuccess)
    }

    @Test fun commentsAndUnknownKeysAreFine() {
        config.writeText("""{ // mine
            "theme": { "palette": "rose pine", "mode": "dark", "later": 1, }, }""")
        load()
        assertEquals("Rosé Pine", ThemeEngine.currentPalette)
    }

    @Test fun mistakesInTheConfigAreNamedAndWorkedAround() {
        config.writeText("""{ "theme": { "palette": "Nope", "font": "Nope Mono", "colors": { "input_color": "reddish" } } }""")
        load()
        assertEquals("Catppuccin", ThemeEngine.currentPalette)
        assertEquals("JetBrains Mono", ThemeEngine.currentFont)
        assertEquals(3, ThemeEngine.errors.size)
    }

    @Test fun ownPalettesJoinTheListAndReplaceBuiltInsByName() {
        File(tmp.root, "palettes").mkdirs()
        File(tmp.root, "palettes/nord.json").writeText("""{ "name": "Nord", "primary": "#ff8800", "surface": "#101010" }""")
        File(tmp.root, "palettes/ink.json").writeText("""{ "name": "Ink", "font": "VT323", "primary": "#ff8800", "surface": "#000000" }""")
        File(tmp.root, "palettes/bad.json").writeText("{}")
        load()
        assertEquals(1, ThemeEngine.paletteNames.count { it == "Nord" })
        assertTrue(ThemeEngine.errors.single().startsWith("palettes/bad.json:"))
        ThemeEngine.setPalette(context, "Nord")
        assertEquals(color("101010"), ThemeEngine.valueOf(Theme.bg_color))
        ThemeEngine.setPalette(context, "Ink")
        assertEquals("VT323", ThemeEngine.currentFont)
    }

    @Test fun namesAreForgivingAndNumbersMatchTheList() {
        load()
        assertEquals("Tokyo-Night", ThemeEngine.paletteNamed("tokyo night"))
        assertEquals("Synthwave '84", ThemeEngine.paletteNamed("synthwave 84"))
        assertEquals("Gruvbox", ThemeEngine.paletteNamed("gruvbox"))
        assertEquals("Ayu", ThemeEngine.paletteNamed("1"))
        assertEquals("custom", ThemeEngine.paletteNamed("custom"))
        listOf("0", "999", "", "nope", "!").forEach { assertNull(it, ThemeEngine.paletteNamed(it)) }
        assertEquals("theme", ThemeEngine.fontNamed("Theme"))
        assertEquals("Fira Code", ThemeEngine.fontNamed("firacode"))
    }

    @Test fun fontFilesGroupIntoFamiliesShownInTheirRegular() {
        assertEquals(
            mapOf("Bold" to "Bold.otf", "Iosevka" to "Iosevka-Regular.ttf", "my font" to "my_font.TTF", "Thin Only" to "Thin Only-Thin.ttf"),
            TerminalFonts.families(listOf("Iosevka-Bold.ttf", "Iosevka-Regular.ttf", "Iosevka-Italic.ttf", "my_font.TTF", "Bold.otf", "Thin Only-Thin.ttf", "notes.txt")),
        )
    }
}
