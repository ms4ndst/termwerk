package ohi.andre.consolelauncher.managers.xml

import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Apps
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Cmd
import ohi.andre.consolelauncher.managers.xml.options.Notifications
import ohi.andre.consolelauncher.managers.xml.options.Reply
import ohi.andre.consolelauncher.managers.xml.options.Rss
import ohi.andre.consolelauncher.managers.xml.options.Suggestions
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.managers.xml.options.Toolbar
import ohi.andre.consolelauncher.managers.xml.options.Ui

/**
 * The groups the settings come in. Each used to be an XML file; [hasData] if that file also holds something else, and
 * so is still there.
 */
enum class XMLPrefsRoot(options: Array<out XMLPrefsSave>, val hasData: Boolean = false) {
    THEME(Theme.values()),
    UI(Ui.values()),
    BEHAVIOR(Behavior.values()),
    SUGGESTIONS(Suggestions.values()),
    TOOLBAR(Toolbar.values()),
    APPS(Apps.values()),
    CMD(Cmd.values()),
    NOTIFICATIONS(Notifications.values(), hasData = true),
    RSS(Rss.values(), hasData = true),
    REPLY(Reply.values(), hasData = true);

    @JvmField val enums: List<XMLPrefsSave> = options.toList()
    val label: String = name.lowercase()
    val file: String = "$label.xml"

    companion object {
        @JvmStatic val options: List<XMLPrefsSave> by lazy { entries.flatMap { it.enums } }
        @JvmStatic val byName: Map<String, XMLPrefsSave> by lazy { options.associateBy { it.label() } }
        /** What people can open and edit, next to the palettes and fonts folders. */
        @JvmStatic val files = listOf("config.json", "alias.txt", "notifications.xml", "reply.xml", "rss.xml", "regex.xml", "htmlextract.xml", "notes.xml")
    }
}
