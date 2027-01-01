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

/** A stand-in for Olauncher's home screen, with its clock, date and app names where it puts them. */
class HomeMock(context: Context) {
    private val dp = context.resources.displayMetrics.density
    private val battery = context.getSystemService(BatteryManager::class.java)
        .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }

    fun draw(canvas: Canvas, h: Float) {
        val now = LocalDateTime.now()
        line(canvas, now.format(DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH)), 24f, 126 * dp, 60f)
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
        line(canvas, "$date, $battery%", 27f, DATE_BASELINE * dp, 18f)
        // Olauncher centres its apps between 112dp from the top and 48dp from the bottom.
        val middle = (112 * dp + h - 48 * dp) / 2 + 10 * dp
        APPS.forEachIndexed { i, name ->
            line(canvas, name, 24f, middle + (i - (APPS.size - 1) / 2f) * 60 * dp, 28f)
        }
    }

    private fun line(canvas: Canvas, text: String, left: Float, baseline: Float, size: Float) {
        paint.textSize = size * dp
        canvas.drawText(text, left * dp, baseline, paint)
    }

    companion object {
        /** Baseline of Olauncher's Gregorian date, in dp from the top of the screen. */
        const val DATE_BASELINE = 163

        /** Just past the end of that date, in dp from the left. */
        const val DATE_END = 142
        private val APPS = listOf("Phone", "Messages", "Camera", "Photos", "Maps", "Music", "Calendar", "Settings")
    }
}
