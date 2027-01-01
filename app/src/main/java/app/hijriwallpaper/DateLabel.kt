package app.hijriwallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

/**
 * Where the date goes on the home screen and how it looks. [x] and [y] are shares of the screen:
 * the left end of the text and its baseline. [size] is in percent.
 */
data class DateStyle(val x: Float, val y: Float, val size: Int, val bold: Boolean) {
    /** Identifies this style in [Settings.applied]. */
    val key: String get() = "$x,$y,$size,$bold"
}

/** Draws the one line of date text. */
object DateLabel {
    /** Text height as a share of the screen width, at 100% size. */
    private const val TEXT_SIZE = 0.046f

    fun drawOnHome(canvas: Canvas, w: Float, h: Float, text: String, style: DateStyle) =
        draw(canvas, text, style.x * w, style.y * h, paint(w, style))

    /** Lock-screen clocks can reach past the middle of the screen, so the date goes well below them. */
    fun drawOnLock(canvas: Canvas, w: Float, h: Float, text: String, style: DateStyle) {
        val paint = paint(w, style)
        draw(canvas, text, (w - paint.measureText(text)) / 2, h * 0.74f, paint)
    }

    /** The space the home-screen date takes up. */
    fun bounds(w: Float, h: Float, text: String, style: DateStyle): RectF {
        val paint = paint(w, style)
        val left = style.x * w
        val baseline = style.y * h
        return RectF(left, baseline + paint.ascent(), left + paint.measureText(text), baseline + paint.descent())
    }

    private fun draw(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        // Launchers often dim the wallpaper, and white cannot get any whiter. A second pass
        // deepens the shadow instead, which is what makes the text stand out.
        repeat(2) { canvas.drawText(text, x, y, paint) }
    }

    private fun paint(w: Float, look: DateStyle) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = if (look.bold) {
            Typeface.create("sans-serif", Typeface.BOLD)
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
        textSize = w * TEXT_SIZE * look.size / 100
        setShadowLayer(w * 0.009f, 0f, w * 0.002f, Color.argb(210, 0, 0, 0))
    }
}
