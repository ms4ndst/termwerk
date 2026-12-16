package ohi.andre.consolelauncher.theming

import android.content.Context
import android.graphics.Typeface
import ohi.andre.consolelauncher.R
import java.io.File

/** A font people can pick. */
sealed interface FontOption {
    val label: String
    fun typeface(context: Context): Typeface?

    /** [bold] is for the Compose terminal; the current views let Android embolden the regular. */
    data class Bundled(override val label: String, val regular: Int, val bold: Int? = null) : FontOption {
        override fun typeface(context: Context): Typeface? = runCatching { context.resources.getFont(regular) }.getOrNull()
    }

    data class FromFile(override val label: String, val file: File) : FontOption {
        override fun typeface(context: Context): Typeface? = runCatching { Typeface.Builder(file).build() }.getOrNull()
    }
}

object TerminalFonts {
    /** From Google Fonts (SIL OFL 1.1; licenses in assets/licenses/fonts), built by tools/gen_fonts.py. */
    val bundled: List<FontOption> = listOf(
        FontOption.Bundled("Cascadia Code", R.font.cascadia_code_regular, R.font.cascadia_code_bold),
        FontOption.Bundled("DM Mono", R.font.dm_mono_regular, R.font.dm_mono_bold),
        FontOption.Bundled("Fira Code", R.font.fira_code_regular, R.font.fira_code_bold),
        FontOption.Bundled("Geist Mono", R.font.geist_mono_regular, R.font.geist_mono_bold),
        FontOption.Bundled("IBM Plex Mono", R.font.ibm_plex_mono_regular, R.font.ibm_plex_mono_bold),
        FontOption.Bundled("Inconsolata", R.font.inconsolata_regular, R.font.inconsolata_bold),
        FontOption.Bundled("JetBrains Mono", R.font.jetbrains_mono_regular, R.font.jetbrains_mono_bold),
        FontOption.Bundled("M PLUS 1 Code", R.font.mplus_1_code_regular, R.font.mplus_1_code_bold),
        FontOption.Bundled("Red Hat Mono", R.font.red_hat_mono_regular, R.font.red_hat_mono_bold),
        FontOption.Bundled("Share Tech Mono", R.font.share_tech_mono_regular),
        FontOption.Bundled("Source Code Pro", R.font.source_code_pro_regular, R.font.source_code_pro_bold),
        FontOption.Bundled("Space Mono", R.font.space_mono_regular, R.font.space_mono_bold),
        FontOption.Bundled("Victor Mono", R.font.victor_mono_regular, R.font.victor_mono_bold),
        FontOption.Bundled("VT323", R.font.vt323_regular),
    )

    const val DEFAULT = "JetBrains Mono"

    private val EXTENSIONS = setOf("ttf", "otf")
    private val REGULAR = setOf("regular", "normal", "book")
    private val WEIGHTS = REGULAR + setOf("thin", "extralight", "light", "medium", "semibold", "demibold", "bold", "extrabold", "black", "heavy")

    fun accepts(fileName: String) = fileName.substringAfterLast('.', "").lowercase() in EXTENSIONS

    /**
     * Groups font files into families: "Iosevka-Regular.ttf" and "Iosevka-Bold.ttf" are one font, "Iosevka", shown in
     * its regular. A file with no weight in its name is the regular. Italics are skipped.
     */
    fun families(fileNames: List<String>): Map<String, String> {
        val families = sortedMapOf<String, MutableMap<String, String>>(String.CASE_INSENSITIVE_ORDER)
        fileNames.filter(::accepts).sorted().forEach { file ->
            val stem = file.substringBeforeLast('.')
            if (Regex("italic|oblique", RegexOption.IGNORE_CASE).containsMatchIn(stem)) return@forEach
            val parts = stem.split('-', '_', ' ').filter { it.isNotEmpty() }
            val weight = parts.lastOrNull()?.lowercase()?.takeIf { it in WEIGHTS && parts.size > 1 }
            val name = (if (weight != null) parts.dropLast(1) else parts).joinToString(" ").ifEmpty { stem }
            families.getOrPut(name) { mutableMapOf() }.putIfAbsent(if (weight == null || weight in REGULAR) "regular" else weight, file)
        }
        return families.mapValues { (_, w) -> w["regular"] ?: w["medium"] ?: w.values.first() }
    }

    fun loadFolder(dir: File): List<FontOption> =
        families(dir.listFiles { f -> f.isFile }.orEmpty().map { it.name }).map { (label, file) -> FontOption.FromFile(label, File(dir, file)) }
}
