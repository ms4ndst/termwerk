package ohi.andre.consolelauncher.managers

import android.content.Context
import ohi.andre.consolelauncher.R
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.math.roundToInt

/** [source] is who the forecast is from. */
class Weather(val celsius: Double, val sky: String, val source: String) {
    /** "5° Halfclear sky", for the status line. */
    val short: String get() = "${celsius.roundToInt()}° $sky".trim()
}

/** The weather at a place, or the text that says why there isn't any. */
class Forecast(val weather: Weather?, private val problem: Int, private val code: Int = 0) {
    fun problem(context: Context): String = context.getString(problem) + if (code == 0) "" else " ($code)"
}

/** SMHI where it has forecasts, as it's the better one there, and Open-Meteo for the rest of the world. */
object Forecasts {
    private const val RETRY_MS = 1000L

    @JvmStatic
    fun fetch(client: OkHttpClient, place: Position): Forecast = fetch(place) { url ->
        client.newCall(Request.Builder().url(url).build()).execute().use { Answer(it.code, it.body!!.string()) }
    }

    internal class Answer(val code: Int, val text: String)

    internal fun fetch(place: Position, pause: Long = RETRY_MS, get: (String) -> Answer): Forecast = try {
        (if (Smhi.mayCover(place)) get(Smhi.url(place.latitude, place.longitude)).takeIf { it.code == 200 }?.let { Smhi.parse(it.text) } else null)
            ?.let { Forecast(it, 0) }
            ?: openMeteo(OpenMeteo.url(place.latitude, place.longitude), pause, get)
    } catch (_: IOException) {
        Forecast(null, R.string.no_internet)
    }

    private fun openMeteo(url: String, pause: Long, get: (String) -> Answer): Forecast {
        var answer = get(url)
        if (answer.code >= 500) { // it's often fine again right after
            Thread.sleep(pause)
            answer = get(url)
        }
        if (answer.code != 200) return Forecast(null, R.string.weather_busy, answer.code)
        val weather = OpenMeteo.parse(answer.text)
        return Forecast(weather, if (weather == null) R.string.weather_unreadable else 0)
    }
}
