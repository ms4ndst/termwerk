package ohi.andre.consolelauncher.theming

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.WindowManager
import kotlin.math.max
import kotlin.random.Random

/** Wallpapers drawn in a palette's colours, as in scrollwerk: the same palette and size always give the same image. */
object Wallpapers {

    /** Draws and sets them. Slow: call it off the main thread. */
    fun apply(context: Context, name: String, colors: TerminalColors, home: Boolean, lock: Boolean): Result<Unit> = runCatching {
        val manager = WallpaperManager.getInstance(context)
        check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "this phone doesn't allow it" }
        val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        fun set(lockScreen: Boolean, which: Int) {
            val bitmap = render(colors, bounds.width(), bounds.height(), name.lowercase().hashCode(), lockScreen)
            try { manager.setBitmap(bitmap, null, true, which) } finally { bitmap.recycle() }
        }
        if (home) set(false, WallpaperManager.FLAG_SYSTEM)
        if (lock) set(true, WallpaperManager.FLAG_LOCK)
    }

    /** The lock screen's is darker and calmer, with its glows gathered low so the clock stays readable. */
    private fun render(c: TerminalColors, width: Int, height: Int, seed: Int, lock: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = width.toFloat()
        val h = height.toFloat()
        val m = max(w, h)
        val rnd = Random(if (lock) seed xor 0x10C4 else seed)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun r(from: Float, spread: Float) = from + rnd.nextFloat() * spread

        val (top, bottom) = if (lock) c.background to c.surface else c.surface to c.background
        paint.shader = LinearGradient(0f, 0f, 0f, h, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)

        if (lock) {
            glow(canvas, paint, c.primary, w * 0.5f, h * r(0.22f, 0.06f), m * 0.42f, 0.16f)
            glow(canvas, paint, c.secondary, w * r(0.02f, 0.15f), h * r(0.86f, 0.08f), m * 0.5f, 0.26f)
            glow(canvas, paint, c.tertiary, w * r(0.85f, 0.12f), h * r(0.66f, 0.08f), m * 0.36f, 0.20f)
            glow(canvas, paint, c.primary, w * r(0.4f, 0.2f), h * 1.02f, m * 0.4f, 0.18f)
        } else {
            glow(canvas, paint, c.secondary, w * r(0.7f, 0.25f), h * r(0.08f, 0.1f), m * 0.62f, 0.42f)
            glow(canvas, paint, c.tertiary, w * r(0.05f, 0.2f), h * r(0.42f, 0.1f), m * 0.45f, 0.30f)
            glow(canvas, paint, c.primary, w * r(0.25f, 0.5f), h * r(0.8f, 0.08f), m * 0.38f, 0.18f)
        }
        vignette(canvas, paint, c.background, w, h)
        return bitmap
    }

    private val STOPS = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
    private val FALLOFF = floatArrayOf(1f, 0.63f, 0.33f, 0.11f, 0f)

    private fun glow(canvas: Canvas, paint: Paint, color: Int, cx: Float, cy: Float, r: Float, alpha: Float) {
        paint.shader = RadialGradient(cx, cy, r, IntArray(STOPS.size) { Argb.withAlpha(color, alpha * FALLOFF[it]) }, STOPS, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, paint)
    }

    private fun vignette(canvas: Canvas, paint: Paint, color: Int, w: Float, h: Float) {
        val cx = w / 2
        val cy = h * 0.45f
        val clear = Argb.withAlpha(color, 0f)
        paint.shader = RadialGradient(cx, cy, h * 0.75f, intArrayOf(clear, clear, Argb.withAlpha(color, 0.4f)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.save()
        canvas.scale(w / h, 1f, cx, cy) // circle → ellipse with the screen's proportions
        canvas.drawRect(cx - h * 2, -h, cx + h * 2, h * 2, paint)
        canvas.restore()
    }
}
