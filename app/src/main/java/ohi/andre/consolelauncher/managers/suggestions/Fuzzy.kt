package ohi.andre.consolelauncher.managers.suggestions

/**
 * Finds what someone means from a few letters, like fzf: the letters have to appear in order, not next to each other.
 * "gmp" finds Google Maps.
 */
object Fuzzy {
    /** [positions]: where in the text the typed letters were found. Higher [score] is better. */
    class Match(@JvmField val score: Int, @JvmField val positions: IntArray, /** Starts with what was typed. */ @JvmField val prefix: Boolean)

    class Ranked<T>(@JvmField val item: T, @JvmField val match: Match)

    private const val LETTER = 16
    private const val WORD_START = 12
    private const val FIRST_LETTER = 8
    private const val CONSECUTIVE = 10
    private const val GAP = 2

    /** Null if [query]'s letters aren't all in [text]. Spaces in [query] don't count. */
    @JvmStatic
    fun match(query: String, text: String): Match? {
        val wanted = query.filterNot { it.isWhitespace() }
        if (wanted.isEmpty() || wanted.length > text.length) return null

        // best[j]: best score with the current letter at j; from[i][j]: where the letter before it was.
        var best = IntArray(text.length) { NONE }
        val from = Array(wanted.length) { IntArray(text.length) { -1 } }
        for (i in wanted.indices) {
            val next = IntArray(text.length) { NONE }
            var reach = NONE // best score of an earlier letter before j-1, less the gap since
            var reachAt = -1
            for (j in text.indices) {
                if (j >= 2 && i > 0) {
                    if (reach != NONE) reach -= GAP
                    if (best[j - 2] != NONE && best[j - 2] - GAP > reach) { reach = best[j - 2] - GAP; reachAt = j - 2 }
                }
                if (!text[j].equals(wanted[i], ignoreCase = true)) continue
                val value = LETTER + (if (startsWord(text, j)) WORD_START else 0) + (if (j == 0) FIRST_LETTER else 0)
                if (i == 0) {
                    next[j] = value - minOf(j, 5) * GAP
                } else {
                    val joined = if (j > 0 && best[j - 1] != NONE) best[j - 1] + CONSECUTIVE else NONE
                    if (joined == NONE && reach == NONE) continue
                    if (joined >= reach) { next[j] = joined + value; from[i][j] = j - 1 }
                    else { next[j] = reach + value; from[i][j] = reachAt }
                }
            }
            best = next
        }

        val last = best.indices.maxBy { best[it] }
        if (best[last] == NONE) return null
        val positions = IntArray(wanted.length)
        var at = last
        for (i in wanted.indices.reversed()) { positions[i] = at; at = from[i][at] }
        // Between equally good matches the shorter text is closer to what was typed.
        return Match(best[last] * 4 - text.length, positions, text.startsWith(query.trim(), ignoreCase = true))
    }

    /** The [max] best of [items], best first; those that start with [query] before the rest. */
    @JvmStatic
    fun <T> top(query: String, items: Collection<T>, max: Int, text: java.util.function.Function<T, String>): List<Ranked<T>> =
        items.mapNotNull { item -> match(query, text.apply(item))?.let { Ranked(item, it) } }
            .sortedWith(compareByDescending<Ranked<T>> { it.match.prefix }.thenByDescending { it.match.score })
            .take(max.coerceAtLeast(0))

    private fun startsWord(text: String, i: Int): Boolean =
        i == 0 || !text[i - 1].isLetterOrDigit() || (text[i].isUpperCase() && text[i - 1].isLowerCase())

    private const val NONE = Int.MIN_VALUE / 2
}
