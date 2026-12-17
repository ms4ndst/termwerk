package ohi.andre.consolelauncher.theming

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

class KeyboardThemeTest {
    private val base = File("src/main/assets/keyboard/stylesheet.json").readText()

    private fun files(palette: NamedPalette, font: ByteArray?): Map<String, String> {
        val out = ByteArrayOutputStream()
        KeyboardTheme.write(out, base, palette.name, palette.light, palette.dark, font)
        val zip = ZipInputStream(out.toByteArray().inputStream())
        return generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes().decodeToString() }
    }

    @Test fun coloursHaveTheAlphaLast() {
        assertEquals("#112233ff", KeyboardTheme.css(0xFF112233.toInt()))
        assertEquals("#00000a80", KeyboardTheme.css(0x8000000A.toInt()))
    }

    @Test fun everyThemeHasAllItsColoursAndFolders() {
        for (palette in BuiltInPalettes.all) {
            val files = files(palette, byteArrayOf(1))
            assertTrue("stylesheets/" in files && "fonts/" in files)
            val ids = Json.parseToJsonElement(files["extension.json"]!!).jsonObject["themes"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }
            assertEquals(listOf("termwerk_day", "termwerk_night"), ids)
            for ((id, colors) in ids.zip(listOf(palette.light, palette.dark))) {
                val text = files["stylesheets/$id.json"]!!
                val defined = Json.parseToJsonElement(text).jsonObject["@defines"]!!.jsonObject
                assertEquals(KeyboardTheme.css(colors.background), defined["--background"]!!.jsonPrimitive.content)
                val used = Regex("""var\((--[a-z-]+)\)""").findAll(text).map { it.groupValues[1] }.toSet()
                assertEquals(emptySet<String>(), used - defined.keys)
            }
        }
    }

    @Test fun withoutAFontThereIsNone() {
        val files = files(BuiltInPalettes.all.first(), null)
        assertFalse("fonts/" in files)
        assertFalse("`termwerk`" in files["stylesheets/termwerk_day.json"]!!)
    }
}
