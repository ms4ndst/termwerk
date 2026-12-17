package ohi.andre.consolelauncher.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class SmhiTest {
    private fun hour(time: String, celsius: String, symbol: Int) = """{"time":"$time","data":{"air_temperature":$celsius,"wind_speed":5.3,"symbol_code":$symbol}}"""
    private val forecast = """{"createdTime":"2026-12-16T11:31:12Z","geometry":{"type":"Point","coordinates":[18.077207, 59.330360]},"timeSeries":[
        ${hour("2026-12-16T12:00:00Z", "5.1", 4)},${hour("2026-12-16T13:00:00Z", "-2", 18)},${hour("2026-12-16T14:00:00Z", "0.4", 27)}]}"""

    @Test fun takesTheClosestHour() {
        val w = Smhi.parse(forecast, Instant.parse("2026-12-16T13:20:00Z"))!!
        assertEquals(-2.0, w.celsius, 0.0)
        assertEquals("Light rain", w.sky)
        assertEquals("Halfclear sky", Smhi.parse(forecast, Instant.parse("2026-12-16T01:00:00Z"))!!.sky)
        assertEquals("Heavy snow", Smhi.parse(forecast, Instant.parse("2026-12-17T01:00:00Z"))!!.sky)
    }

    @Test fun somethingElseIsNull() {
        listOf("", "<html>", "{}", """{"timeSeries":[]}""").forEach { assertNull(it, Smhi.parse(it)) }
    }

    @Test fun positionsHaveFewDecimals() {
        assertEquals("https://opendata-download-metfcst.smhi.se/api/category/snow1g/version/1/geotype/point/lon/18.0686/lat/59.3293/data.json", Smhi.url(59.32932349, 18.06858128))
    }

    @Test fun theShortVersionHasNoDecimals() {
        assertEquals("5° Halfclear sky", Weather(5.1, "Halfclear sky", Smhi.NAME).short)
        assertEquals("0°", Weather(-0.3, "", Smhi.NAME).short)
    }
}
