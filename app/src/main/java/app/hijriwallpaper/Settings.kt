package app.hijriwallpaper

import android.app.WallpaperManager
import android.content.Context

/** Where the wallpaper behind the date comes from. */
enum class Source { FOLLOW, PHOTO, DESIGN }

class Settings(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Whether the app puts the Hijri date on the wallpaper at all. */
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()

    var source: Source
        get() = Source.valueOf(prefs.getString("source", null) ?: Source.FOLLOW.name)
        set(value) = prefs.edit().putString("source", value.name).apply()

    /** Goes up each time a picture is picked or followed, so a new one is noticed. */
    var photoVersion: Int
        get() = prefs.getInt("photoVersion", 0)
        set(value) = prefs.edit().putInt("photoVersion", value).apply()

    /** Starts out level with Olauncher's own date, just to its right. */
    var dateStyle: DateStyle
        get() {
            val dp = context.resources.displayMetrics.density
            val screen = Updater.screenSize(context)
            return DateStyle(
                x = prefs.getFloat("dateX", HomeMock.DATE_END * dp / screen.x),
                y = prefs.getFloat("dateY", HomeMock.DATE_BASELINE * dp / screen.y),
                size = prefs.getInt("dateSize", 100),
                bold = prefs.getBoolean("dateBold", true),
                layout = DateLayout.valueOf(prefs.getString("dateLayout", null) ?: DateLayout.STACKED.name),
            )
        }
        set(value) = prefs.edit()
            .putFloat("dateX", value.x)
            .putFloat("dateY", value.y)
            .putInt("dateSize", value.size)
            .putBoolean("dateBold", value.bold)
            .putString("dateLayout", value.layout.name)
            .apply()

    /** Days added to the calculated Hijri date, -2..2. */
    var adjustment: Int
        get() = prefs.getInt("adjustment", 0)
        set(value) = prefs.edit().putInt("adjustment", value.coerceIn(-2, 2)).apply()

    /** How many extra designs the user has skipped through; only ever grows. */
    var skipped: Int
        get() = prefs.getInt("skipped", 0)
        set(value) = prefs.edit().putInt("skipped", value).apply()

    /** WallpaperManager flags: home screen, lock screen, or both. */
    var target: Int
        get() = prefs.getInt("target", WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        set(value) = prefs.edit().putInt("target", value).apply()

    /** Whether to send a notification on the evening before a day of fasting. */
    var fastingReminder: Boolean
        get() = prefs.getBoolean("fastingReminder", false)
        set(value) = prefs.edit().putBoolean("fastingReminder", value).apply()

    /** Describes the wallpaper that was last set, so the same one is not set twice. */
    var applied: String
        get() = prefs.getString("applied", "").orEmpty()
        set(value) = prefs.edit().putString("applied", value).apply()

    /** System ids of the wallpapers this app last set; a different id means another app changed it. */
    var homeId: Int
        get() = prefs.getInt("homeId", 0)
        set(value) = prefs.edit().putInt("homeId", value).apply()

    var lockId: Int
        get() = prefs.getInt("lockId", 0)
        set(value) = prefs.edit().putInt("lockId", value).apply()

    /** System id of the last wallpaper copied from another app. */
    var capturedId: Int
        get() = prefs.getInt("capturedId", 0)
        set(value) = prefs.edit().putInt("capturedId", value).apply()
}
