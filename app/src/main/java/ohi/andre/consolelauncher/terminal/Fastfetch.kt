package ohi.andre.consolelauncher.terminal

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.util.TypedValue
import ohi.andre.consolelauncher.BuildConfig
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager
import ohi.andre.consolelauncher.managers.xml.options.Ui
import ohi.andre.consolelauncher.theming.LauncherConfig
import ohi.andre.consolelauncher.theming.ThemeEngine
import ohi.andre.consolelauncher.tuils.Tuils
import java.util.Locale
import kotlin.math.roundToInt

/** What the phone is, next to a logo, like the program of the same name. Coloured with escape codes, so it follows the theme. */
object Fastfetch {
    private val LOGO = """
  \       /
   .-----.
 .'       '.
/   o   o   \
'-----------'
.-----------.
|           |
|           |
|           |
'--. .-. .--'
   |_| |_|""".removePrefix("\n").lines()

    private const val GAP = 2
    /** With less room than this beside it, the logo is left out. */
    private const val MIN_INFO = 22

    private const val RESET = "\u001B[0m"
    private const val LOGO_STYLE = "\u001B[32m"
    private const val TITLE_STYLE = "\u001B[1;32m"
    private const val KEY_STYLE = "\u001B[1;34m"

    @JvmStatic
    fun text(context: Context): String = layout(title(), facts(context), columns(context))

    /** The logo and the facts side by side, nothing wider than [columns]. */
    internal fun layout(title: String, facts: List<Pair<String, String>>, columns: Int): String {
        val logoWidth = LOGO.maxOf { it.length }
        val withLogo = columns - logoWidth - GAP >= MIN_INFO
        val room = if (withLogo) columns - logoWidth - GAP else columns
        val name = cut(title, room)
        val info = buildList {
            add(TITLE_STYLE + name + RESET)
            add("-".repeat(name.length))
            for ((key, value) in facts) add("$KEY_STYLE$key$RESET: ${cut(value, room - key.length - 2)}")
            add("")
            val swatch = if (room >= 24) 3 else 2
            for (first in listOf(40, 100)) add((0 until 8).joinToString("") { "\u001B[${first + it}m" + " ".repeat(swatch) } + RESET)
        }
        if (!withLogo) return info.joinToString("\n")
        return (0 until maxOf(LOGO.size, info.size)).joinToString("\n") { i ->
            val art = LOGO.getOrElse(i) { "" }.padEnd(logoWidth + GAP)
            LOGO_STYLE + art + RESET + info.getOrElse(i) { "" }
        }
    }

    private fun cut(text: String, room: Int) = if (text.length <= room) text else text.take((room - 1).coerceAtLeast(0)).trimEnd() + "…"

    private fun title(): String {
        val device = XMLPrefsManager.get(Ui.deviceName).orEmpty().ifBlank { Build.DEVICE }
        return listOf(XMLPrefsManager.get(Ui.username).orEmpty(), device).filter { it.isNotBlank() }.joinToString("@")
    }

    /** Few enough to fit above an open keyboard. Whatever the phone won't tell is left out. */
    private fun facts(context: Context): List<Pair<String, String>> = listOf<Pair<String, () -> String?>>(
        "OS" to { "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" },
        "Host" to { host(Build.MANUFACTURER, Build.MODEL) },
        "Kernel" to { System.getProperty("os.version")?.let { "Linux " + it.substringBefore('-') } },
        "Uptime" to { uptime(SystemClock.elapsedRealtime()) },
        "Apps" to { context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).size.toString() },
        "Shell" to { "T-UI ${BuildConfig.VERSION_NAME}" },
        "Theme" to {
            val palette = ThemeEngine.currentPalette
            if (palette.equals(LauncherConfig.CUSTOM, ignoreCase = true)) palette else "$palette (${if (ThemeEngine.isDark) "dark" else "light"})"
        },
        "Font" to { ThemeEngine.currentFont },
        "CPU" to { "${Build.SOC_MODEL.takeUnless { it == Build.UNKNOWN } ?: Build.HARDWARE} (${Runtime.getRuntime().availableProcessors()})" },
        "Memory" to {
            val m = ActivityManager.MemoryInfo().also(context.getSystemService(ActivityManager::class.java)::getMemoryInfo)
            usage(m.totalMem - m.availMem, m.totalMem)
        },
        "Disk" to { StatFs(Environment.getDataDirectory().path).let { usage(it.totalBytes - it.availableBytes, it.totalBytes) } },
    ).mapNotNull { (key, value) -> runCatching(value).getOrNull()?.takeIf { it.isNotBlank() }?.let { key to it } }

    /** "Fairphone FP5", but not "Google Google Pixel". */
    internal fun host(maker: String, model: String): String =
        if (model.startsWith(maker, ignoreCase = true)) model else maker.replaceFirstChar { it.titlecase(Locale.ROOT) } + " " + model

    internal fun uptime(ms: Long): String {
        val minutes = ms / 60_000
        val days = minutes / 1440
        val hours = minutes / 60 % 24
        return listOfNotNull(days.takeIf { it > 0 }?.let { "${it}d" }, hours.takeIf { days > 0 || it > 0 }?.let { "${it}h" }, "${minutes % 60}m").joinToString(" ")
    }

    internal fun usage(used: Long, total: Long): String {
        fun gib(bytes: Long) = (bytes / (1L shl 30).toDouble()).let { if (it < 100) String.format(Locale.ROOT, "%.1f", it) else it.roundToInt().toString() }
        return "${gib(used)} / ${gib(total)} GiB"
    }

    /** How many characters fit on a line of output. */
    private fun columns(context: Context): Int {
        val metrics = context.resources.displayMetrics
        val paint = Paint().apply {
            typeface = Tuils.getTypeface(context)
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, XMLPrefsManager.getInt(Ui.input_output_size).toFloat(), metrics)
        }
        return ((metrics.widthPixels - 3 * GUTTER.value * metrics.density) / paint.measureText("0")).toInt()
    }
}
