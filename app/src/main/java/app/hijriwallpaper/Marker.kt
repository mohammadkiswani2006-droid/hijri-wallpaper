package app.hijriwallpaper

import android.graphics.Bitmap

/**
 * An invisible mark on every wallpaper this app sets. After a reinstall the app no longer knows
 * which wallpaper is its own; without the mark it would write a second date over the first.
 */
object Marker {
    private const val BITS = 0x35E3A19C4D72F068L

    fun stamp(bitmap: Bitmap) {
        for (i in 0 until 64) {
            val color = bitmap.getPixel(i, 0)
            bitmap.setPixel(i, 0, (color and 1.inv()) or (BITS shr i and 1).toInt())
        }
    }

    fun isOn(bitmap: Bitmap): Boolean =
        bitmap.width >= 64 && (0 until 64).all { (bitmap.getPixel(it, 0) and 1) == (BITS shr it and 1).toInt() }
}
