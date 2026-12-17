package ohi.andre.consolelauncher.utils

import kotlinx.serialization.json.JsonPrimitive
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import java.io.File

/** What things were called while the app still had T-UI's name, so nobody loses files or settings. */
object OldNames {
    private const val FOLDER = "t-ui"
    private const val NOTIFICATION = "tui_notification"
    private val PRIORITIES = mapOf("tui_priority" to "termwerk_priority", "tuiweather_priority" to "weather_priority", "tuixt_priority" to "edit_priority")

    /** Settings the original always wrote down, so these values don't mean someone chose them. */
    val defaults = mapOf<XMLPrefsSave, String>(
        Behavior.termwerk_notification_title to "T-UI", Behavior.termwerk_notification_subtitle to "T-UI is running",
    )

    /** Gives the folder with people's files its new name, the first time [folder] is needed. */
    @JvmStatic
    fun moveFolder(folder: File) {
        val old = File(folder.parentFile, FOLDER)
        if (!folder.exists() && old.isDirectory) old.renameTo(folder)
    }

    fun setting(name: String): String = PRIORITIES[name] ?: if (name.startsWith(NOTIFICATION)) "termwerk" + name.removePrefix("tui") else name

    /** If both names are there, the new one counts. */
    fun settings(all: Map<String, JsonPrimitive>): Map<String, JsonPrimitive> {
        if (all.keys.none { setting(it) != it }) return all
        return all.mapKeys { setting(it.key) } + all.filterKeys { setting(it) == it }
    }
}
