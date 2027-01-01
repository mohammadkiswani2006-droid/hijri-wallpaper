package app.hijriwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.Button

/** A button that shows one way of writing the date. */
class LayoutChip(context: Context, val layout: DateLayout, private val day: Day) : View(context) {
    private val dp = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.card) }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * dp
        color = context.getColor(R.color.gold)
    }

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(
            when (layout) {
                DateLayout.STACKED -> R.string.layout_stacked
                DateLayout.ONE_LINE -> R.string.layout_one_line
                DateLayout.WEEKDAY -> R.string.layout_weekday
                DateLayout.BIG_DAY -> R.string.layout_big_day
                DateLayout.WORDS -> R.string.layout_words
                DateLayout.NUMBERS -> R.string.layout_numbers
            },
        )
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onDraw(canvas: Canvas) {
        val area = RectF(dp, dp, width - dp, height - dp)
        canvas.drawRoundRect(area, 12 * dp, 12 * dp, fill)
        if (isSelected) canvas.drawRoundRect(area, 12 * dp, 12 * dp, border)
        area.inset(10 * dp, 7 * dp)
        DateLabel.drawSample(canvas, area, day, layout)
    }
}
