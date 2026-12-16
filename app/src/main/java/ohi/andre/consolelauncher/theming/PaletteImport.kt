package ohi.andre.consolelauncher.theming

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.io.File

/**
 * Colour schemes from files in the `palettes/` folder, in the formats scrollwerk reads plus a terminal one:
 * - Noctalia colour schemes: JSON with `dark` / `light` objects of `mPrimary`, `mSurface`, … (plain `primary`,
 *   `surface`, … work too; a file without `dark` / `light` is used for both);
 * - base16 / base24 schemes (tinted-theming YAML or JSON with `base00`…`base0F`);
 * - Windows Terminal schemes: JSON with `background`, `foreground`, `black`, `red`, … `brightWhite`.
 */
object PaletteImport {
    private val EXTENSIONS = setOf("json", "yaml", "yml")
    private const val MAX_BYTES = 256 * 1024

    sealed interface Result {
        data class Ok(val palette: NamedPalette) : Result
        data class Error(val message: String) : Result
    }

    fun accepts(fileName: String) = fileName.substringAfterLast('.', "").lowercase() in EXTENSIONS

    /** Every palette file in [dir], A–Z by file name, and one message per file that didn't load. */
    fun loadFolder(dir: File): Pair<List<NamedPalette>, List<String>> {
        val palettes = mutableListOf<NamedPalette>()
        val errors = mutableListOf<String>()
        dir.listFiles { f -> f.isFile && accepts(f.name) }.orEmpty().sortedBy { it.name.lowercase() }.forEach { f ->
            val result = if (f.length() > MAX_BYTES) Result.Error("larger than 256 KB")
            else runCatching { parse(f.name, f.readText()) }.getOrElse { Result.Error(it.message ?: "can't read it") }
            when (result) {
                is Result.Ok -> palettes += result.palette
                is Result.Error -> errors += "${dir.name}/${f.name}: ${result.message}"
            }
        }
        return palettes to errors
    }

    /** [fileName] names the palette when the file doesn't. */
    fun parse(fileName: String, text: String): Result {
        val fallbackName = fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
        return runCatching {
            if (BASE16.containsMatchIn(text)) return@runCatching base16(fallbackName, text)
            val root = json.parseToJsonElement(text).jsonObject
            if ("brightBlack" in root && "background" in root) windowsTerminal(fallbackName, root) else noctalia(fallbackName, root)
        }.getOrElse { Result.Error(it.message?.lineSequence()?.firstOrNull() ?: "can't read it") }
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; allowComments = true; allowTrailingComma = true }

    private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    private fun JsonObject.color(key: String) = text(key)?.let(Argb::parse)

    // ------------------------------------------------------------ Windows Terminal

    private val TERMINAL_KEYS = listOf("black", "red", "green", "yellow", "blue", "purple", "cyan", "white")
        .let { names -> names + names.map { "bright" + it.replaceFirstChar(Char::uppercase) } }

    private fun windowsTerminal(fallbackName: String, root: JsonObject): Result {
        val missing = (listOf("background", "foreground") + TERMINAL_KEYS).filter { root.color(it) == null }
        if (missing.isNotEmpty()) return Result.Error("scheme is missing ${missing.joinToString()}")
        val foreground = root.color("foreground")!!
        val colors = TerminalColors.fromAnsi(
            root.color("background")!!, foreground, TERMINAL_KEYS.map { root.color(it)!! },
            cursor = root.color("cursorColor") ?: foreground, selection = root.color("selectionBackground"),
        )
        return Result.Ok(NamedPalette(root.text("name") ?: fallbackName, colors, null, root.text("font")))
    }

    // ------------------------------------------------------------ Noctalia JSON

    private fun noctalia(fallbackName: String, root: JsonObject): Result {
        val darkRoles = root.objectAt("dark")?.let(::roles)
        val lightRoles = root.objectAt("light")?.let(::roles)
        val dark = (darkRoles ?: lightRoles ?: roles(root))?.let(::fill)
            ?: return Result.Error("no colours found (expected mPrimary, mSurface, …, base00…base0F, or a terminal scheme)")
        return Result.Ok(NamedPalette(root.text("name") ?: fallbackName, dark, lightRoles?.let(::fill), root.text("font")))
    }

    private fun JsonObject.objectAt(key: String) = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value as? JsonObject

