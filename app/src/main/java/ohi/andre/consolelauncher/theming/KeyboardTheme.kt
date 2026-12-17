package ohi.andre.consolelauncher.theming

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import ohi.andre.consolelauncher.R
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave
import ohi.andre.consolelauncher.managers.xml.options.Theme
import ohi.andre.consolelauncher.utils.GenericFileProvider
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * The current theme as a theme for the keyboard FlorisBoard, which asks the user before it takes it. It always has the
 * same id, so a new one replaces the one before, and FlorisBoard keeps using it.
 *
 * assets/keyboard/stylesheet.json is FlorisBoard's "Floris Night" without its colours and shadows.
 */
object KeyboardTheme {
    private const val ID = "ohi.andre.consolelauncher.theme"
    private const val MIME = "application/vnd.florisboard.extension+zip"
    private const val FLORISBOARD = "dev.patrickgold.florisboard" // and .beta, .debug
    private const val FONT = "fonts/termwerk.ttf"

    /** Opens FlorisBoard with the theme. Returns what went wrong, or null. */
    fun send(context: Context): String? = try {
        val file = File(context.cacheDir, "keyboard/termwerk.flex").apply { parentFile?.mkdirs() }
        // With a fixed dark or light mode the keyboard shouldn't follow the phone's.
        val (day, night) = when (ThemeEngine.theme.mode) {
            LauncherConfig.Mode.System -> false to true
            LauncherConfig.Mode.Dark -> true to true
            LauncherConfig.Mode.Light -> false to false
        }
        val base = context.assets.open("keyboard/stylesheet.json").use { it.reader().readText() }
        file.outputStream().use { write(it, base, ThemeEngine.currentPalette, colors(context, day), colors(context, night), font(context)) }
        val uri = FileProvider.getUriForFile(context, GenericFileProvider.PROVIDER_NAME, file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, MIME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // Apps that take any file, like Termux, would make Android ask which one to use.
        val keyboard = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }.filter { it.startsWith(FLORISBOARD) }
        val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        val target = keyboard.firstOrNull { it == current } ?: keyboard.firstOrNull() ?: throw ActivityNotFoundException()
        context.startActivity(intent.setPackage(target))
        null
    } catch (e: ActivityNotFoundException) {
        context.getString(R.string.theme_no_keyboard)
    } catch (e: Exception) {
        e.toString()
    }

    /** As the terminal shows them, so with the colours changed on top of the theme. */
    private fun colors(context: Context, dark: Boolean): TerminalColors {
        fun now(option: XMLPrefsSave) = XMLPrefsManager.getCurrentColor(option) or OPAQUE
        val theme = ThemeEngine.colorsOf(context, ThemeEngine.currentPalette, dark) ?: run {
            val back = now(Theme.bg_color)
            val front = now(Theme.output_color)
            return TerminalColors.of(
                back, front, surface = Argb.mix(back, front, 0.12f), muted = now(Theme.session_info_color), outline = Argb.mix(back, front, 0.25f),
                primary = now(Theme.input_color), secondary = now(Theme.device_color), tertiary = now(Theme.toolbar_color), error = ThemeEngine.currentErrorColor() or OPAQUE,
            )
        }
        fun own(option: XMLPrefsSave) = ThemeEngine.theme.colors[option.label()]?.let(Argb::parse)?.or(OPAQUE)
        val back = own(Theme.bg_color)
        return theme.copy(
            background = back ?: theme.background,
            foreground = own(Theme.output_color) ?: theme.foreground,
            surface = back?.let { Argb.mix(it, theme.foreground, 0.12f) } ?: theme.surface,
            muted = own(Theme.session_info_color) ?: theme.muted,
            primary = own(Theme.input_color) ?: theme.primary,
        )
    }

    private fun font(context: Context): ByteArray? = runCatching {
        when (val font = ThemeEngine.fonts.firstOrNull { it.label == ThemeEngine.currentFont }) {
            is FontOption.Bundled -> context.resources.openRawResource(font.regular).use { it.readBytes() }
            is FontOption.FromFile -> font.file.readBytes()
            null -> null // the phone's own monospace
        }
    }.getOrNull()

