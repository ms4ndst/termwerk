package ohi.andre.consolelauncher.commands.main.raw

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.UIManager
import ohi.andre.consolelauncher.commands.CommandAbstraction
import ohi.andre.consolelauncher.commands.ExecutePack
import ohi.andre.consolelauncher.commands.main.MainPack
import ohi.andre.consolelauncher.commands.main.Param
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand
import ohi.andre.consolelauncher.managers.Forecasts
import ohi.andre.consolelauncher.managers.OpenMeteo
import ohi.andre.consolelauncher.managers.Position
import ohi.andre.consolelauncher.managers.Places
import ohi.andre.consolelauncher.managers.Whereabouts
import ohi.andre.consolelauncher.managers.xml.Settings
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.terminal.Picker
import ohi.andre.consolelauncher.terminal.PickerHost
import ohi.andre.consolelauncher.utils.Links
import ohi.andre.consolelauncher.utils.Utils
import ohi.andre.consolelauncher.utils.interfaces.Reloadable
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/** The weather in the status line. "weather" alone opens a list of places to pick from. */
class weather : ParamCommand() {

    private enum class P(private vararg val types: Int) : Param {
        location(CommandAbstraction.PLAIN_TEXT) {
            override fun completions() = listOf(CURRENT) + Places.known.map { it.name }
            override fun exec(pack: ExecutePack): String {
                val context = pack.context
                val typed = pack.string.trim()
                if (typed.equals(CURRENT, ignoreCase = true)) return choose(pack, null)
                val place = try {
                    Position.parse(typed) ?: Places.search(context, (pack as MainPack).client, typed)
                } catch (_: IOException) {
                    return context.getString(R.string.no_internet)
                } ?: return context.getString(R.string.weather_no_place) + " " + typed
                if (place.name.isNotEmpty()) Places.remember(context, place)
                return choose(pack, place)
            }
            override fun onNotArgEnough(pack: ExecutePack, n: Int): String? = openPicker(pack)
        },
        update {
            override fun exec(pack: ExecutePack): String? {
                if (!shown()) return pack.context.getString(R.string.weather_disabled)
                refresh(pack.context)
                return null
            }
        },
        enable {
            override fun exec(pack: ExecutePack): String? = show(pack, true)
        },
        disable {
            override fun exec(pack: ExecutePack): String? = show(pack, false)
        },
        auto(CommandAbstraction.BOOLEAN) {
            override fun completions() = listOf("true", "false")
            override fun exec(pack: ExecutePack): String? {
                Settings.set(Behavior.weather_auto_update, pack.boolean.toString())
                refresh(pack.context)
                return null
            }
        },
        tutorial {
            override fun exec(pack: ExecutePack): String? {
                pack.context.startActivity(Utils.webPage(Links.WEATHER))
                return null
            }
        };

        override fun args() = types
        override fun label() = Utils.MINUS + name
        override fun onNotArgEnough(pack: ExecutePack, n: Int): String? = pack.context.getString(R.string.help_weather)
        override fun onArgNotFound(pack: ExecutePack, index: Int): String = pack.context.getString(R.string.output_invalidarg)
    }

    override fun params(): Array<String> = P.entries.map { it.label() }.toTypedArray()
    override fun paramForString(pack: MainPack?, param: String): Param? = P.entries.firstOrNull { it.label().equals(param, ignoreCase = true) }
    override fun doThings(pack: ExecutePack): String? = null
    override fun priority() = 2
    override fun helpRes() = R.string.help_weather
    override fun onNothingTyped(pack: ExecutePack): String? = openPicker(pack)

    /** Looks up the weather of the rows that are gone through, and where the phone is for the first one. */
    private class Previews(private val context: Activity, private val client: OkHttpClient, private val here: Picker.Row, private val places: MutableMap<Picker.Row, Position>) {
        private val executor = Executors.newSingleThreadScheduledExecutor()
        private var next: Future<*>? = null
        private val asked = mutableSetOf<Picker.Row>()

        fun locate() = Whereabouts.find(context) { place, problem ->
            if (place == null) here.note = context.getString(problem)
            else {
                val named = Places.named(context, place)
                here.note = named.label
                runCatching { executor.execute { places[here] = named; ask(here) } } // fails if the list was closed
            }
        }

        /** Not right away, as people pass by many rows. */
        fun show(row: Picker.Row) {
            next?.cancel(false)
            next = executor.schedule({ ask(row) }, 300, TimeUnit.MILLISECONDS)
        }

        private fun ask(row: Picker.Row) {
            val place = places[row] ?: return
            if (!asked.add(row)) return
            val forecast = Forecasts.fetch(client, place)
            val text = forecast.weather?.short ?: forecast.problem(context).also { asked -= row }
            row.note = listOfNotNull(if (row === here) place.label else Places.country(place), text).joinToString(", ")
        }

        fun stop() {
            executor.shutdownNow()
        }
    }

    companion object {
        private const val CURRENT = "current location"

        private fun shown() = Settings.get(Ui.show_weather).toBoolean()

        private fun refresh(context: Context) {
            LocalBroadcastManager.getInstance(context.applicationContext).sendBroadcast(Intent(UIManager.ACTION_WEATHER_MANUAL_UPDATE))
        }

        private fun show(pack: ExecutePack, on: Boolean): String? {
            Settings.set(Ui.show_weather, on.toString())
            val launcher = pack.context as Reloadable
            launcher.addMessage(Ui.show_weather.parent().label, "${Ui.show_weather.label()} -> $on")
            launcher.reload()
            return null
        }

        /** Null for wherever the phone is. */
        private fun choose(pack: ExecutePack, place: Position?): String {
            if (!Settings.set(Behavior.weather_location, place?.toString() ?: Behavior.weather_location.defaultValue())) return pack.context.getString(R.string.config_not_saved)
            if (shown()) refresh(pack.context) else show(pack, true)
            return pack.context.getString(R.string.weather_place) + " " + (place?.label ?: CURRENT)
        }

        private fun openPicker(pack: ExecutePack): String? {
            val context = pack.context
            val host = context as? PickerHost ?: return context.getString(R.string.help_weather)
            val chosen = Places.chosen
            val listed = (Places.recent(context) + Places.known).let { all ->
                // what's typed as a position isn't in the lists
                if (chosen == null || all.any { it.toString() == chosen.toString() }) all else listOf(chosen) + all
            }
            val here = Picker.Row(CURRENT, context.getString(R.string.weather_locating))
            val places = listed.associateByTo(LinkedHashMap()) { Picker.Row(it.label, Places.country(it)) }
            val rows = listOf(here) + places.keys
            val start = if (chosen == null) 0 else rows.indexOfFirst { places[it]?.toString() == chosen.toString() }

            val forecasts = Previews(context as Activity, (pack as MainPack).client, here, places)
            host.openPicker(Picker(
                "weather from SMHI and ${OpenMeteo.NAME}", rows, start, dark = null,
                onShow = { row, _ -> forecasts.show(row) },
                onPick = { row, _ ->
                    val place = if (row === here) null else places[row]
                    forecasts.stop()
                    Thread { Utils.sendOutput(context, choose(pack, place)) }.start()
                },
                onCancel = forecasts::stop,
            ))
            forecasts.locate()
            forecasts.show(rows[start])
            return null
        }
    }
}
