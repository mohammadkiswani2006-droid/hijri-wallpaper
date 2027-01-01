package app.hijriwallpaper

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/** Puts today's date on the wallpaper and keeps the next update scheduled. */
object Updater {
    private const val TAG = "HijriWallpaper"
    private const val JOB_ID = 1

    fun dateText(settings: Settings): String = Hijri.of(LocalDate.now(), settings.adjustment).text

    /** The wallpaper without the date, or null if the user still has to pick a picture. Slow. */
    fun background(context: Context): Bitmap? {
        val settings = Settings(context)
        if (!settings.dailyDesign) return Photo.load(context)
        val size = screenSize(context)
        val design = Design.of(LocalDate.now().toEpochDay(), settings.skipped)
        return Artist(size.x.toFloat(), size.y.toFloat(), design).draw()
    }

    /** Sets today's wallpaper unless it is already set. Returns false only if it failed. Slow. */
    @Synchronized
    fun update(context: Context): Boolean {
        val settings = Settings(context)
        if (!settings.enabled) return true
        val picture = if (settings.dailyDesign) "design${settings.skipped}" else "photo${settings.photoVersion}"
        val wanted = with(settings) {
            listOf(LocalDate.now(), picture, adjustment, target, dateX, dateY, dateSize).joinToString("|")
        }
        if (settings.applied == wanted) return true

        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return false
        return try {
            val background = background(context) ?: return false
            val text = dateText(settings)
            val w = background.width.toFloat()
            val h = background.height.toFloat()
            var set = true
            if (settings.target and WallpaperManager.FLAG_SYSTEM != 0) {
                val home = background.copy(Bitmap.Config.ARGB_8888, true)
                DateLabel.drawOnHome(Canvas(home), w, h, text, settings.dateX, settings.dateY, settings.dateSize)
                set = manager.setBitmap(home, null, true, WallpaperManager.FLAG_SYSTEM) != 0
            }
            if (settings.target and WallpaperManager.FLAG_LOCK != 0) {
                val lock = background.copy(Bitmap.Config.ARGB_8888, true)
                DateLabel.drawOnLock(Canvas(lock), w, h, text, settings.dateSize)
                set = manager.setBitmap(lock, null, true, WallpaperManager.FLAG_LOCK) != 0 && set
            }
            if (set) settings.applied = wanted
            Log.i(TAG, "wallpaper $wanted set=$set")
            set
        } catch (e: Exception) {
            Log.e(TAG, "could not set wallpaper", e)
            false
        }
    }

    /** Starts or stops the daily update to match the settings. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val jobs = context.getSystemService(JobScheduler::class.java)
        val alarm = PendingIntent.getBroadcast(
            context, 0, Intent(context, DayChangeReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (!Settings(context).enabled) {
            alarms.cancel(alarm)
            jobs.cancel(JOB_ID)
            return
        }
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnight + 5_000, alarm)

        // Safety net for phones whose battery saver drops alarms.
        if (jobs.getPendingJob(JOB_ID) == null) {
            jobs.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, BackupJobService::class.java))
                    .setPeriodic(TimeUnit.HOURS.toMillis(3))
                    .setPersisted(true)
                    .build(),
            )
        }
    }

    fun screenSize(context: Context): Point {
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val size = Point()
        @Suppress("DEPRECATION")
        display.getRealSize(size)
        return Point(min(size.x, size.y), max(size.x, size.y))
    }
}
