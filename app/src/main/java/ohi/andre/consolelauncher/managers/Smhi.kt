package ohi.andre.consolelauncher.managers

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ohi.andre.consolelauncher.R
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.roundToInt

/** Forecasts from SMHI, the Swedish weather service. They cover northern Europe, and need no key. */
object Smhi {
    class Weather(val celsius: Double, val sky: String) {
        /** "5° Halfclear sky", for the status line. */
        val short: String get() = "${celsius.roundToInt()}° $sky".trim()
    }

    /** Positions have to be within the area, and can't have many decimals. */
    @JvmStatic
    fun url(latitude: Double, longitude: Double): String = String.format(
        Locale.US, "https://opendata-download-metfcst.smhi.se/api/category/snow1g/version/1/geotype/point/lon/%.4f/lat/%.4f/data.json", longitude, latitude,
    )

    /** The weather at a place, or the text that says why there isn't any. */
    class Forecast(val weather: Weather?, val problem: Int)

    fun fetch(client: OkHttpClient, place: Position): Forecast = try {
        client.newCall(Request.Builder().url(url(place.latitude, place.longitude)).build()).execute().use { response ->
            val weather = if (response.isSuccessful) parse(response.body!!.string()) else null
            Forecast(weather, if (weather != null) 0 else if (response.code == OUTSIDE) R.string.weather_outside else R.string.weather_unreadable)
        }
    } catch (_: IOException) {
        Forecast(null, R.string.no_internet)
    }

    /** The response for a place they have no forecasts for. */
    const val OUTSIDE = 404

    @JvmStatic fun isFor(url: String) = "smhi.se" in url

    /** The forecast for the hour closest to [now]; null if there's none. */
    @JvmStatic
    @JvmOverloads
    fun parse(json: String, now: Instant = Instant.now()): Weather? = runCatching {
        val closest = Json.parseToJsonElement(json).jsonObject.getValue("timeSeries").jsonArray.map { it.jsonObject }
            .minBy { Duration.between(now, Instant.parse(it.getValue("time").jsonPrimitive.content)).abs() }
        val data = closest.getValue("data").jsonObject
        Weather(number(data, "air_temperature")!!, sky(number(data, "symbol_code")?.toInt()))
    }.getOrNull()

    private fun number(data: JsonObject, name: String) = data[name]?.jsonPrimitive?.doubleOrNull

    private val SKIES = listOf(
        "Clear sky", "Nearly clear", "Variable cloudiness", "Halfclear sky", "Cloudy", "Overcast", "Fog",
        "Light rain showers", "Moderate rain showers", "Heavy rain showers", "Thunderstorm",
        "Light sleet showers", "Moderate sleet showers", "Heavy sleet showers",
        "Light snow showers", "Moderate snow showers", "Heavy snow showers",
        "Light rain", "Moderate rain", "Heavy rain", "Thunder", "Light sleet", "Moderate sleet", "Heavy sleet",
        "Light snow", "Moderate snow", "Heavy snow",
    )

    private fun sky(code: Int?) = code?.let { SKIES.getOrNull(it - 1) }.orEmpty()
}