    /** A .flex file: a zip with a list of themes and a stylesheet for each. */
    internal fun write(out: OutputStream, base: String, name: String, day: TerminalColors, night: TerminalColors, font: ByteArray?) {
        val rules = Json.parseToJsonElement(base).jsonObject
        ZipOutputStream(out).use { zip ->
            fun add(path: String, content: ByteArray) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content)
                zip.closeEntry()
            }
            // FlorisBoard only unpacks files in folders that have an entry themselves.
            fun folder(path: String) { zip.putNextEntry(ZipEntry(path)); zip.closeEntry() }
            add("extension.json", manifest(name).toString().toByteArray())
            folder("stylesheets/")
            add("stylesheets/termwerk_day.json", stylesheet(rules, day, font != null).toString().toByteArray())
            add("stylesheets/termwerk_night.json", stylesheet(rules, night, font != null).toString().toByteArray())
            if (font != null) {
                folder("fonts/")
                add(FONT, font)
            }
        }
    }

    private fun manifest(name: String) = buildJsonObject {
        put("$", "ime.extension.theme")
        putJsonObject("meta") {
            put("id", ID)
            put("version", "1.0.0")
            put("title", "termwerk")
            put("description", "termwerk's theme, now $name")
            putJsonArray("maintainers") { add(JsonPrimitive("termwerk")) }
            put("license", "apache-2.0")
        }
        putJsonArray("themes") {
            for ((id, label, isNight) in listOf(Triple("termwerk_day", "termwerk day", false), Triple("termwerk_night", "termwerk night", true))) {
                add(buildJsonObject {
                    put("id", id)
                    put("label", label)
                    putJsonArray("authors") { add(JsonPrimitive("termwerk")) }
                    put("isNight", isNight)
                })
            }
        }
    }

    private fun stylesheet(rules: JsonObject, c: TerminalColors, withFont: Boolean): JsonObject {
        val raised = Argb.mix(c.surface, c.foreground, 0.12f)
        val onPrimary = if (Argb.contrast(c.background, c.primary) >= Argb.contrast(c.foreground, c.primary)) c.background else c.foreground
        val variables = buildJsonObject {
            put("--primary", css(c.primary))
            put("--primary-variant", css(Argb.mix(c.primary, c.background, 0.25f)))
            put("--secondary", css(c.secondary))
            put("--secondary-variant", css(Argb.mix(c.secondary, c.background, 0.25f)))
            put("--background", css(c.background))
            put("--background-variant", css(c.surface))
            put("--surface", css(c.surface))
            put("--surface-variant", css(raised))
            put("--popup-surface", css(raised))
            put("--focused-popup-surface", css(Argb.mix(c.surface, c.primary, 0.45f)))
            put("--drag-marker", css(c.error))
            put("--spacer-color", css(c.outline))
            put("--one-hand-background", css(c.surface))
            put("--one-hand-foreground", css(c.foreground))
            put("--incognito-icon-color", css(Argb.withAlpha(c.foreground, 0.07f)))
            put("--on-primary", css(onPrimary))
            put("--on-background", css(c.foreground))
            put("--on-background-disabled", css(Argb.withAlpha(c.foreground, 0.3f)))
            put("--on-surface", css(c.foreground))
            put("--on-surface-variant", css(c.muted))
            put("--shape", "rounded-corner(4dp, 4dp, 4dp, 4dp)")
            put("--shape-variant", "rounded-corner(6dp, 6dp, 6dp, 6dp)")
            put("--shape-chip", "rounded-corner(50%, 50%, 50%, 50%)")
        }
        val all = LinkedHashMap(rules)
        all["@defines"] = variables
        if (withFont) {
            all["@font `termwerk`"] = JsonArray(listOf(buildJsonObject { put("src", "uri(`flex:/$FONT`)") }))
            for (element in listOf("window", "key", "key-hint", "key-popup-box", "smartbar-candidate-word", "smartbar-candidate-clip")) {
                all[element] = JsonObject(all[element]?.jsonObject.orEmpty() + ("font-family" to JsonPrimitive("`termwerk`")))
            }
        }
        return JsonObject(all)
    }

    /** #rrggbbaa; ours have the alpha first. */
    internal fun css(color: Int) = "#%06x%02x".format(color and 0xFFFFFF, Argb.alpha(color))

    private const val OPAQUE = 0xFF000000.toInt()
}
