package ohi.andre.consolelauncher.commands.main.raw

import android.content.ActivityNotFoundException
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.UIManager
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand
import ohi.andre.consolelauncher.managers.xml.Settings
import ohi.andre.consolelauncher.managers.xml.XMLPrefsRoot
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.terminal.TerminalStyle
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.OptionColors
import ohi.andre.consolelauncher.theming.TerminalFonts
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.utils.Utils
import java.io.File

/** `config set input_bottom false`, `config ls ui`, … The values live in [Settings]. */
class config : ParamCommand() {

    private enum class P(private vararg val types: Int) : Param {
        set(CommandAbstraction.CONFIG_ENTRY, CommandAbstraction.PLAIN_TEXT) {
            override fun exec(pack: ExecutePack) = change(pack, pack.prefsSave, pack.string.orEmpty())
            // `config set username` with no value empties it.
            override fun onNotArgEnough(pack: ExecutePack, n: Int) =
                if (n < 2) super.onNotArgEnough(pack, n) else change(pack, pack.args[1] as XMLPrefsSave, "")
        },
        append(CommandAbstraction.CONFIG_ENTRY, CommandAbstraction.PLAIN_TEXT) {
            override fun exec(pack: ExecutePack): String {
                val option = pack.prefsSave
                return change(pack, option, Settings.get(option) + pack.string)
            }
        },
        erase(CommandAbstraction.CONFIG_ENTRY) {
            override fun exec(pack: ExecutePack) = change(pack, pack.prefsSave, "")
        },
        reset(CommandAbstraction.CONFIG_ENTRY) {
            override fun exec(pack: ExecutePack) = pack.prefsSave.let { change(pack, it, it.defaultValue()) }
        },
        get(CommandAbstraction.CONFIG_ENTRY) {
            override fun exec(pack: ExecutePack) = shown(Settings.get(pack.prefsSave))
        },
        info(CommandAbstraction.CONFIG_ENTRY) {
            override fun exec(pack: ExecutePack) = pack.prefsSave.let {
                "${it.info()}\ntype: ${it.type()}\ndefault: ${shown(it.defaultValue())}\nnow: ${shown(Settings.get(it))}"
            }
        },
        ls(CommandAbstraction.PLAIN_TEXT) {
            override fun completions() = XMLPrefsRoot.entries.map { it.label } + CHANGED
            override fun exec(pack: ExecutePack): String {
                // The groups used to be files, like ui.xml.
                val name = pack.string.trim().removeSuffix(".xml")
                if (name.equals(CHANGED, ignoreCase = true)) return list(XMLPrefsRoot.entries, onlyChanged = true).ifEmpty { "nothing" }
                val group = XMLPrefsRoot.entries.firstOrNull { it.label.equals(name, ignoreCase = true) }
                    ?: return pack.context.getString(R.string.config_no_group) + " " + completions().joinToString(", ")
                return list(listOf(group), onlyChanged = false)
            }
            override fun onNotArgEnough(pack: ExecutePack, n: Int) = list(XMLPrefsRoot.entries, onlyChanged = false)
        },
        file(CommandAbstraction.CONFIG_FILE) {
            override fun exec(pack: ExecutePack) = open(pack, pack.string)
            override fun onNotArgEnough(pack: ExecutePack, n: Int) = open(pack, XMLPrefsRoot.files.first())
            override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.output_filenotfound)
        },
        fontsize(CommandAbstraction.INT) {
            override fun exec(pack: ExecutePack): String? {
                val size = pack.int.toString()
                val saved = Settings.set(SIZES.associateWith { size })
                return pack.context.getString(if (saved) R.string.config_needs_restart else R.string.config_not_saved)
            }
        },
        apply(CommandAbstraction.FILE) {
            override fun exec(pack: ExecutePack) = apply(pack, pack.get(File::class.java))
            override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.output_filenotfound)
        };

        override fun args() = types
        override fun label() = Utils.MINUS + name
        override fun onNotArgEnough(pack: ExecutePack, n: Int): String? = pack.context.getString(R.string.help_config)
        override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.output_invalidarg)
    }

    override fun params(): Array<String> = P.entries.map { it.label() }.toTypedArray()
    override fun paramForString(pack: MainPack?, param: String): Param? = P.entries.firstOrNull { it.label().equals(param, ignoreCase = true) }
    override fun doThings(pack: ExecutePack): String? = null
    override fun priority() = 4
    override fun helpRes() = R.string.help_config

    companion object {
        private const val CHANGED = "changed"
        private val SIZES = listOf(
            Ui.device_size, Ui.ram_size, Ui.network_size, Ui.storage_size, Ui.battery_size, Ui.notes_size, Ui.time_size,
            Ui.weather_size, Ui.unlock_size, Ui.input_output_size,
        )

        /** Only for the prompt, which is redone when a setting changes. */
        private val PROMPT = setOf(Ui.username, Ui.show_session_info, Behavior.session_info_format)

        private fun shown(value: String) = value.ifEmpty { "\"\"" }

        /** Changes a setting and says what it is now, and whether that shows yet. */
        internal fun change(pack: ExecutePack, option: XMLPrefsSave, value: String): String {
            if (OptionColors.covers(option) && value.isNotEmpty() && Settings.color(value) == null) {
                return pack.context.getString(R.string.output_invalidcolor) + " " + value
            }
            Settings.problem(option, value)?.let { return it }
            if (!Settings.set(option, value)) return pack.context.getString(R.string.config_not_saved)
            if (option == Behavior.unlock_counter_cycle_start) {
                pack.context.getSharedPreferences(UIManager.PREFS_NAME, 0).edit()
                    .putLong(UIManager.NEXT_UNLOCK_CYCLE_RESTART, 0).putInt(UIManager.UNLOCK_KEY, 0).apply()
            }
            val now = "${option.label()}: ${shown(Settings.get(option))}"
            return if (OptionColors.covers(option) || option in TerminalStyle.options || option in PROMPT) now else now + "\n" + pack.context.getString(R.string.config_needs_restart)
        }

        /** "* input_bottom=false": a star for what isn't at its default. */
        private fun list(groups: List<XMLPrefsRoot>, onlyChanged: Boolean) = groups.mapNotNull { group ->
            val lines = group.enums.mapNotNull {
                val value = Settings.get(it)
                val changed = if (OptionColors.covers(it)) isChangedColor(it) else value != it.defaultValue()
                if (onlyChanged && !changed) null else "${if (changed) "*" else " "} ${it.label()}=$value"
            }
            if (lines.isEmpty()) null else "${group.label}\n${lines.joinToString("\n")}"
        }.joinToString("\n")

        private fun isChangedColor(option: XMLPrefsSave): Boolean {
            val theme = ThemeEngine.theme
            return option.label() in (if (ThemeEngine.currentPalette == LauncherConfig.CUSTOM) theme.custom else theme.colors)
        }

        private fun open(pack: ExecutePack, name: String): String? {
            val file = File(Utils.getFolder(), name)
            if (!file.exists()) return pack.context.getString(R.string.output_filenotfound)
            return try {
                pack.context.startActivity(Utils.openFile(pack.context, file))
                null
            } catch (e: ActivityNotFoundException) {
                "${pack.context.getString(R.string.config_no_editor)} \"edit ${file.absolutePath}\""
            }
        }

        /** Takes a file people made or got elsewhere: a font, a palette, or XML settings or a theme from the original or an older version. */
        private fun apply(pack: ExecutePack, file: File): String {
            val folder = Utils.getFolder()
            val target = when {
                TerminalFonts.accepts(file.name) -> File(folder, "fonts/${file.name}")
                XMLPrefsRoot.entries.any { it.file.equals(file.name, ignoreCase = true) && !it.hasData } -> File(folder, file.name.lowercase())
                else -> File(folder, file.name)
            }
            if (file.canonicalPath != target.canonicalPath) runCatching {
                Utils.insertOld(target) // if there's one already, it's kept in old/
                file.copyTo(target, overwrite = true)
            }.onFailure { return it.toString() }
            if (target.parentFile != folder || target.extension != "xml") return target.absolutePath
            val taken = ThemeEngine.importXml()
            if (XMLPrefsRoot.THEME.file in taken) ThemeEngine.setPalette(LauncherConfig.CUSTOM)
            return if (taken.isEmpty()) target.absolutePath else pack.context.getString(R.string.config_imported) + " " + taken.joinToString(", ")
        }
    }
}
