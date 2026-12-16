package ohi.andre.consolelauncher.commands.main.raw

import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.terminal.Fastfetch

class fastfetch : CommandAbstraction {
    override fun exec(pack: ExecutePack): String = Fastfetch.text(pack.context)
    override fun argType(): IntArray = IntArray(0)
    override fun priority() = 3
    override fun helpRes() = R.string.help_fastfetch
    override fun onArgNotFound(pack: ExecutePack?, indexNotFound: Int): String? = null
    override fun onNotArgEnough(pack: ExecutePack?, nArgs: Int): String? = null
}