    /** Role → colour, with keys normalised: "mOnSurface", "on_surface" and "onSurface" are all "onsurface". */
    private fun roles(obj: JsonObject): Map<String, Int>? {
        val out = HashMap<String, Int>()
        obj.keys.forEach { k ->
            // Noctalia's "m" prefix only when it's followed by a capital: "mPrimary", not "magenta".
            val bare = if (k.length > 1 && k[0] == 'm' && k[1].isUpperCase()) k.drop(1) else k
            val key = bare.lowercase().replace("_", "").replace("-", "")
            obj.color(k)?.let { out[ALIASES[key] ?: key] = it }
        }
        return out.takeIf { "primary" in it && "surface" in it }
    }

    private val ALIASES = mapOf("surfacevariant" to "surfacecontainer", "outline" to "outlinevariant")

    /** Fills in any role the file left out, the way Noctalia derives them. */
    private fun fill(r: Map<String, Int>): TerminalColors {
        val background = r.getValue("surface")
        val foreground = r["onsurface"] ?: if (Argb.luminance(background) > 0.5) Argb.opaque("1B1B1F") else Argb.opaque("E6E1E5")
        val primary = r.getValue("primary")
        val secondary = r["secondary"] ?: primary
        return TerminalColors.of(
            background = background, foreground = foreground,
            surface = r["surfacecontainer"] ?: Argb.mix(background, foreground, 0.08f),
            muted = r["onsurfacevariant"] ?: Argb.mix(foreground, background, 0.35f),
            outline = r["outlinevariant"] ?: Argb.mix(background, foreground, 0.2f),
            primary = primary, secondary = secondary, tertiary = r["tertiary"] ?: secondary,
            error = r["error"] ?: Argb.opaque("E5534B"),
        )
    }

    // ------------------------------------------------------------ base16 / base24

    private val BASE16 = Regex("""\bbase0[0-9A-Fa-f]\b\s*"?\s*:""")
    private val BASE_ENTRY = Regex("""\b(base[0-9A-Fa-f]{2})\b"?\s*:\s*["']?#?([0-9A-Fa-f]{6})\b""")
    // Quoted names may hold commas ("Gruvbox dark, medium"); bare ones end at a comma or comment.
    private val NAME = Regex("""^\s*"?(?:name|scheme)"?\s*:\s*(?:"([^"\n]+)"|'([^'\n]+)'|([^"'\s][^\n,#]*))""", RegexOption.MULTILINE)
    private val VARIANT = Regex("""^\s*"?variant"?\s*:\s*["']?(light|dark)""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))

    private fun base16(fallbackName: String, text: String): Result {
        val b = BASE_ENTRY.findAll(text).associate { it.groupValues[1].lowercase() to Argb.opaque(it.groupValues[2]) }
        val missing = (0..15).map { "base0%x".format(it) }.filter { it !in b }
        if (missing.isNotEmpty()) return Result.Error("base16 scheme is missing ${missing.joinToString()}")
        fun c(i: Int) = b.getValue("base0%x".format(i))
        val name = NAME.find(text)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }?.trim() ?: fallbackName
        val isLight = VARIANT.find(text)?.groupValues?.get(1)?.equals("light", true) ?: (Argb.luminance(c(0)) > 0.5)

        // base00…07 runs background → foreground; flip it for the opposite mode.
        fun variant(flip: Boolean): TerminalColors {
            fun shade(i: Int) = c(if (flip) 7 - i else i)
            // base16-shell's order; base24 has its own bright colours in base12…17.
            val normal = listOf(shade(0), c(0x8), c(0xB), c(0xA), c(0xD), c(0xE), c(0xC), shade(5))
            fun bright(key: String, i: Int) = b[key] ?: c(i)
            val brights = listOf(
                shade(3), bright("base12", 0x8), bright("base14", 0xB), bright("base13", 0xA),
                bright("base16", 0xD), bright("base17", 0xE), bright("base15", 0xC), shade(7),
            )
            return TerminalColors.of(
                background = shade(0), foreground = shade(5), surface = shade(1), muted = shade(4), outline = shade(2),
                primary = c(0xD), secondary = c(0xE), tertiary = c(0xC), error = c(0x8),
                cursor = shade(5), selection = shade(2), ansi = normal + brights,
            )
        }
        val own = variant(flip = false)
        val other = variant(flip = true)
        return Result.Ok(if (isLight) NamedPalette(name, dark = other, light = own) else NamedPalette(name, dark = own, light = other))
    }
}
