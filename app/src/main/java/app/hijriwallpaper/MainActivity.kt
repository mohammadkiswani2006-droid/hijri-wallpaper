package app.hijriwallpaper

import android.annotation.SuppressLint
import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var settings: Settings
    private lateinit var preview: PreviewView
    private lateinit var enabled: Switch
    private lateinit var daily: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)
        preview = findViewById(R.id.preview)
        enabled = findViewById(R.id.enabled)
        daily = findViewById(R.id.daily)
        keepPanelAboveNavigationBar()

        preview.onMoved = { refresh(announce = false) }

        enabled.isChecked = settings.enabled
        enabled.setOnCheckedChangeListener { _, on ->
            settings.enabled = on
            // Turning it back on must win over whatever wallpaper was chosen in between.
            settings.applied = ""
            Updater.schedule(applicationContext)
            if (on && needsPhoto()) {
                pickPhoto()
            } else {
                refresh(announce = on)
                if (on) askToRunInBackground()
            }
        }

        daily.isChecked = settings.dailyDesign
        daily.setOnCheckedChangeListener { _, on ->
            settings.dailyDesign = on
            showBackgroundButton()
            if (settings.enabled && needsPhoto()) pickPhoto() else refresh(announce = settings.enabled)
        }

        findViewById<Button>(R.id.background_button).setOnClickListener {
            if (settings.dailyDesign) {
                settings.skipped += 1
                refresh(announce = settings.enabled)
            } else {
                pickPhoto()
            }
        }

        val target = findViewById<RadioGroup>(R.id.target)
        target.check(
            when (settings.target) {
                WallpaperManager.FLAG_SYSTEM -> R.id.target_home
                WallpaperManager.FLAG_LOCK -> R.id.target_lock
                else -> R.id.target_both
            },
        )
        target.setOnCheckedChangeListener { _, id ->
            settings.target = when (id) {
                R.id.target_home -> WallpaperManager.FLAG_SYSTEM
                R.id.target_lock -> WallpaperManager.FLAG_LOCK
                else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            refresh(announce = settings.enabled)
        }

        val size = findViewById<SeekBar>(R.id.size)
        size.progress = settings.dateSize - SMALLEST_SIZE
        size.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                settings.dateSize = SMALLEST_SIZE + progress
                preview.invalidate()
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = refresh(announce = false)
        })

        findViewById<Button>(R.id.minus).setOnClickListener { adjust(-1) }
        findViewById<Button>(R.id.plus).setOnClickListener { adjust(+1) }
        showAdjustment()
        showBackgroundButton()
    }

    override fun onResume() {
        super.onResume()
        Updater.schedule(applicationContext)
        if (!needsPhoto()) refresh(announce = false)
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private fun needsPhoto() = !settings.dailyDesign && settings.photoVersion == 0

    private fun pickPhoto() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        @Suppress("DEPRECATION")
        startActivityForResult(intent, PICK_PHOTO)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != PICK_PHOTO) return
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) {
            turnOffIfNoPhoto()
            return
        }
        val app = applicationContext
        worker.execute {
            val saved = try {
                Photo.save(app, uri, Updater.screenSize(app))
                true
            } catch (e: Exception) {
                Log.e("HijriWallpaper", "could not read picture", e)
                false
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (saved) {
                    settings.photoVersion += 1
                    showBackgroundButton()
                    refresh(announce = settings.enabled)
                    if (settings.enabled) askToRunInBackground()
                } else {
                    Toast.makeText(app, R.string.photo_failed, Toast.LENGTH_LONG).show()
                    turnOffIfNoPhoto()
                }
            }
        }
    }

    /** Without a picture there is nothing to write the date on, so the switch must not stay on. */
    private fun turnOffIfNoPhoto() {
        if (needsPhoto()) enabled.isChecked = false
    }

    /** Opens the system's own prompt; without this many phones stop the midnight update. */
    @SuppressLint("BatteryLife")
    private fun askToRunInBackground() {
        if (getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) return
        try {
            startActivity(Intent(ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            Log.w("HijriWallpaper", "no battery settings on this phone", e)
        }
    }

    private fun adjust(days: Int) {
        settings.adjustment += days
        showAdjustment()
        refresh(announce = false)
    }

    private fun showAdjustment() {
        val value = settings.adjustment
        findViewById<TextView>(R.id.adjust_value).text = if (value > 0) "+$value" else "$value"
    }

    private fun showBackgroundButton() {
        findViewById<Button>(R.id.background_button).setText(
            when {
                settings.dailyDesign -> R.string.another
                settings.photoVersion == 0 -> R.string.pick_photo
                else -> R.string.change_photo
            },
        )
    }

    /** Redraws the preview and, when the app is switched on, sets the wallpaper to match. */
    private fun refresh(announce: Boolean) {
        val app = applicationContext
        preview.invalidate()
        worker.execute {
            val picture = Updater.background(app)
            runOnUiThread { preview.picture = picture }
            val ok = Updater.update(app)
            if (announce || !ok) {
                runOnUiThread {
                    Toast.makeText(app, if (ok) R.string.applied else R.string.failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun keepPanelAboveNavigationBar() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        val panel = findViewById<View>(R.id.panel)
        val bottom = panel.paddingBottom
        panel.setOnApplyWindowInsetsListener { view, insets: WindowInsets ->
            view.setPaddingRelative(
                view.paddingStart, view.paddingTop, view.paddingEnd, bottom + insets.systemWindowInsetBottom,
            )
            insets
        }
    }

    private companion object {
        const val PICK_PHOTO = 1
        const val SMALLEST_SIZE = 60
    }
}
