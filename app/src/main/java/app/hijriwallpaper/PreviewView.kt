package app.hijriwallpaper

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** Shows the wallpaper full screen and lets the date be dragged to where it should go. */
class PreviewView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val settings = Settings(context)
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var lastX = 0f
    private var lastY = 0f

    var picture: Bitmap? = null
        set(value) {
            field = value
            invalidate()
        }
    var onMoved: () -> Unit = {}

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        picture?.let { canvas.drawBitmap(it, null, RectF(0f, 0f, w, h), bitmapPaint) }
        DateLabel.drawOnHome(canvas, w, h, Updater.dateText(settings), settings.dateX, settings.dateY, settings.dateSize)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                settings.dateX += (event.x - lastX) / width
                settings.dateY += (event.y - lastY) / height
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onMoved()
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}
