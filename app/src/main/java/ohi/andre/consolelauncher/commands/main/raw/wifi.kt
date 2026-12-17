package ohi.andre.consolelauncher.commands.main.raw

import android.content.Intent
import android.provider.Settings
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack

/** Android only lets its own panel switch wifi. */
class wifi : CommandAbstraction {
    override fun exec(pack: ExecutePack): String? {
        pack.context.startActivity(Intent(Settings.Panel.ACTION_WIFI))
        return null
    }

    override fun argType() = IntArray(0)
    override fun priority() = 2
    override fun helpRes() = R.string.help_wifi
    override fun onArgNotFound(pack: ExecutePack?, indexNotFound: Int): String? = null
    override fun onNotArgEnough(pack: ExecutePack?, nArgs: Int): String? = null
}
