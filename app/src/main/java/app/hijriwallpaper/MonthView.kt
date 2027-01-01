package app.hijriwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.time.LocalDate

/** A month grid that reads from right to left, with weeks starting on Saturday. */
class MonthView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val dp = resources.displayMetrics.density
    private val gold = context.getColor(R.color.gold)
    private val text = context.getColor(R.color.text)
    private val muted = context.getColor(R.color.muted)
    private val onGold = context.getColor(R.color.background)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
    private val large = label(20f, Typeface.BOLD)
    private val small = label(12f, Typeface.NORMAL)

    var days: List<Day> = emptyList()
        set(value) {
            field = value
            contentDescription = value.joinToString("، ") { "${it.hijri.day} ${it.weekday} ${it.gregorian}" }
            requestLayout()
            invalidate()
        }

    private val rows get() = if (days.isEmpty()) 0 else (column(days.first()) + days.size + 6) / 7

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = HEADER * dp + rows * ROW * dp
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val cell = width / 7f
        small.color = muted
        HEADINGS.forEachIndexed { i, name -> canvas.drawText(name, width - (i + 0.5f) * cell, 20 * dp, small) }

        val today = LocalDate.now()
        val offset = if (days.isEmpty()) 0 else column(days.first())
        days.forEachIndexed { i, day ->
            val slot = i + offset
            val x = width - (slot % 7 + 0.5f) * cell
            val top = (HEADER + slot / 7 * ROW) * dp
            val isToday = day.date == today
            val special = Occasions.nameOf(day.hijri) != null
            if (isToday) {
                val half = minOf(cell, ROW * dp) / 2 - 3 * dp
                canvas.drawRoundRect(x - half, top + 3 * dp, x + half, top + ROW * dp - 3 * dp, 12 * dp, 12 * dp, fill)
            }
            large.color = if (isToday) onGold else if (special) gold else text
            small.color = if (isToday) onGold else muted
            canvas.drawText("${day.hijri.day}", x, top + 27 * dp, large)
            canvas.drawText("${day.date.dayOfMonth}/${day.date.monthValue}", x, top + 44 * dp, small)
        }
    }

    /** 0 for Saturday, which sits at the right-hand edge. */
    private fun column(day: Day) = (day.date.dayOfWeek.value + 1) % 7

    private fun label(size: Float, style: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = size * resources.displayMetrics.scaledDensity
        typeface = Typeface.create("sans-serif", style)
    }

    private companion object {
        const val HEADER = 32
        const val ROW = 54
        val HEADINGS = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
    }
}
