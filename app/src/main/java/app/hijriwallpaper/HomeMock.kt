package app.hijriwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.BatteryManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A stand-in for a text-style home screen: clock, date line and app names. */
class HomeMock(context: Context) {
    private val battery = context.getSystemService(BatteryManager::class.java)
        .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }

    fun draw(canvas: Canvas, w: Float, h: Float) {
        val now = LocalDateTime.now()
        line(canvas, now.format(DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH)), w, h * 0.157f, 0.165f)
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
        line(canvas, "$date, $battery%", w, h * DATE_LINE, 0.041f)
        APPS.forEachIndexed { i, name -> line(canvas, name, w, h * (0.2925f + 0.075f * i), 0.072f) }
    }

    private fun line(canvas: Canvas, text: String, w: Float, baseline: Float, size: Float) {
        paint.textSize = w * size
        canvas.drawText(text, w * 0.072f, baseline, paint)
    }

    companion object {
        /** Baseline of the Gregorian date, as a share of the height. */
        const val DATE_LINE = 0.2035f
        private val APPS = listOf("Phone", "Messages", "Camera", "Photos", "Maps", "Music", "Calendar", "Settings")
    }
}
