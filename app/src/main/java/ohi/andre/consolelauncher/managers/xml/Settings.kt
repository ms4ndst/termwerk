package ohi.andre.consolelauncher.managers.xml

import android.graphics.Color
import kotlinx.serialization.json.JsonPrimitive
import ohi.andre.consolelauncher.commands.CommandsPreferences
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.theming.Argb
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.OptionColors
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.utils.OldNames
import org.w3c.dom.Element
import org.w3c.dom.Text
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The values of the settings. They're in config.json under "settings", but only those that differ from the default, so
 * the file stays short and shows what was changed. Colours a theme decides belong to [ThemeEngine].
 */
object Settings {
    @JvmStatic
    fun get(option: XMLPrefsSave): String {
        if (OptionColors.covers(option)) return ThemeEngine.valueOf(option) ?: option.defaultValue()
        return get(option.label()) ?: option.defaultValue()
    }

    /** For names that aren't in a group, like a command's priority. */
    @JvmStatic
    fun get(name: String): String? = ThemeEngine.config.settings[name]?.content

    /** False if it couldn't be saved. */
    @JvmStatic
    fun set(option: XMLPrefsSave, value: String): Boolean =
        if (OptionColors.covers(option)) ThemeEngine.write(option, value) else set(mapOf(option to value))

    fun set(values: Map<XMLPrefsSave, String>): Boolean = ThemeEngine.updateConfig { config ->
        config.copy(settings = values.entries.fold(config.settings) { all, (option, value) -> with(all, option, value) })
    }

    @JvmStatic
    fun set(name: String, value: Int): Boolean = ThemeEngine.updateConfig { it.copy(settings = it.settings + (name to JsonPrimitive(value))) }

    private fun with(all: Map<String, JsonPrimitive>, option: XMLPrefsSave, value: String) =
        if (value == option.defaultValue()) all - option.label() else all + (option.label() to json(option, value))

    private fun json(option: XMLPrefsSave, value: String): JsonPrimitive = when (option.type()) {
        XMLPrefsSave.BOOLEAN -> value.lowercase().toBooleanStrictOrNull()?.let(::JsonPrimitive)
        XMLPrefsSave.INTEGER -> value.toIntOrNull()?.let(::JsonPrimitive)
        else -> null
    } ?: JsonPrimitive(value)

    /** Mistakes in hand-written settings, which would otherwise just do nothing. */
    fun problems(config: LauncherConfig): List<String> = config.settings.mapNotNull { (name, value) ->
        val option = XMLPrefsRoot.byName[name]
        when {
            option == null -> if (name.endsWith(CommandsPreferences.PRIORITY_SUFFIX)) null else "there's no setting called \"$name\""
            OptionColors.covers(option) -> "$name is a colour of the theme, so it goes under \"theme\", in \"colors\""
            else -> problem(option, value.content)
        }
    }

    /** Why [option] can't be [value], or null if it can. */
    fun problem(option: XMLPrefsSave, value: String): String? = when {
        option.type() == XMLPrefsSave.BOOLEAN && value.lowercase() !in BOOLEANS -> "${option.label()}: should be true or false"
        // Positions in the status line can be in between, like 2.5.
        option.label().endsWith("_index") && value.toFloatOrNull() != null -> null
        option.type() == XMLPrefsSave.INTEGER && value.toIntOrNull() == null -> "${option.label()}: \"$value\" isn't a whole number"
        option.choices()?.contains(value) == false -> "${option.label()}: should be ${option.choices()?.joinToString(", ")}"
        else -> null
    }

    /** In the XML files every setting was written down, so these don't mean someone chose them. */
    private val OLD_DEFAULTS = mapOf<XMLPrefsSave, String>(
        Ui.weather_index to "7", Behavior.show_hints to "true",
    ) + OldNames.defaults

    private val BOOLEANS = setOf("true", "false", "enabled") // show_notifications also takes "enabled"

    /** "#ff8800" and friends, or a name Android knows, like "red". */
    fun color(text: String): Int? = Argb.parse(text) ?: runCatching { Color.parseColor(text.trim()) }.getOrNull()

    // ------------------------------------------------------------ the XML files from before

    /** Where the imported files are kept. */
    const val IMPORTED = "imported"

    class Import(val config: LauncherConfig, val files: List<String>, val errors: List<String>, private val finish: () -> Unit) {
        /** Puts the files away. Call once [config] is saved. */
        fun finish() = finish.invoke()
    }

    /**
     * Takes over the settings from the XML files in [folder], if there are any. Colours from theme.xml and
     * suggestions.xml become those of the theme "custom".
     */
    fun importXml(folder: File, config: LauncherConfig): Import? {
        val errors = mutableListOf<String>()
        val done = mutableListOf<Pair<XMLPrefsRoot, () -> Unit>>()
        var settings = config.settings
        val custom = config.theme.custom.toMutableMap()

        for (root in XMLPrefsRoot.entries) {
            val file = File(folder, root.file).takeIf { it.isFile } ?: continue
            val document = runCatching { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file) }.getOrElse {
                if (!root.hasData) errors += "${root.file} has a mistake in it, so its settings aren't used: ${it.message}"
                continue
            }
            val nodes = document.documentElement.childNodes.let { all -> (0 until all.length).map(all::item) }.filterIsInstance<Element>()
            val found = nodes.filter { node ->
                node.hasAttribute(XMLPrefsManager.VALUE_ATTRIBUTE) && (root.enums.any { it.label() == OldNames.setting(node.tagName) } || isPriority(root, OldNames.setting(node.tagName)))
            }
            if (found.isEmpty() && root.hasData) continue
            for (node in found) {
                val value = node.getAttribute(XMLPrefsManager.VALUE_ATTRIBUTE)
                val option = root.enums.firstOrNull { it.label() == OldNames.setting(node.tagName) }
                when {
                    option == null -> value.toIntOrNull()?.let { settings = settings + (OldNames.setting(node.tagName) to JsonPrimitive(it)) }
                    // These were the default for another weather service.
                    option == Behavior.weather_format && ("Weather:" in value || "Temp:" in value) -> Unit
                    OLD_DEFAULTS[option] == value -> Unit
                    OptionColors.covers(option) -> color(value)?.let {
                        if (it == color(option.defaultValue())) custom -= option.label() else custom[option.label()] = Argb.hex(it)
                    }
                    else -> settings = with(settings, option, value)
                }
            }
            done += root to {
                val kept = generateSequence(0) { it + 1 }.map { File(File(folder, IMPORTED), if (it == 0) root.file else "${root.file}.$it") }.first { !it.exists() }
                file.copyTo(kept)
                if (root.hasData) {
                    found.forEach { node ->
                        node.previousSibling?.takeIf { it is Text && it.data.isBlank() }?.let { it.parentNode.removeChild(it) } // its line break
                        node.parentNode.removeChild(node)
                    }
                    XMLPrefsManager.writeTo(document, file)
                } else file.delete()
            }
        }
        if (done.isEmpty() && errors.isEmpty()) return null
        return Import(config.copy(theme = config.theme.copy(custom = custom), settings = settings), done.map { it.first.file }, errors) { done.forEach { it.second() } }
    }

    private fun isPriority(root: XMLPrefsRoot, name: String) = root == XMLPrefsRoot.CMD && name.endsWith(CommandsPreferences.PRIORITY_SUFFIX)
}
