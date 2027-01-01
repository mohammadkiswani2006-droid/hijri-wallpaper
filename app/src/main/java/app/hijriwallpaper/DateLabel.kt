package app.hijriwallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min

/** The ways the date can be written. */
enum class DateLayout { STACKED, ONE_LINE, WEEKDAY, BIG_DAY, WORDS, NUMBERS }

/**
 * Where the date goes on the home screen and how it looks. [x] and [y] are shares of the screen:
 * the left end of the text and the baseline of its first line. [size] is in percent.
 */
data class DateStyle(val x: Float, val y: Float, val size: Int, val bold: Boolean, val layout: DateLayout) {
    /** Identifies this style in [Settings.applied]. */
    val key: String get() = "$x,$y,$size,$bold,$layout"
}

object DateLabel {
    /** Main text height as a share of the screen width, at 100% size. */
    private const val TEXT_SIZE = 0.046f

    /** A piece of text at an offset from the left end and first baseline of its block. */
    private class Piece(val text: String, val paint: Paint, val x: Float, val y: Float)

    private class Block(val pieces: List<Piece>) {
        val right = pieces.maxOf { it.x + it.paint.measureText(it.text) }
        val top = pieces.minOf { it.y + it.paint.ascent() }
        val bottom = pieces.maxOf { it.y + it.paint.descent() }

        fun draw(canvas: Canvas, x: Float, y: Float) {
            // White cannot get any whiter; a second pass deepens the shadow so the text stands out.
            repeat(2) { pieces.forEach { canvas.drawText(it.text, x + it.x, y + it.y, it.paint) } }
        }
    }

    fun drawOnHome(canvas: Canvas, w: Float, h: Float, day: Day, style: DateStyle) =
        block(day, style.layout, textSize(w, style), style.bold).draw(canvas, style.x * w, style.y * h)

    /** Lock-screen clocks can reach past the middle of the screen, so the date goes well below them. */
    fun drawOnLock(canvas: Canvas, w: Float, h: Float, day: Day, style: DateStyle) {
        val block = block(day, style.layout, textSize(w, style), style.bold)
        block.draw(canvas, (w - block.right) / 2, h * 0.74f)
    }

    /** The space the home-screen date takes up. */
    fun bounds(w: Float, h: Float, day: Day, style: DateStyle): RectF {
        val block = block(day, style.layout, textSize(w, style), style.bold)
        val left = style.x * w
        val baseline = style.y * h
        return RectF(left, baseline + block.top, left + block.right, baseline + block.bottom)
    }

    /** Draws a sample of [layout] as large as fits in the middle of [area]. */
    fun drawSample(canvas: Canvas, area: RectF, day: Day, layout: DateLayout) {
        val trial = block(day, layout, 100f, bold = true)
        val size = 100f * min(area.width() / trial.right, area.height() / (trial.bottom - trial.top))
        val block = block(day, layout, min(size, area.height() * 0.42f), bold = true)
        block.draw(canvas, area.centerX() - block.right / 2, area.centerY() - (block.top + block.bottom) / 2)
    }

    private fun textSize(w: Float, style: DateStyle) = w * TEXT_SIZE * style.size / 100

    private fun block(day: Day, layout: DateLayout, size: Float, bold: Boolean): Block {
        val hijri = day.hijri
        val main = paint(size, bold)
        val small = paint(size * 0.8f, bold = false)
        return when (layout) {
            DateLayout.STACKED -> rows("${hijri.day} ${hijri.monthName}" to main, "${hijri.year} هـ" to small)
            DateLayout.ONE_LINE -> rows(hijri.text to main)
            DateLayout.WEEKDAY -> rows(day.weekday to paint(size * 1.2f, bold, serif = true), hijri.text to small)
            DateLayout.WORDS -> rows(
                hijri.dayInWords to paint(size * 1.05f, bold, serif = true),
                "من ${hijri.monthName} ${hijri.year}" to paint(size * 0.85f, bold = false, serif = true),
            )
            DateLayout.NUMBERS -> rows("${hijri.day} / ${hijri.month} / ${hijri.year}" to main)
            DateLayout.BIG_DAY -> bigDay(hijri, size, bold)
        }
    }

    /** Lines of text, one under the other and centred. */
    private fun rows(vararg rows: Pair<String, Paint>): Block {
        val width = rows.maxOf { (text, paint) -> paint.measureText(text) }
        var y = 0f
        return Block(
            rows.mapIndexed { i, (text, paint) ->
                if (i > 0) y += paint.textSize * 1.4f
                Piece(text, paint, (width - paint.measureText(text)) / 2, y)
            },
        )
    }

    /** A large day number on the right, with the month over the year beside it. */
    private fun bigDay(hijri: Hijri, size: Float, bold: Boolean): Block {
        val month = paint(size, bold)
        val year = paint(size * 0.8f, bold = false)
        val day = paint(size * 2.5f, bold)
        val column = max(month.measureText(hijri.monthName), year.measureText("${hijri.year}"))
        val second = size * 1.25f
        return Block(
            listOf(
                Piece(hijri.monthName, month, column - month.measureText(hijri.monthName), 0f),
                Piece("${hijri.year}", year, column - year.measureText("${hijri.year}"), second),
                Piece("${hijri.day}", day, column + size * 0.4f, second),
            ),
        )
    }

    private fun paint(size: Float, bold: Boolean, serif: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(if (serif) "serif" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        textSize = size
        setShadowLayer(size * 0.2f, 0f, size * 0.04f, Color.argb(210, 0, 0, 0))
    }
}
