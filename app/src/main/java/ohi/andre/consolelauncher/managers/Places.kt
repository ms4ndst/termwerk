package ohi.andre.consolelauncher.managers

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import ohi.andre.consolelauncher.managers.xml.Settings
import ohi.andre.consolelauncher.managers.xml.options.Behavior
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/** A place on the map. As text it's what weather_location holds: "55.6050,13.0038,Malmö", where the name may be left out. */
class Position(val latitude: Double, val longitude: Double, val name: String = "") {
    val label: String get() = name.ifEmpty { String.format(Locale.US, "%.2f, %.2f", latitude, longitude) }

    override fun toString() = String.format(Locale.US, "%.4f,%.4f", latitude, longitude) + if (name.isEmpty()) "" else ",$name"

    companion object {
        /** Null if [text] isn't a position. */
        @JvmStatic
        fun parse(text: String): Position? {
            val parts = text.split(",", limit = 3).map { it.trim() }
            val latitude = parts[0].toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: return null
            val longitude = parts.getOrNull(1)?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: return null
            return Position(latitude, longitude, parts.getOrElse(2) { "" })
        }
    }
}

/** The places the weather can be for. */
object Places {
    /** Where the weather is for, or null for where the phone is. */
    val chosen: Position? get() = Position.parse(Settings.get(Behavior.weather_location))

    /** Every place in the list: bigger Nordic towns first, then the capitals of all other countries. */
    val known: List<Position> by lazy { nordic + Capitals.all.map { it.position } }

    /** The country of a capital, if it's one of [known]. */
    fun country(place: Position): String? = Capitals.all.firstOrNull { it.position === place }?.country?.ifEmpty { null }

    /** The capital of a country by its English name. */
    internal fun capital(country: String): Position? {
        val name = plain(country)
        if (name.isEmpty()) return null
        Capitals.all.firstOrNull { plain(it.country) == name }?.let { return it.position }
        return nordicCapitals[name]?.let { town -> nordic.first { it.name == town } }
    }

    private val nordicCapitals = mapOf("denmark" to "København", "estonia" to "Tallinn", "finland" to "Helsinki", "norway" to "Oslo", "sweden" to "Stockholm")

    internal val nordic = listOf(
        Position(57.0488, 9.9217, "Aalborg"), Position(56.1629, 10.2039, "Aarhus"), Position(60.3913, 5.3221, "Bergen"),
        Position(67.2804, 14.4049, "Bodø"), Position(57.7210, 12.9401, "Borås"), Position(59.3717, 16.5077, "Eskilstuna"),
        Position(60.6749, 17.1413, "Gävle"), Position(57.7089, 11.9746, "Göteborg"), Position(56.6745, 12.8578, "Halmstad"),
        Position(60.1699, 24.9384, "Helsinki"), Position(56.0465, 12.6945, "Helsingborg"), Position(57.7826, 14.1618, "Jönköping"),
        Position(56.6634, 16.3568, "Kalmar"), Position(59.3793, 13.5036, "Karlstad"), Position(67.8558, 20.2253, "Kiruna"),
        Position(55.6761, 12.5683, "København"), Position(56.0294, 14.1567, "Kristianstad"), Position(58.1467, 7.9956, "Kristiansand"),
        Position(58.4108, 15.6214, "Linköping"), Position(65.5848, 22.1547, "Luleå"), Position(55.7047, 13.1910, "Lund"),
        Position(55.6050, 13.0038, "Malmö"), Position(58.5877, 16.1924, "Norrköping"), Position(55.4038, 10.4024, "Odense"),
        Position(59.9139, 10.7522, "Oslo"), Position(65.0121, 25.4651, "Oulu"), Position(58.9700, 5.7331, "Stavanger"),
        Position(59.3293, 18.0686, "Stockholm"), Position(62.3908, 17.3069, "Sundsvall"), Position(59.4370, 24.7536, "Tallinn"),
        Position(61.4978, 23.7610, "Tampere"), Position(69.6492, 18.9553, "Tromsø"), Position(63.4305, 10.3951, "Trondheim"),
        Position(60.4518, 22.2666, "Turku"), Position(63.8258, 20.2630, "Umeå"), Position(59.8586, 17.6389, "Uppsala"),
        Position(57.6348, 18.2948, "Visby"), Position(59.6099, 16.5448, "Västerås"), Position(56.8777, 14.8091, "Växjö"),
        Position(59.2753, 15.2134, "Örebro"), Position(63.1792, 14.6357, "Östersund"),
    )

