package app.hijriwallpaper

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Environment
import android.util.Log

/** Keeps a clean copy of the wallpaper that another app, such as Olauncher, has set. */
object Follow {
    /** From Android 13 on, only "all files access" lets an app read the wallpaper. */
    fun canRead(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

    /** Copies the home-screen wallpaper if another app has changed it. Returns null when all is well. */
    fun capture(context: Context, settings: Settings): Status? {
        val manager = WallpaperManager.getInstance(context)
        val id = manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        val known = id == settings.homeId || id == settings.capturedId
        if (known && Photo.exists(context, Photo.FOLLOWED)) return null
        if (!canRead(context)) return Status.NEEDS_ACCESS
        if (manager.wallpaperInfo != null) return Status.LIVE_WALLPAPER

        val bitmap = read(manager) ?: return Status.WAITING
        if (Marker.isOn(bitmap)) return Status.WAITING
        Photo.store(context, bitmap, Updater.screenSize(context), Photo.FOLLOWED)
        settings.capturedId = id
        settings.photoVersion += 1
        Log.i(Updater.TAG, "followed wallpaper $id")
        return null
    }

    @SuppressLint("MissingPermission") // canRead has checked.
    private fun read(manager: WallpaperManager): Bitmap? = try {
        manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
            ?.use { BitmapFactory.decodeFileDescriptor(it.fileDescriptor) }
            // No file means the phone still has its factory wallpaper.
            ?: (manager.drawable as? BitmapDrawable)?.bitmap
    } catch (e: SecurityException) {
        Log.e(Updater.TAG, "not allowed to read the wallpaper", e)
        null
    }
}
