package ohi.andre.consolelauncher.utils

import kotlinx.serialization.json.JsonPrimitive
import ohi.andre.consolelauncher.theming.LauncherConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OldNamesTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun settingsKeepTheirValues() {
        val config = LauncherConfig.parse("""{"settings":{"tui_notification":true,"tui_notification_title":"hi","tuiweather_priority":5,"ram_size":14}}""").getOrThrow()
        assertEquals(
            mapOf("termwerk_notification" to "true", "termwerk_notification_title" to "hi", "weather_priority" to "5", "ram_size" to "14"),
            config.settings.mapValues { it.value.content },
        )
    }

    @Test fun theNewNameWins() {
        val both = mapOf("termwerk_notification" to JsonPrimitive(false), "tui_notification" to JsonPrimitive(true))
        assertEquals(mapOf("termwerk_notification" to JsonPrimitive(false)), OldNames.settings(both))
        assertEquals(OldNames.settings(both), OldNames.settings(both.entries.reversed().associate { it.toPair() }))
    }

    @Test fun theFolderMovesOnce() {
        val old = temp.newFolder("t-ui").also { File(it, "config.json").writeText("mine") }
        val new = File(temp.root, "termwerk")
        OldNames.moveFolder(new)
        assertEquals("mine", File(new, "config.json").readText())
        assertFalse(old.exists())

        File(temp.newFolder("t-ui"), "config.json").writeText("another")
        OldNames.moveFolder(new)
        assertEquals("mine", File(new, "config.json").readText())
    }
}
