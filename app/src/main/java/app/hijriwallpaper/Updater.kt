package app.hijriwallpaper

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.Log
import android.view.Display
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/** How things stand after trying to set the wallpaper. */
enum class Status { OFF, OK, NEEDS_PHOTO, NEEDS_ACCESS, WAITING, LIVE_WALLPAPER, REPLACED, FAILED }

/** Puts today's date on the wallpaper and keeps the next update scheduled. */
object Updater {
    const val TAG = "HijriWallpaper"
    private const val JOB_ID = 1

    fun today(settings: Settings) = Day(LocalDate.now(), settings.adjustment)

    /** The wallpaper without the date, or null if there is none yet. Slow. */
    fun background(context: Context): Bitmap? {
        val settings = Settings(context)
        return when (settings.source) {
            Source.FOLLOW -> Photo.load(context, Photo.FOLLOWED)
            Source.PHOTO -> Photo.load(context, Photo.PICKED)
            Source.DESIGN -> {
                val size = screenSize(context)
                val design = Design.of(LocalDate.now().toEpochDay(), settings.skipped)
                Artist(size.x.toFloat(), size.y.toFloat(), design).draw()
            }
        }
    }

    /** Sets today's wallpaper unless it is already set. Slow. */
    @Synchronized
    fun update(context: Context): Status {
        val settings = Settings(context)
        if (!settings.enabled) return Status.OFF
        return try {
            apply(context, settings)
        } catch (e: Exception) {
            Log.e(TAG, "could not set wallpaper", e)
            Status.FAILED
        }
    }

    private fun apply(context: Context, settings: Settings): Status {
        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return Status.FAILED
        val follow = settings.source == Source.FOLLOW
        if (follow) Follow.capture(context, settings)?.let { return it }

        val onHome = settings.target and WallpaperManager.FLAG_SYSTEM != 0
        val onLock = settings.target and WallpaperManager.FLAG_LOCK != 0
        val picture = if (settings.source == Source.DESIGN) settings.skipped else settings.photoVersion
        val wanted = with(settings) {
            listOf(LocalDate.now(), "$source$picture", adjustment, target, dateStyle.key).joinToString("|")
        }
        // An app that changes the wallpaper sets the two screens one after the other, so the lock
        // screen can be replaced just after this app has already dealt with the home screen.
        val replaced = onHome && manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) != settings.homeId ||
            onLock && manager.getWallpaperId(WallpaperManager.FLAG_LOCK) != settings.lockId
        if (settings.applied == wanted) {
            if (!replaced) return Status.OK
            // With a fixed picture or a design, leave alone what the user may have chosen elsewhere.
            if (!follow) return Status.REPLACED
        }

        val background = background(context) ?: return Status.NEEDS_PHOTO
        val day = today(settings)
        val w = background.width.toFloat()
        val h = background.height.toFloat()
        fun set(flag: Int, drawDate: (Canvas) -> Unit): Int {
            val bitmap = background.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(bitmap)
            // Undo the enlargement, so the date ends up where the preview showed it.
            val shrink = 1 / systemZoom()
            canvas.scale(shrink, shrink, w / 2, h / 2)
            drawDate(canvas)
            Marker.stamp(bitmap)
            return manager.setBitmap(bitmap, null, true, flag)
        }
        if (onHome) {
            settings.homeId = set(WallpaperManager.FLAG_SYSTEM) { DateLabel.drawOnHome(it, w, h, day, settings.dateStyle) }
        }
        if (onLock) {
            settings.lockId = set(WallpaperManager.FLAG_LOCK) { DateLabel.drawOnLock(it, w, h, day, settings.dateStyle) }
        }
        val ok = (!onHome || settings.homeId != 0) && (!onLock || settings.lockId != 0)
        if (ok) settings.applied = wanted
        Log.i(TAG, "wallpaper $wanted set=$ok")
        return if (ok) Status.OK else Status.FAILED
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

        // A safety net for phones whose battery saver drops alarms. It is also how a wallpaper set
        // by another app is noticed, since Android does not tell apps about that.
        val minutes = if (Settings(context).source == Source.FOLLOW) 15L else 180L
        val period = TimeUnit.MINUTES.toMillis(minutes)
        if (jobs.getPendingJob(JOB_ID)?.intervalMillis != period) {
            jobs.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, BackupJobService::class.java))
                    .setPeriodic(period)
                    .setPersisted(true)
                    .build(),
            )
        }
    }

    /** Many phones show the wallpaper slightly enlarged around its middle, usually by 10%. */
    @SuppressLint("DiscouragedApi") // Android has no public way to ask for this.
    private fun systemZoom(): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 1f
        val system = Resources.getSystem()
        val id = system.getIdentifier("config_wallpaperMaxScale", "dimen", "android")
        return if (id == 0) 1f else system.getFloat(id).coerceIn(1f, 1.5f)
    }

    fun screenSize(context: Context): Point {
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val size = Point()
        @Suppress("DEPRECATION")
        display.getRealSize(size)
        return Point(min(size.x, size.y), max(size.x, size.y))
    }
}
