package app.hijriwallpaper

import android.app.WallpaperManager
import android.content.Context

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Whether the app puts the Hijri date on the wallpaper at all. */
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()

    /** True: a new design every day. False: the user's own picture stays, only the date changes. */
    var dailyDesign: Boolean
        get() = prefs.getBoolean("dailyDesign", false)
        set(value) = prefs.edit().putBoolean("dailyDesign", value).apply()

    /** Goes up each time the user picks a picture; 0 means none has been picked. */
    var photoVersion: Int
        get() = prefs.getInt("photoVersion", 0)
        set(value) = prefs.edit().putInt("photoVersion", value).apply()

    /** Left end of the date on the home screen, as a share of the width. */
    var dateX: Float
        get() = prefs.getFloat("dateX", 0.375f)
        set(value) = prefs.edit().putFloat("dateX", value.coerceIn(0.02f, 0.75f)).apply()

    /** Baseline of the date on the home screen, as a share of the height. */
    var dateY: Float
        get() = prefs.getFloat("dateY", 0.203f)
        set(value) = prefs.edit().putFloat("dateY", value.coerceIn(0.04f, 0.95f)).apply()

    /** Date text size in percent. */
    var dateSize: Int
        get() = prefs.getInt("dateSize", 100)
        set(value) = prefs.edit().putInt("dateSize", value).apply()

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

    /** Describes the wallpaper that was last set, so the same one is not set twice. */
    var applied: String
        get() = prefs.getString("applied", "").orEmpty()
        set(value) = prefs.edit().putString("applied", value).apply()
}
