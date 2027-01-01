package app.hijriwallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Point
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import java.io.File
import kotlin.math.max

/** Pictures kept as clean copies cropped to the screen; each day's date goes on a fresh copy. */
object Photo {
    /** Picked by the user from the gallery. */
    const val PICKED = "photo.png"

    /** Copied from a wallpaper set by another app. */
    const val FOLLOWED = "followed.png"

    /** A screenshot of the user's home screen, only used to help place the date. */
    const val SCREENSHOT = "screenshot.png"

    fun load(context: Context, name: String): Bitmap? = BitmapFactory.decodeFile(File(context.filesDir, name).path)

    fun exists(context: Context, name: String) = File(context.filesDir, name).exists()

    fun delete(context: Context, name: String) {
        File(context.filesDir, name).delete()
    }

    /** Copies the picture at [uri], cropped to fill a screen of [size]. Throws if it is unreadable. */
    fun save(context: Context, uri: Uri, size: Point, name: String) =
        store(context, decode(context, uri, size), size, name)

    fun store(context: Context, source: Bitmap, size: Point, name: String) {
        val scale = max(size.x / source.width.toFloat(), size.y / source.height.toFloat())
        val w = source.width * scale
        val h = source.height * scale
        val left = (size.x - w) / 2
        val top = (size.y - h) / 2
        val cropped = Bitmap.createBitmap(size.x, size.y, Bitmap.Config.ARGB_8888)
        Canvas(cropped).drawBitmap(source, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))

        val partial = File(context.filesDir, "$name.tmp")
        partial.outputStream().use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(partial.renameTo(File(context.filesDir, name)))
    }

    private fun decode(context: Context, uri: Uri, size: Point): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, size))
            }
        }
        fun read(options: BitmapFactory.Options) =
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read(bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, size) }
        return checkNotNull(read(options)) { "not a picture" }
    }

    /** The largest power of two that still leaves enough pixels to fill the screen. */
    private fun sampleSize(width: Int, height: Int, size: Point): Int {
        var sample = 1
        while (width / (sample * 2) >= size.x && height / (sample * 2) >= size.y) sample *= 2
        return sample
    }
}
