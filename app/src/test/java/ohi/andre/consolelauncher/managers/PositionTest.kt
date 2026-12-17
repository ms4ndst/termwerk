package ohi.andre.consolelauncher.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PositionTest {
    @Test fun readsWhatItWrites() {
        val place = Position.parse(Position(55.60497, 13.0038, "Malmö").toString())!!
        assertEquals("55.6050,13.0038,Malmö", place.toString())
        assertEquals("Malmö", place.label)
    }

    @Test fun theNameIsOptional() {
        val place = Position.parse("59.33, 18.06")!!
        assertEquals(59.33, place.latitude, 0.0)
        assertEquals(18.06, place.longitude, 0.0)
        assertEquals("59.33, 18.06", place.label)
        assertEquals("59.3300,18.0600", place.toString())
    }

    /** These come from the settings file, so they mustn't break anything. */
    @Test fun somethingElseIsNull() {
        listOf("", "null", "x,y", "Malmö", "59.33", "59.33,", ",", "91,0", "0,181", "NaN,0", "2673730").forEach { assertNull(it, Position.parse(it)) }
    }

    @Test fun everyKnownPlaceIsOneOfAKind() {
        assertEquals(Places.known.size, Places.known.map { Places.plain(it.name) }.toSet().size)
        Places.known.forEach {
            assertNotNull(Position.parse(it.toString()))
            assert(it.latitude in 54.0..71.0 && it.longitude in 4.0..31.0) { it.toString() }
        }
    }

    @Test fun accentsDontMatter() {
        assertEquals(Places.plain("Malmö"), Places.plain(" MALMO "))
        assertEquals(Places.plain("København"), Places.plain("kobenhavn"))
    }
}
