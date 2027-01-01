package app.hijriwallpaper

import android.app.Activity
import android.app.WallpaperManager
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var settings: Settings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)
        keepPanelAboveNavigationBar()

        val daily = findViewById<Switch>(R.id.daily)
        daily.isChecked = settings.enabled
        daily.setOnCheckedChangeListener { _, on ->
            settings.enabled = on
            // Turning it back on must win over whatever wallpaper was chosen in between.
            settings.applied = ""
            Updater.schedule(applicationContext)
            refresh(announce = on)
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

        findViewById<Button>(R.id.minus).setOnClickListener { adjust(-1) }
        findViewById<Button>(R.id.plus).setOnClickListener { adjust(+1) }
        findViewById<Button>(R.id.another).setOnClickListener {
            settings.skipped += 1
            refresh(announce = settings.enabled)
        }
        showAdjustment()
    }

    override fun onResume() {
        super.onResume()
        Updater.schedule(applicationContext)
        refresh(announce = false)
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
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

    /** Redraws the preview and, when the daily change is on, sets the wallpaper to match. */
    private fun refresh(announce: Boolean) {
        val app = applicationContext
        worker.execute {
            val bitmap = Updater.render(app)
            runOnUiThread { findViewById<ImageView>(R.id.preview).setImageBitmap(bitmap) }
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
}
