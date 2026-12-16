package ohi.andre.consolelauncher.commands.main.raw

import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.tuils.Tuils

/** `font list`, `font set fira code`; `font set theme` goes back to the theme's own. */
class font : ParamCommand() {

    private enum class P(private vararg val types: Int) : Param {
        list {
            override fun exec(pack: ExecutePack) = theme.numbered(ThemeEngine.fontNames, ThemeEngine.currentFont)
        },
        set(CommandAbstraction.PLAIN_TEXT) {
            override fun completions() = ThemeEngine.fontNames + LauncherConfig.FONT_THEME + LauncherConfig.FONT_SYSTEM
            override fun exec(pack: ExecutePack): String? {
                val name = ThemeEngine.fontNamed(pack.string) ?: return pack.context.getString(R.string.font_not_found)
                return theme.applied(pack, ThemeEngine.update(pack.context) { it.copy(font = name) }, "font $name")
            }
        };

        override fun args() = types
        override fun label() = Tuils.MINUS + name
        override fun onNotArgEnough(pack: ExecutePack, n: Int): String = pack.context.getString(R.string.help_font)
        override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.help_font)
    }

    override fun params(): Array<String> = P.entries.map { it.label() }.toTypedArray()
    override fun paramForString(pack: MainPack?, param: String): Param? = P.entries.firstOrNull { it.label().equals(param, ignoreCase = true) }
    override fun doThings(pack: ExecutePack): String? = null
    override fun priority() = 4
    override fun helpRes() = R.string.help_font
}
