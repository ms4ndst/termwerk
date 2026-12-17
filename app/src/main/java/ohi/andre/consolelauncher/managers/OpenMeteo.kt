package ohi.andre.consolelauncher.managers

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.util.Locale

/** Forecasts for the whole world, free for apps without ads. They want to be named where their data is shown. */
object OpenMeteo {
    const val NAME = "Open-Meteo.com"

    /** Two decimals are about a kilometre: enough for the weather, and it doesn't tell them where you live. */
    @JvmStatic
    fun url(latitude: Double, longitude: Double): String = String.format(
        Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code", latitude, longitude,
    )

    fun parse(json: String): Weather? = runCatching {
        val now = Json.parseToJsonElement(json).jsonObject.getValue("current").jsonObject
        fun number(name: String) = now[name]?.jsonPrimitive?.doubleOrNull
        Weather(number("temperature_2m")!!, number("weather_code")?.toInt()?.let(SKIES::get).orEmpty(), NAME)
    }.getOrNull()

    fun searchUrl(name: String, language: String): String = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
        .addQueryParameter("name", name).addQueryParameter("count", "1").addQueryParameter("language", language).build().toString()

    fun parseSearch(json: String): Position? = runCatching {
        val found = Json.parseToJsonElement(json).jsonObject.getValue("results").jsonArray.first().jsonObject
        fun number(name: String) = found.getValue(name).jsonPrimitive.doubleOrNull!!
        Position(number("latitude"), number("longitude"), found.getValue("name").jsonPrimitive.content)
    }.getOrNull()

    /** The codes of the World Meteorological Organization, in words like SMHI's. */
    private val SKIES = mapOf(
        0 to "Clear sky", 1 to "Nearly clear", 2 to "Halfclear sky", 3 to "Overcast", 45 to "Fog", 48 to "Freezing fog",
        51 to "Light drizzle", 53 to "Moderate drizzle", 55 to "Heavy drizzle", 56 to "Light freezing drizzle", 57 to "Heavy freezing drizzle",
        61 to "Light rain", 63 to "Moderate rain", 65 to "Heavy rain", 66 to "Light freezing rain", 67 to "Heavy freezing rain",
        71 to "Light snow", 73 to "Moderate snow", 75 to "Heavy snow", 77 to "Snow grains",
        80 to "Light rain showers", 81 to "Moderate rain showers", 82 to "Heavy rain showers", 85 to "Light snow showers", 86 to "Heavy snow showers",
        95 to "Thunderstorm", 96 to "Thunderstorm with hail", 97 to "Heavy thunderstorm", 99 to "Thunderstorm with heavy hail",
    )
}
