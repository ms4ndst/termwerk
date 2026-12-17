package ohi.andre.consolelauncher.commands.main.raw

import android.content.Intent
import android.provider.Settings
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack

/** Android only lets its own settings switch bluetooth without asking each time. */
class bluetooth : CommandAbstraction {
    override fun exec(pack: ExecutePack): String? {
        pack.context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        return null
    }

    override fun argType() = IntArray(0)
    override fun priority() = 2
    override fun helpRes() = R.string.help_bluetooth
    override fun onArgNotFound(pack: ExecutePack?, indexNotFound: Int): String? = null
    override fun onNotArgEnough(pack: ExecutePack?, nArgs: Int): String? = null
}
