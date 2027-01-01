package app.hijriwallpaper

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import java.util.concurrent.Executors

/** The front page: today's date, a hadith, and what is coming up. */
class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var settings: Settings
    private lateinit var reminder: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)
        drawBehindBars(findViewById(R.id.content))
        drawCover()

        findViewById<Button>(R.id.wallpaper_button).setOnClickListener { open(WallpaperActivity::class.java) }
        findViewById<Button>(R.id.calendar_button).setOnClickListener { open(CalendarActivity::class.java) }
        findViewById<View>(R.id.notice).setOnClickListener { open(WallpaperActivity::class.java) }

        reminder = findViewById(R.id.reminder)
        reminder.isChecked = settings.fastingReminder
        reminder.setOnCheckedChangeListener { _, on ->
            if (on && !mayNotify()) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            } else {
                setReminder(on)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        showToday()
        val app = applicationContext
        Updater.schedule(app)
        Reminder.schedule(app)
        worker.execute {
            val status = Updater.update(app)
            runOnUiThread { showNotice(status) }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (mayNotify()) setReminder(true) else reminder.isChecked = false
    }

    private fun open(screen: Class<out Activity>) = startActivity(Intent(this, screen))

    private fun mayNotify() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun setReminder(on: Boolean) {
        settings.fastingReminder = on
        Reminder.schedule(applicationContext)
    }

    private fun drawCover() {
        val width = Updater.screenSize(this).x.toFloat()
        val cover = Artist(width, width * 0.95f, Design(pattern = 1, palette = 1, seed = 7)).draw()
        findViewById<ImageView>(R.id.cover).setImageBitmap(cover)
    }

    private fun showToday() {
        val today = Updater.today(settings)
        findViewById<TextView>(R.id.weekday).text = today.weekday
        findViewById<TextView>(R.id.hijri).text = today.hijri.text
        findViewById<TextView>(R.id.gregorian).text = today.gregorian

        val hadith = Hadiths.of(today.date)
        findViewById<TextView>(R.id.hadith).text = getString(R.string.quoted, hadith.text)
        findViewById<TextView>(R.id.hadith_source).text = hadith.source

        val list = findViewById<LinearLayout>(R.id.occasions)
        list.removeAllViews()
        for (occasion in Occasions.upcoming(today.date, settings.adjustment, 4)) {
            val row = layoutInflater.inflate(R.layout.row_occasion, list, false)
            row.findViewById<TextView>(R.id.name).text = occasion.name
            row.findViewById<TextView>(R.id.detail).text = Occasions.daysText(occasion.daysLeft)
            list.addView(row)
        }
    }

    private fun showNotice(status: Status) {
        val notice = findViewById<TextView>(R.id.notice)
        val message = WallpaperActivity.message(status)
        notice.visibility = if (message == null) View.GONE else View.VISIBLE
        if (message != null) notice.setText(message)
    }
}
