package app.hijriwallpaper

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Shows the wallpaper full screen. While [editing], it also shows where the clock and apps are,
 * and the date follows a finger dragged anywhere on the screen.
 */
class PreviewView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val settings = Settings(context)
    private val mock = HomeMock(context)
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(232, 199, 122)
        strokeWidth = resources.displayMetrics.density * 1.5f
    }
    private val dashes = DashPathEffect(FloatArray(2) { resources.displayMetrics.density * 6 }, 0f)

    /** The wallpaper without the date. */
    var picture: Bitmap? = null
        set(value) {
            field = value
            invalidate()
        }

    /** The user's own home-screen screenshot, shown instead of the stand-in when there is one. */
    var screenshot: Bitmap? = null
        set(value) {
            field = value
            invalidate()
        }

    var editing = false
        set(value) {
            field = value
            invalidate()
        }

    /** What is on screen now; only saved once the user confirms. */
    var style: DateStyle = settings.dateStyle
        set(value) {
            field = keepOnScreen(value)
            invalidate()
        }

    /** Told when a drag starts and ends, so controls can get out of the way. */
    var onDragging: (Boolean) -> Unit = {}

    // Where the finger has dragged the date to, before snapping.
    private var rawX = 0f
    private var rawY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var snappedX = false
    private var snappedY = false

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val screen = RectF(0f, 0f, w, h)
        val shot = screenshot
        if (editing && shot != null) {
            canvas.drawBitmap(shot, null, screen, bitmapPaint)
        } else {
            picture?.let { canvas.drawBitmap(it, null, screen, bitmapPaint) }
            if (editing) mock.draw(canvas, w, h)
        }

        val text = Updater.dateText(settings)
        DateLabel.drawOnHome(canvas, w, h, text, style)
        if (!editing) return

        val pad = w * 0.015f
        val box = DateLabel.bounds(w, h, text, style).apply { inset(-pad, -pad / 2) }
        linePaint.pathEffect = dashes
        canvas.drawRoundRect(box, pad, pad, linePaint)
        linePaint.pathEffect = null
        if (snappedY) canvas.drawLine(0f, box.bottom, w, box.bottom, linePaint)
        if (snappedX) canvas.drawLine(w / 2, 0f, w / 2, h, linePaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!editing) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                rawX = style.x
                rawY = style.y
                onDragging(true)
            }
            MotionEvent.ACTION_MOVE -> {
                rawX += (event.x - lastX) / width
                rawY += (event.y - lastY) / height
                snap()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                snappedX = false
                snappedY = false
                invalidate()
                onDragging(false)
            }
        }
        lastX = event.x
        lastY = event.y
        return true
    }

    /** Moves the date by exact screen pixels, without snapping. */
    fun nudge(dx: Int, dy: Int) {
        style = style.copy(x = style.x + dx / width.toFloat(), y = style.y + dy / height.toFloat())
    }

    /** Pulls the date onto the Gregorian date's line, or the middle of the screen, when close. */
    private fun snap() {
        val textWidth = DateLabel.bounds(width.toFloat(), height.toFloat(), Updater.dateText(settings), style).width()
        val middle = (1 - textWidth / width) / 2
        val nearX = abs(rawX - middle) < 0.015f
        val nearY = screenshot == null && abs(rawY - HomeMock.DATE_LINE) < 0.008f
        if ((nearX && !snappedX) || (nearY && !snappedY)) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        snappedX = nearX
        snappedY = nearY
        style = style.copy(x = if (nearX) middle else rawX, y = if (nearY) HomeMock.DATE_LINE else rawY)
    }

    private fun keepOnScreen(style: DateStyle): DateStyle {
        if (width == 0) return style
        val textWidth = DateLabel.bounds(width.toFloat(), height.toFloat(), Updater.dateText(settings), style).width()
        val right = (1 - textWidth / width - 0.01f).coerceAtLeast(0.01f)
        return style.copy(x = style.x.coerceIn(0.01f, right), y = style.y.coerceIn(0.04f, 0.97f))
    }
}
