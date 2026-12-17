package ohi.andre.consolelauncher.commands.main.raw

import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand
import ohi.andre.consolelauncher.terminal.Picker
import ohi.andre.consolelauncher.terminal.PickerHost
import ohi.andre.consolelauncher.theming.KeyboardTheme
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.utils.Utils

/** `theme set gruvbox`, `theme mode light`, … The theme itself lives in [ThemeEngine]. */
class theme : ParamCommand() {

    private enum class P(private vararg val types: Int) : Param {
        list {
            override fun exec(pack: ExecutePack) = numbered(ThemeEngine.paletteNames, ThemeEngine.currentPalette)
        },
        set(CommandAbstraction.PLAIN_TEXT) {
            override fun completions() = ThemeEngine.paletteNames + LauncherConfig.CUSTOM
            override fun exec(pack: ExecutePack): String? {
                val name = ThemeEngine.paletteNamed(pack.string) ?: return pack.context.getString(R.string.theme_not_found)
                return switchTo(pack, name)
            }
        },
        mode(CommandAbstraction.NO_SPACE_STRING) {
            override fun completions() = LauncherConfig.Mode.entries.map { it.name.lowercase() }
            override fun exec(pack: ExecutePack): String? {
                val wanted = pack.string
                val mode = LauncherConfig.Mode.entries.firstOrNull { it.name.equals(wanted, ignoreCase = true) }
                    ?: return pack.context.getString(R.string.theme_mode_usage)
                if (!ThemeEngine.isActive) return pack.context.getString(R.string.theme_needs_palette)
                return applied(pack, ThemeEngine.update { it.copy(mode = mode) }, "${ThemeEngine.currentPalette}, ${mode.name.lowercase()}")
            }
        },
        wallpaper(CommandAbstraction.NO_SPACE_STRING) {
            override fun completions() = listOf("now", "on", "off")
            override fun exec(pack: ExecutePack) = wallpaper(pack, home = true)
        },
        lockscreen(CommandAbstraction.NO_SPACE_STRING) {
            override fun completions() = listOf("now", "on", "off")
            override fun exec(pack: ExecutePack) = wallpaper(pack, home = false)
        },
        keyboard(CommandAbstraction.NO_SPACE_STRING) {
            override fun completions() = listOf("now", "on", "off")
            override fun exec(pack: ExecutePack) = keyboard(pack, pack.string.orEmpty().lowercase())
            override fun onNotArgEnough(pack: ExecutePack, n: Int) = keyboard(pack, "now")
        },
        info {
            override fun exec(pack: ExecutePack): String {
                val t = ThemeEngine.theme
                return listOfNotNull(
                    "theme: ${ThemeEngine.currentPalette}",
                    "mode: ${t.mode.name.lowercase()}",
                    "font: ${ThemeEngine.currentFont ?: "termwerk's own"}",
                    "wallpaper: ${onOff(t.matchingWallpaper)}",
                    "lock screen: ${onOff(t.matchingLockScreen)}",
                    "keyboard: ${onOff(t.matchingKeyboard)}",
                    (if (ThemeEngine.isActive) t.colors else t.custom).takeIf { it.isNotEmpty() }?.entries?.joinToString("\n", "changed colours:\n") { "  ${it.key} ${it.value}" },
                ).plus(ThemeEngine.errors).joinToString("\n")
            }
        },
        old {
            override fun exec(pack: ExecutePack): String? {
                val previous = ThemeEngine.theme.previous ?: return pack.context.getString(R.string.theme_old_not_found)
                return switchTo(pack, previous)
            }
        },

        // From before there were palettes.
        view {
            override fun exec(pack: ExecutePack) = list.exec(pack)
        },
        apply(CommandAbstraction.PLAIN_TEXT) {
            override fun completions() = set.completions()
            override fun exec(pack: ExecutePack) = set.exec(pack)
        };

