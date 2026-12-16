package ohi.andre.consolelauncher.managers

import ohi.andre.consolelauncher.managers.suggestions.Fuzzy
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FuzzyTest {
    private val apps = listOf("Calculator", "Calendar", "Camera", "Chrome", "Clock", "Contacts", "Gmail", "Google", "Google Maps", "Play Store", "Settings", "Spotify", "YouTube")
    private fun top(query: String) = Fuzzy.top(query, apps, 5) { it }.map { it.item }

    @Test fun lettersInOrderAreEnough() {
        assertEquals("Google Maps", top("gmp").first())
        assertEquals("Google Maps", top("gmaps").first())
        assertEquals("Play Store", top("ps").first())
        assertEquals("Spotify", top("sptf").first())
        assertEquals("YouTube", top("yt").first())
        assertNull(Fuzzy.match("pmg", "Google Maps"))
        assertNull(Fuzzy.match("xyz", "Gmail"))
    }

    @Test fun whatStartsWithTheTextComesFirst() {
        assertEquals(setOf("Calculator", "Calendar"), top("cal").take(2).toSet())
        assertEquals("Google", top("goo").first())
        assertEquals("Contacts", top("con").first())
    }

    @Test fun caseAndSpacesDontMatter() {
        assertEquals("Google Maps", top("GOOGLE MA").first())
        assertNotNull(Fuzzy.match("googlemaps", "Google Maps"))
    }

    @Test fun positionsPreferWordStartsAndNeighbours() {
        assertArrayEquals(intArrayOf(0, 7), Fuzzy.match("gm", "Google Maps")!!.positions)
        assertArrayEquals(intArrayOf(7, 8, 9), Fuzzy.match("map", "Google Maps")!!.positions)
    }

    @Test fun oddInput() {
        assertNull(Fuzzy.match("", "x"))
        assertNull(Fuzzy.match("  ", "x"))
        assertNull(Fuzzy.match("a", ""))
        assertEquals(emptyList<String>(), Fuzzy.top("c", apps, 0) { it }.map { it.item })
    }
}
