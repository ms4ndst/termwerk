package ohi.andre.consolelauncher.managers.xml

import android.content.ContextWrapper
import kotlinx.serialization.json.JsonPrimitive
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Notifications
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.ThemeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val config get() = LauncherConfig.parse(file("config.json").readText()).getOrThrow()

    private fun file(name: String) = File(tmp.root, name)
    @Before fun forget() { ThemeEngine.takeImported() } // the engine is shared between tests

    private fun load() = ThemeEngine.load(ContextWrapper(null), tmp.root)

    @Test fun onlyWhatDiffersFromTheDefaultIsSaved() {
        load()
        assertTrue(config.settings.isEmpty())
        assertTrue(Settings.set(Ui.input_bottom, "false"))
        assertTrue(Settings.set(Ui.input_output_size, "18"))
        assertTrue(Settings.set(Ui.username, "me"))
        assertEquals(mapOf("input_bottom" to JsonPrimitive(false), "input_output_size" to JsonPrimitive(18), "username" to JsonPrimitive("me")), config.settings)
        assertFalse(XMLPrefsManager.getBoolean(Ui.input_bottom))
        assertEquals(18, XMLPrefsManager.getInt(Ui.input_output_size))

        Settings.set(Ui.input_bottom, Ui.input_bottom.defaultValue())
        assertFalse("input_bottom" in config.settings)
        assertTrue(XMLPrefsManager.getBoolean(Ui.input_bottom))
    }

    @Test fun settingsSurviveARestartAndAThemeChange() {
        load()
        Settings.set(Ui.username, "me")
        ThemeEngine.setPalette("Nord")
        load()
        assertEquals("me", Settings.get(Ui.username))
        assertEquals("Nord", ThemeEngine.currentPalette)
    }

    @Test fun anEmptyValueIsAValue() {
        load()
        Settings.set(Ui.input_prefix, "")
        assertEquals("", Settings.get(Ui.input_prefix))
    }

    @Test fun valuesOfTheWrongTypeAreTurnedDown() {
        assertTrue(Settings.problem(Ui.show_ram, "maybe") != null)
        assertTrue(Settings.problem(Ui.time_size, "big") != null)
        assertEquals(null, Settings.problem(Ui.show_ram, "TRUE"))
        assertEquals(null, Settings.problem(Ui.time_size, "15"))
        assertEquals(null, Settings.problem(Notifications.show_notifications, "enabled"))
    }

    @Test fun aSettingWithChoicesTakesOnlyThose() {
        assertTrue("thin-still" in Settings.problem(Ui.cursor_style, "round")!!)
        for (style in listOf("blink", "still", "thin", "thin-still")) assertEquals(null, Settings.problem(Ui.cursor_style, style))
    }

    @Test fun everyDefaultFitsItsType() {
        val typed = XMLPrefsRoot.options.filter { it.type() == XMLPrefsSave.BOOLEAN || it.type() == XMLPrefsSave.INTEGER || it.choices() != null }
        assertEquals(emptyList<String>(), typed.mapNotNull { Settings.problem(it, it.defaultValue()) })
        assertEquals(null, Settings.problem(Ui.ram_index, "2.5"))
    }

    @Test fun coloursGoToTheTheme() {
        load()
        Settings.set(Theme.input_color, "#112233")
        assertTrue(config.settings.isEmpty())
        assertEquals("#FF112233", config.theme.colors["input_color"])
        assertEquals("#FF112233", Settings.get(Theme.input_color))
    }

    @Test fun valuesThatMakeNoSenseFallBackToTheDefault() {
        file("config.json").writeText("""{ "settings": { "input_output_size": "big", "input_botom": true, "show_hints": 3, "input_color": "#ffffff", "theme_priority": 5 } }""")
        load()
        assertEquals(Ui.input_output_size.defaultValue().toInt(), XMLPrefsManager.getInt(Ui.input_output_size))
        assertEquals(4, ThemeEngine.errors.size)
        assertTrue(ThemeEngine.errors.toString(), ThemeEngine.errors.any { "input_botom" in it })
        assertEquals("5", Settings.get("theme_priority"))
    }

    @Test fun oldXmlFilesAreTakenOverOnce() {
        val ui = """<?xml version="1.0" encoding="UTF-8"?><UI><input_bottom value="false"/><username value="Åsa &amp; co"/><show_ram value="true"/><weather_index value="7"/><gone_long_ago value="1"/></UI>"""
        file("ui.xml").writeText(ui)
        file("behavior.xml").writeText("""<BEHAVIOR><weather_format value="Weather: %main, Temp: %temp"/><show_hints value="true"/><tui_notification_title value="T-UI"/><max_lines value="20"/></BEHAVIOR>""")
        file("cmd.xml").writeText("""<CMD><default_search value="-dd"/><theme_priority value="5"/></CMD>""")
        file("suggestions.xml").writeText("""<SUGGESTIONS><apps_bg_color value="#123456"/><suggestions_size value="11"/></SUGGESTIONS>""")
        file("theme.xml").writeText("<THEME></THEME>")
        load()

        assertEquals("custom", ThemeEngine.currentPalette)
        assertEquals(mapOf("apps_bg_color" to "#FF123456"), config.theme.custom)
        assertEquals("#FF123456", Settings.get(Suggestions.apps_bg_color))
        val expected = listOf("input_bottom" to "false", "username" to "Åsa & co", "max_lines" to "20", "default_search" to "-dd", "theme_priority" to "5", "suggestions_size" to "11")
        assertEquals(expected.toMap(), config.settings.mapValues { it.value.content })
        assertEquals(Behavior.weather_format.defaultValue(), Settings.get(Behavior.weather_format))

        listOf("ui", "behavior", "cmd", "suggestions", "theme").forEach { assertFalse(it, file("$it.xml").exists()) }
        assertEquals(ui, file("imported/ui.xml").readText())
        assertEquals(5, ThemeEngine.takeImported().size)

        // Later changes aren't undone by the next start.
        Settings.set(Ui.username, "me")
        load()
        assertEquals("me", Settings.get(Ui.username))
        assertTrue(ThemeEngine.takeImported().isEmpty())
    }

    @Test fun filesWithDataKeepIt() {
        file("notifications.xml").writeText("""<NOTIFICATIONS><show_notifications value="true"/><com.example.mail enabled="true" color="#ff0000"/><filter value="ads.*"/></NOTIFICATIONS>""")
        load()
        assertTrue(XMLPrefsManager.getBoolean(Notifications.show_notifications))
        val left = file("notifications.xml").readText()
        assertFalse("show_notifications" in left)
        assertTrue("com.example.mail" in left && "ads.*" in left)
        assertEquals(listOf("notifications.xml"), ThemeEngine.takeImported())
        load()
        assertTrue(ThemeEngine.takeImported().isEmpty())
    }

    @Test fun aBrokenXmlFileStaysWhereItIsAndIsReported() {
        file("ui.xml").writeText("<UI><input_bottom value=")
        file("toolbar.xml").writeText("""<TOOLBAR><show_toolbar value="false"/></TOOLBAR>""")
        load()
        assertTrue(file("ui.xml").exists())
        assertTrue(ThemeEngine.errors.single().startsWith("ui.xml"))
        assertEquals("false", config.settings.getValue("show_toolbar").content)
    }

    @Test fun xmlFilesWaitUntilConfigJsonCanBeRead() {
        file("config.json").writeText("{ oops")
        file("ui.xml").writeText("""<UI><input_bottom value="false"/></UI>""")
        load()
        assertTrue(file("ui.xml").exists())
        assertEquals("{ oops", file("config.json").readText())
    }

    @Test fun namesAreUnique() {
        val names = XMLPrefsRoot.options.map { it.label() }
        assertEquals(names.distinct(), names)
    }
}
