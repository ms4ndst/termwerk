package ohi.andre.consolelauncher.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class OpenMeteoTest {
    @Test fun readsTheWeather() {
        val w = OpenMeteo.parse("""{"latitude":40.7,"current_units":{"temperature_2m":"°C"},"current":{"time":"2026-12-17T11:45","temperature_2m":-3.6,"weather_code":73}}""")!!
        assertEquals("-4° Moderate snow", w.short)
        assertEquals("Open-Meteo.com", w.source)
    }

    @Test fun unknownCodesHaveNoWords() {
        assertEquals("1°", OpenMeteo.parse("""{"current":{"temperature_2m":1.0,"weather_code":12}}""")!!.short)
    }

    @Test fun somethingElseIsNull() {
        listOf("", "<html>", "{}", """{"error":true,"reason":"x"}""", """{"current":{}}""").forEach { assertNull(it, OpenMeteo.parse(it)) }
        listOf("", "{}", """{"results":[]}""").forEach { assertNull(it, OpenMeteo.parseSearch(it)) }
    }

    @Test fun onlyAboutWhereYouAre() {
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=-33.87&longitude=151.21&current=temperature_2m,weather_code", OpenMeteo.url(-33.86785, 151.20732))
    }

    @Test fun findsPlaces() {
        assertEquals("https://geocoding-api.open-meteo.com/v1/search?name=S%C3%A3o%20Paulo%26x&count=1&language=en", OpenMeteo.searchUrl("São Paulo&x", "en"))
        assertEquals("40.7143,-74.0060,New York", OpenMeteo.parseSearch("""{"results":[{"id":1,"name":"New York","latitude":40.71427,"longitude":-74.00597}]}""").toString())
    }

    @Test fun smhiIsOnlyAskedNearby() {
        assertFalse(Smhi.mayCover(Position(40.7, -74.0)))
        assertFalse(Smhi.mayCover(Position(-33.9, 151.2)))
    }
}
