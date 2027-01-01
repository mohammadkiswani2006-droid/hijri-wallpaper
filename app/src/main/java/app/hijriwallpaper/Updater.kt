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
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/** Renders today's wallpaper, sets it, and keeps the next change scheduled. */
object Updater {
    private const val TAG = "HijriWallpaper"
    private const val JOB_ID = 1

    fun render(context: Context): Bitmap {
        val settings = Settings(context)
        val today = LocalDate.now()
        val size = screenSize(context)
        return Artist(size.x.toFloat(), size.y.toFloat(), Design.of(today.toEpochDay(), settings.skipped))
            .draw(Hijri.of(today, settings.adjustment))
    }

    /** Sets today's wallpaper unless it is already set. Returns false only if it failed. Slow. */
    @Synchronized
    fun update(context: Context): Boolean {
        val settings = Settings(context)
        if (!settings.enabled) return true
        val wanted = "${LocalDate.now()}|${settings.skipped}|${settings.adjustment}|${settings.target}"
        if (settings.applied == wanted) return true

        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return false
        return try {
            val set = manager.setBitmap(render(context), null, true, settings.target) != 0
            if (set) settings.applied = wanted
            Log.i(TAG, "wallpaper $wanted set=$set")
            set
        } catch (e: Exception) {
            Log.e(TAG, "could not set wallpaper", e)
            false
        }
    }

    /** Starts or stops the daily change to match the settings. */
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

    private fun screenSize(context: Context): Point {
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val size = Point()
        @Suppress("DEPRECATION")
        display.getRealSize(size)
        return Point(min(size.x, size.y), max(size.x, size.y))
    }
}
