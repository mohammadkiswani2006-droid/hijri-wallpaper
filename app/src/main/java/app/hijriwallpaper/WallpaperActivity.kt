package app.hijriwallpaper

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION
import android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

/** Chooses the wallpaper, and where and how the date is written on it. */
class WallpaperActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var settings: Settings
    private lateinit var preview: PreviewView
    private lateinit var enabled: Switch
    private lateinit var panel: View
    private lateinit var placing: View
    private var status = Status.OFF

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wallpaper)
        settings = Settings(this)
        preview = findViewById(R.id.preview)
        enabled = findViewById(R.id.enabled)
        panel = findViewById(R.id.panel)
        placing = findViewById(R.id.placing)
        drawBehindBars(panel, placing)

        enabled.isChecked = settings.enabled
        enabled.setOnCheckedChangeListener { _, on ->
            settings.enabled = on
            // Turning it back on must win over whatever wallpaper was chosen in between.
            settings.applied = ""
            Updater.schedule(applicationContext)
            if (on) start() else refresh(announce = false)
        }

        val source = findViewById<RadioGroup>(R.id.source)
        source.check(
            when (settings.source) {
                Source.FOLLOW -> R.id.source_follow
                Source.PHOTO -> R.id.source_photo
                Source.DESIGN -> R.id.source_design
            },
        )
        source.setOnCheckedChangeListener { _, id ->
            settings.source = when (id) {
                R.id.source_follow -> Source.FOLLOW
                R.id.source_photo -> Source.PHOTO
                else -> Source.DESIGN
            }
            Updater.schedule(applicationContext)
            if (settings.enabled) start() else refresh(announce = false)
        }

        findViewById<Button>(R.id.background_button).setOnClickListener { backgroundAction() }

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
            refresh(announce = true)
        }

        findViewById<Button>(R.id.minus).setOnClickListener { adjust(-1) }
        findViewById<Button>(R.id.plus).setOnClickListener { adjust(+1) }
        showAdjustment()
        setUpPlacing()
        showStatus()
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

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (preview.editing) stopPlacing(save = false) else super.onBackPressed()
    }

    // region choosing the wallpaper

    /** Sets the wallpaper, first asking for whatever the chosen source still needs. */
    private fun start() {
        when {
            settings.source == Source.PHOTO && !Photo.exists(this, Photo.PICKED) -> pick(PICK_PHOTO)
            settings.source == Source.FOLLOW && !Follow.canRead(this) -> explainAccess()
            else -> {
                refresh(announce = true)
                askToRunInBackground()
            }
        }
    }

    private fun backgroundAction() {
        when {
            status == Status.REPLACED -> {
                settings.applied = ""
                refresh(announce = true)
            }
            settings.source == Source.PHOTO -> pick(PICK_PHOTO)
            settings.source == Source.DESIGN -> {
                settings.skipped += 1
                refresh(announce = true)
            }
            !Follow.canRead(this) -> explainAccess()
            else -> refresh(announce = true)
        }
    }

    private fun explainAccess() {
        AlertDialog.Builder(this)
            .setTitle(R.string.access_title)
            .setMessage(R.string.access_message)
            .setPositiveButton(R.string.access_open) { _, _ -> requestAccess() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun requestAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
            return
        }
        openSystemScreen(ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
    }

    /** Opens the system's own prompt; without this many phones stop the midnight update. */
    @SuppressLint("BatteryLife")
    private fun askToRunInBackground() {
        if (getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) return
        openSystemScreen(ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
    }

    private fun openSystemScreen(action: String) {
        try {
            startActivity(Intent(action, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            Log.w(Updater.TAG, "this phone has no screen for $action", e)
            Toast.makeText(this, R.string.no_screen, Toast.LENGTH_LONG).show()
        }
    }

    private fun pick(request: Int) {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        @Suppress("DEPRECATION")
        startActivityForResult(intent, request)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        val app = applicationContext
        val name = if (requestCode == PICK_PHOTO) Photo.PICKED else Photo.SCREENSHOT
        worker.execute {
            val saved = try {
                Photo.save(app, uri, Updater.screenSize(app), name)
                true
            } catch (e: Exception) {
                Log.e(Updater.TAG, "could not read picture", e)
                false
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                when {
                    !saved -> Toast.makeText(app, R.string.photo_failed, Toast.LENGTH_LONG).show()
                    requestCode == PICK_SCREENSHOT -> showScreenshot(Photo.load(app, name))
                    else -> {
                        settings.photoVersion += 1
                        refresh(announce = true)
                        if (settings.enabled) askToRunInBackground()
                    }
                }
            }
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

    /** Redraws the preview and, when the app is switched on, sets the wallpaper to match. */
    private fun refresh(announce: Boolean) {
        val app = applicationContext
        preview.invalidate()
        worker.execute {
            val result = Updater.update(app)
            val picture = Updater.background(app)
            runOnUiThread {
                status = result
                preview.picture = picture
                showStatus()
                if (announce && result == Status.OK) {
                    Toast.makeText(app, R.string.applied, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showStatus() {
        val view = findViewById<TextView>(R.id.status)
        val message = message(status)
        view.visibility = if (message == null) View.GONE else View.VISIBLE
        if (message != null) view.setText(message)

        findViewById<Button>(R.id.background_button).setText(
            when {
                status == Status.REPLACED -> R.string.set_again
                settings.source == Source.DESIGN -> R.string.another
                settings.source == Source.FOLLOW ->
                    if (Follow.canRead(this)) R.string.check_now else R.string.give_access
                Photo.exists(this, Photo.PICKED) -> R.string.change_photo
                else -> R.string.pick_photo
            },
        )
    }

    // endregion
    // region placing the date

    private fun setUpPlacing() {
        findViewById<Button>(R.id.place_button).setOnClickListener { startPlacing() }
        preview.setOnClickListener { startPlacing() }
        // See-through while dragging, so the date can go anywhere on the screen.
        preview.onDragging = { dragging -> placing.animate().alpha(if (dragging) 0.12f else 1f).setDuration(120) }

        val dp = resources.displayMetrics.density
        val step = (dp * 1.5f).toInt().coerceAtLeast(1)
        findViewById<Button>(R.id.left).setOnClickListener { preview.nudge(-step, 0) }
        findViewById<Button>(R.id.right).setOnClickListener { preview.nudge(step, 0) }
        findViewById<Button>(R.id.up).setOnClickListener { preview.nudge(0, -step) }
        findViewById<Button>(R.id.down).setOnClickListener { preview.nudge(0, step) }

        val layouts = findViewById<LinearLayout>(R.id.layouts)
        for (layout in DateLayout.entries) {
            val chip = LayoutChip(this, layout, Updater.today(settings))
            chip.setOnClickListener {
                preview.style = preview.style.copy(layout = layout)
                showLayout()
            }
            val size = LinearLayout.LayoutParams((116 * dp).toInt(), (64 * dp).toInt())
            size.marginEnd = (8 * dp).toInt()
            layouts.addView(chip, size)
        }

        findViewById<SeekBar>(R.id.size).setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) preview.style = preview.style.copy(size = SMALLEST_SIZE + progress)
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        findViewById<Switch>(R.id.bold).setOnCheckedChangeListener { _, on ->
            preview.style = preview.style.copy(bold = on)
        }
        findViewById<Button>(R.id.screenshot_button).setOnClickListener {
            if (preview.screenshot == null) {
                pick(PICK_SCREENSHOT)
            } else {
                Photo.delete(this, Photo.SCREENSHOT)
                showScreenshot(null)
            }
        }
        findViewById<Button>(R.id.confirm).setOnClickListener { stopPlacing(save = true) }
        findViewById<Button>(R.id.cancel).setOnClickListener { stopPlacing(save = false) }
    }

    private fun startPlacing() {
        if (preview.editing) return
        findViewById<SeekBar>(R.id.size).progress = preview.style.size - SMALLEST_SIZE
        findViewById<Switch>(R.id.bold).isChecked = preview.style.bold
        showLayout()
        showScreenshot(Photo.load(this, Photo.SCREENSHOT))
        panel.visibility = View.GONE
        placing.visibility = View.VISIBLE
        preview.editing = true
    }

    private fun stopPlacing(save: Boolean) {
        preview.editing = false
        placing.visibility = View.GONE
        panel.visibility = View.VISIBLE
        if (save) {
            settings.dateStyle = preview.style
            refresh(announce = true)
        } else {
            preview.style = settings.dateStyle
        }
    }

    private fun showLayout() {
        val layouts = findViewById<LinearLayout>(R.id.layouts)
        for (i in 0 until layouts.childCount) {
            val chip = layouts.getChildAt(i) as LayoutChip
            chip.isSelected = chip.layout == preview.style.layout
            chip.invalidate()
        }
    }

    private fun showScreenshot(bitmap: Bitmap?) {
        preview.screenshot = bitmap
        findViewById<Button>(R.id.screenshot_button)
            .setText(if (bitmap == null) R.string.use_screenshot else R.string.remove_screenshot)
    }

    // endregion

    companion object {
        private const val PICK_PHOTO = 1
        private const val PICK_SCREENSHOT = 2
        private const val SMALLEST_SIZE = 60

        /** What to tell the user about [status], or null if there is nothing to say. */
        fun message(status: Status): Int? = when (status) {
            Status.OFF, Status.OK -> null
            Status.NEEDS_PHOTO -> R.string.status_needs_photo
            Status.NEEDS_ACCESS -> R.string.status_needs_access
            Status.WAITING -> R.string.status_waiting
            Status.LIVE_WALLPAPER -> R.string.status_live
            Status.REPLACED -> R.string.status_replaced
            Status.FAILED -> R.string.status_failed
        }
    }
}
