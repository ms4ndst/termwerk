package ohi.andre.consolelauncher.commands.main.raw

import android.app.Activity
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.managers.Places
import ohi.andre.consolelauncher.managers.Whereabouts
import ohi.andre.consolelauncher.utils.Utils

class location : CommandAbstraction {
    override fun exec(pack: ExecutePack): String? {
        val context = pack.context
        Whereabouts.find(context as Activity) { place, problem ->
            val text = if (place == null) context.getString(problem) else {
                val name = Places.named(context, place).name
                "Lat: ${place.latitude}; Long: ${place.longitude}" + if (name.isEmpty()) "" else " ($name)"
            }
            Utils.sendOutput(context, text)
        }
        return null
    }

    override fun argType() = IntArray(0)
    override fun priority() = 3
    override fun helpRes() = R.string.help_location
    override fun onArgNotFound(pack: ExecutePack?, indexNotFound: Int): String? = null
    override fun onNotArgEnough(pack: ExecutePack?, nArgs: Int): String? = null
}
