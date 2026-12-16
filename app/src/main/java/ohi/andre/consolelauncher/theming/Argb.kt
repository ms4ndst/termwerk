package ohi.andre.consolelauncher.theming

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Colour maths on plain ARGB ints, with no Android classes so it runs in unit tests. */
object Argb {
    fun opaque(hex: String): Int = (0xFF000000 or hex.removePrefix("#").toLong(16)).toInt()

    /** "#RRGGBB", "RRGGBB" or "#AARRGGBB"; null if it's none of those. */
    fun parse(text: String): Int? {
        val h = text.trim().removePrefix("#")
        if (!h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
        return when (h.length) {
            6 -> opaque(h)
            8 -> h.toLong(16).toInt()
            else -> null
        }
    }

    /** "#AARRGGBB", which Android's Color.parseColor reads back. */
    fun hex(color: Int): String = "#%08X".format(color)

    fun alpha(c: Int) = c ushr 24
    fun red(c: Int) = c shr 16 and 0xFF
    fun green(c: Int) = c shr 8 and 0xFF
    fun blue(c: Int) = c and 0xFF

    fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    fun withAlpha(c: Int, alpha: Float): Int =
        ((alpha.coerceIn(0f, 1f) * 255).roundToInt() shl 24) or (c and 0xFFFFFF)

    /** [a] at 0, [b] at 1. */
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, y: Int) = (x + (y - x) * t).roundToInt().coerceIn(0, 255)
        return rgb(ch(red(a), red(b)), ch(green(a), green(b)), ch(blue(a), blue(b)))
    }

    /** WCAG relative luminance, 0 (black) to 1 (white). */
    fun luminance(c: Int): Double {
        fun lin(v: Int) = (v / 255.0).let { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * lin(red(c)) + 0.7152 * lin(green(c)) + 0.0722 * lin(blue(c))
    }

    /** WCAG contrast ratio, 1 (same) to 21 (black on white). */
    fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = luminance(a).let { x -> luminance(b).let { y -> max(x, y) to min(x, y) } }
        return (hi + 0.05) / (lo + 0.05)
    }

    /** [color], moved towards [towards] only as far as it takes to reach [ratio] against [background]. */
    fun readable(color: Int, background: Int, towards: Int, ratio: Double): Int {
        var t = 0f
        while (t < 1f) {
            val c = mix(color, towards, t)
            if (contrast(c, background) >= ratio) return c
            t += 0.1f
        }
        return towards
    }

    /** Hue 0–360, saturation and lightness 0–1. */
    fun hsl(c: Int): FloatArray {
        val r = red(c) / 255f; val g = green(c) / 255f; val b = blue(c) / 255f
        val hi = maxOf(r, g, b); val lo = minOf(r, g, b); val d = hi - lo
        val l = (hi + lo) / 2
        if (d == 0f) return floatArrayOf(0f, 0f, l)
        val h = when (hi) {
            r -> ((g - b) / d + 6) % 6
            g -> (b - r) / d + 2
            else -> (r - g) / d + 4
        } * 60
        return floatArrayOf(h, d / (1 - abs(2 * l - 1)), l)
    }

    fun fromHsl(h: Float, s: Float, l: Float): Int {
        val c = (1 - abs(2 * l - 1)) * s
        val x = c * (1 - abs((h / 60) % 2 - 1))
        val m = l - c / 2
        val (r, g, b) = when ((h / 60).toInt() % 6) {
            0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
        }
        fun ch(v: Float) = ((v + m) * 255).roundToInt().coerceIn(0, 255)
        return rgb(ch(r), ch(g), ch(b))
    }
}