        override fun args() = types
        override fun label() = Utils.MINUS + name
        override fun onNotArgEnough(pack: ExecutePack, n: Int): String = pack.context.getString(R.string.help_theme)
        override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.help_theme)
    }

    override fun params(): Array<String> = P.entries.map { it.label() }.toTypedArray()
    override fun paramForString(pack: MainPack?, param: String): Param? = P.entries.firstOrNull { it.label().equals(param, ignoreCase = true) }
    override fun doThings(pack: ExecutePack): String? = null
    override fun priority() = 4
    override fun helpRes() = R.string.help_theme

    override fun onNothingTyped(pack: ExecutePack): String? {
        val context = pack.context
        val host = context as? PickerHost ?: return super.onNothingTyped(pack)
        val notes = mapOf(LauncherConfig.WALLPAPER to "its colours", LauncherConfig.CUSTOM to "your colours")
        val rows = (ThemeEngine.paletteNames + LauncherConfig.CUSTOM).map { name ->
            Picker.Row(name, notes[name], colors = { dark -> ThemeEngine.colorsOf(context, name, dark) })
        }
        fun change(row: Picker.Row, dark: Boolean?) = { t: LauncherConfig.Theme ->
            val mode = when (dark) { true -> LauncherConfig.Mode.Dark; false -> LauncherConfig.Mode.Light; null -> t.mode }
            ThemeEngine.withPalette(t, row.name).copy(mode = mode)
        }
        host.openPicker(Picker(
            "themes", rows, rows.indexOfFirst { it.name.equals(ThemeEngine.currentPalette, ignoreCase = true) }, ThemeEngine.isDark,
            onShow = { row, dark -> ThemeEngine.preview(context, change(row, dark)) },
            onPick = { row, dark -> picked(pack) { applied(pack, ThemeEngine.update(change(row, dark)), ThemeEngine.currentPalette) } },
            onCancel = ThemeEngine::cancelPreview,
        ))
        return null
    }

    companion object {
        private fun onOff(on: Boolean) = if (on) "on" else "off"

        /** "  1) Ayu", with a * before the current one. */
        internal fun numbered(names: List<String>, current: String?): String {
            val width = names.size.toString().length
            return names.mapIndexed { i, name ->
                val mark = if (name.equals(current, ignoreCase = true)) "*" else " "
                "$mark${(i + 1).toString().padStart(width)}) $name"
            }.joinToString("\n")
        }

        private fun switchTo(pack: ExecutePack, name: String): String? {
            val ok = ThemeEngine.setPalette(name)
            return applied(pack, ok, ThemeEngine.currentPalette)
        }

        /** What to say about a change, after setting matching wallpapers if they're on. */
        internal fun applied(pack: ExecutePack, saved: Boolean, what: String, message: Int = R.string.theme_applied): String {
            if (!saved) return pack.context.getString(R.string.theme_unable)
            val t = ThemeEngine.theme
            val problem = if (ThemeEngine.isActive && ThemeEngine.currentPalette != LauncherConfig.WALLPAPER && (t.matchingWallpaper || t.matchingLockScreen)) {
                ThemeEngine.applyWallpaper(pack.context, t.matchingWallpaper, t.matchingLockScreen)
            } else null
            val keyboard = if (t.matchingKeyboard) KeyboardTheme.send(pack.context) else null
            return pack.context.getString(message) + " " + what + problem?.let { "\nwallpaper: $it" }.orEmpty() + keyboard?.let { "\nkeyboard: $it" }.orEmpty()
        }

        /** Runs [change] like a command: off the main thread, as wallpapers take a while, and printing what it returns. */
        internal fun picked(pack: ExecutePack, change: () -> String) {
            Thread {
                val message = change()
                ThemeEngine.cancelPreview() // in case it couldn't be saved
                Utils.sendOutput(pack.context, message)
            }.start()
        }

        private fun keyboard(pack: ExecutePack, choice: String): String {
            fun save(on: Boolean) = ThemeEngine.update { it.copy(matchingKeyboard = on) }
            if (choice == "off") return if (save(false)) "off" else pack.context.getString(R.string.theme_unable)
            if (choice != "on" && choice != "now") return pack.context.getString(R.string.theme_wallpaper_usage)
            KeyboardTheme.send(pack.context)?.let { return it }
            if (choice == "on" && !save(true)) return pack.context.getString(R.string.theme_unable)
            return pack.context.getString(R.string.theme_keyboard_sent)
        }

        private fun wallpaper(pack: ExecutePack, home: Boolean): String {
            fun save(on: Boolean) = ThemeEngine.update { if (home) it.copy(matchingWallpaper = on) else it.copy(matchingLockScreen = on) }
            val choice = pack.string.orEmpty().lowercase()
            if (choice == "off") return if (save(false)) "off" else pack.context.getString(R.string.theme_unable)
            if (choice != "on" && choice != "now") return pack.context.getString(R.string.theme_wallpaper_usage)
            ThemeEngine.applyWallpaper(pack.context, home, !home)?.let { return it }
            if (choice == "on" && !save(true)) return pack.context.getString(R.string.theme_unable)
            return pack.context.getString(R.string.theme_wallpaper_set)
        }

    }
}
