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
            if (editing) mock.draw(canvas, h)
        }

        val day = Updater.today(settings)
        DateLabel.drawOnHome(canvas, w, h, day, style)
        if (!editing) return

        val pad = w * 0.015f
        val box = DateLabel.bounds(w, h, day, style).apply { inset(-pad, -pad / 2) }
        linePaint.pathEffect = dashes
        canvas.drawRoundRect(box, pad, pad, linePaint)
        linePaint.pathEffect = null
        if (snappedY) canvas.drawLine(0f, style.y * h + pad / 2, w, style.y * h + pad / 2, linePaint)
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
        val middle = (1 - box(style).width() / width) / 2
        val dateLine = HomeMock.DATE_BASELINE * resources.displayMetrics.density / height
        val nearX = abs(rawX - middle) < 0.015f
        val nearY = screenshot == null && abs(rawY - dateLine) < 0.008f
        if ((nearX && !snappedX) || (nearY && !snappedY)) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        snappedX = nearX
        snappedY = nearY
        style = style.copy(x = if (nearX) middle else rawX, y = if (nearY) dateLine else rawY)
    }

    private fun keepOnScreen(style: DateStyle): DateStyle {
        if (width == 0) return style
        val box = box(style.copy(x = 0f, y = 0f))
        val right = (1 - box.width() / width - 0.01f).coerceAtLeast(0.01f)
        val top = 0.03f - box.top / height
        val bottom = (0.98f - box.bottom / height).coerceAtLeast(top)
        return style.copy(x = style.x.coerceIn(0.01f, right), y = style.y.coerceIn(top, bottom))
    }

    private fun box(style: DateStyle) =
        DateLabel.bounds(width.toFloat(), height.toFloat(), Updater.today(settings), style)
}
