package ohi.andre.consolelauncher.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForecastsTest {
    private val tokyo = Position(35.69, 139.69, "Tokyo")
    private val prague = Position(50.088, 14.4208, "Prague")
    private val good = Forecasts.Answer(200, """{"current":{"temperature_2m":3.3,"weather_code":3}}""")
    private val asked = mutableListOf<String>()

    private fun fetch(place: Position, vararg answers: Forecasts.Answer): Forecast {
        val left = answers.toMutableList()
        return Forecasts.fetch(place, 0) { url -> asked += url; left.removeAt(0) }
    }

    @Test
    fun `asks again if the service has a hiccup`() {
        assertEquals("3° Overcast", fetch(tokyo, Forecasts.Answer(502, "<html>"), good).weather?.short)
        assertEquals(2, asked.size)
    }

    @Test
    fun `gives up after two tries`() {
        assertNull(fetch(tokyo, Forecasts.Answer(503, ""), Forecasts.Answer(503, "")).weather)
        assertEquals(2, asked.size)
    }

    @Test
    fun `doesn't ask again when it's asked too much`() {
        assertNull(fetch(tokyo, Forecasts.Answer(429, "")).weather)
        assertEquals(1, asked.size)
    }

    @Test
    fun `places just outside SMHI's area get the other one`() {
        assertEquals(OpenMeteo.NAME, fetch(prague, Forecasts.Answer(404, "Requested point is out of bounds"), good).weather?.source)
        assertEquals(listOf(true, false), asked.map { "smhi.se" in it })
    }
}
