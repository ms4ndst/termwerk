package ohi.andre.consolelauncher.theming

import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave

/**
 * The colours that end up inside printed text. Text keeps the colours it was printed with, so to show it in another
 * theme, the screen swaps each of the old theme's colours for the new one's: see [swapsTo].
 */
class LookColors(
    val options: Map<XMLPrefsSave, Int>,
    val background: Int,
    val foreground: Int,
    val error: Int,
    val ansi: List<Int>,
) {
    /**
     * The same colours, but no two exactly equal: where a theme uses one colour for two things, the second is off by
     * a step nobody can see. That way a swap knows which of the two it was.
     */
    fun distinct(): LookColors {
        val used = HashSet<Int>()
        fun own(color: Int): Int = (0 until VARIANTS).asSequence()
            .map { color xor ((it and 1) shl 16) xor ((it shr 1 and 1) shl 8) xor (it shr 2) }
            .firstOrNull(used::add) ?: color
        val background = own(background)
        val foreground = own(foreground)
        return LookColors(options.mapValues { own(it.value) }, background, foreground, own(error), ansi.map(::own))
    }

    /** From each of these colours to the same one in [other]. */
    fun swapsTo(other: LookColors): Map<Int, Int> {
        val swaps = HashMap<Int, Int>()
        fun swap(from: Int, to: Int) { swaps.putIfAbsent(from, to) }
        swap(foreground, other.foreground)
        swap(background, other.background)
        options.forEach { (option, color) -> other.options[option]?.let { swap(color, it) } }
        swap(error, other.error)
        ansi.zip(other.ansi).forEach { (from, to) -> swap(from, to) }
        // Dim text is mixed from these when it's printed.
        (ansi + foreground).zip(other.ansi + other.foreground).forEach { (from, to) -> swap(dim(from, background), dim(to, other.background)) }
        return swaps
    }

    companion object {
        private const val VARIANTS = 32

        fun dim(color: Int, background: Int): Int = Argb.mix(color, background, 0.4f)
    }
}