    private const val PREFS = "places"
    private const val RECENT = "recent"
    private const val MAX_RECENT = 5

    /** Places that were looked up, the latest first. */
    fun recent(context: Context): List<Position> =
        context.getSharedPreferences(PREFS, 0).getString(RECENT, null).orEmpty().lines().mapNotNull(Position::parse)

    fun remember(context: Context, place: Position) {
        if (known.any { it.name == place.name }) return
        val all = (listOf(place) + recent(context).filter { it.label != place.label }).take(MAX_RECENT)
        context.getSharedPreferences(PREFS, 0).edit().putString(RECENT, all.joinToString("\n")).apply()
    }

    /**
     * Finds a place by name, or a country's capital; asks the network if it isn't a known one, so not on the main thread.
     * Null if there's no such place.
     */
    @Throws(IOException::class)
    fun search(context: Context, client: OkHttpClient, name: String): Position? {
        (known + recent(context)).firstOrNull { plain(it.name) == plain(name) }?.let { return it }
        capital(name)?.let { return it }
        @Suppress("DEPRECATION")
        val found = if (!Geocoder.isPresent()) null else
            runCatching { Geocoder(context, Locale.getDefault()).getFromLocationName(name, 1) }.getOrNull()?.firstOrNull()
        // "usa" and "tyskland" are countries too, and the middle of one isn't where people want the weather for
        if (found != null && town(found) == null && found.countryCode != null) {
            capital(Locale("", found.countryCode).getDisplayCountry(Locale.ENGLISH))?.let { return it }
        }
        if (found != null) return Position(found.latitude, found.longitude, oneLine(town(found) ?: found.featureName ?: name))
        // Phones without Google's services have no Geocoder.
        val answer = client.newCall(Request.Builder().url(OpenMeteo.searchUrl(name, Locale.getDefault().language)).build()).execute().use { it.body!!.string() }
        return runCatching { OpenMeteo.parseSearch(answer) }.getOrNull()
    }

    /** The same place with the name of its town, if it didn't have one. Asks the network, so not on the main thread. */
    @JvmStatic
    fun named(context: Context, place: Position): Position {
        if (place.name.isNotEmpty()) return place
        @Suppress("DEPRECATION")
        val address = if (!Geocoder.isPresent()) null else
            runCatching { Geocoder(context, Locale.getDefault()).getFromLocation(place.latitude, place.longitude, 1) }.getOrNull()?.firstOrNull()
        val name = address?.locality ?: near(place)?.name ?: address?.let(::town) ?: return place
        return Position(place.latitude, place.longitude, oneLine(name))
    }

    private fun town(address: Address): String? = address.locality ?: address.subLocality ?: address.subAdminArea ?: address.adminArea

    private fun oneLine(name: String) = name.replace('\n', ' ').trim()

    /** The closest known town, if it's close enough to be in it. */
    private fun near(place: Position): Position? = known.map { it to metres(it, place) }.minBy { it.second }.takeIf { it.second < 10_000 }?.first

    private fun metres(a: Position, b: Position) = FloatArray(1).also { Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, it) }[0]

    /** "Malmö" and "malmo" are the same, and so are "København" and "kobenhavn". */
    internal fun plain(name: String): String =
        Normalizer.normalize(name.trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace('ø', 'o').replace("æ", "ae")
}
