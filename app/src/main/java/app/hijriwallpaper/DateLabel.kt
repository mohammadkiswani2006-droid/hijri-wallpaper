package app.hijriwallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/** The one line of date text, drawn the way a launcher draws its own date. */
object DateLabel {
    /** Text height as a share of the screen width, at 100% size. */
    private const val TEXT_SIZE = 0.046f

    /** [x] and [y] are shares of the screen: the left end of the text and its baseline. */
    fun drawOnHome(canvas: Canvas, w: Float, h: Float, text: String, x: Float, y: Float, percent: Int) {
        canvas.drawText(text, x * w, y * h, paint(w, percent))
    }

    /** Lock-screen clocks can reach past the middle of the screen, so the date goes well below them. */
    fun drawOnLock(canvas: Canvas, w: Float, h: Float, text: String, percent: Int) {
        val paint = paint(w, percent).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(text, w / 2, h * 0.74f, paint)
    }

    private fun paint(w: Float, percent: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        textSize = w * TEXT_SIZE * percent / 100
        // Keeps white text readable on a bright photo.
        setShadowLayer(w * 0.006f, 0f, w * 0.002f, Color.argb(150, 0, 0, 0))
    }
}
