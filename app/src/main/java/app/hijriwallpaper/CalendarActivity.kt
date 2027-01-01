package app.hijriwallpaper

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** One Hijri month at a time, with the Gregorian day under each date. */
class CalendarActivity : Activity() {
    private lateinit var settings: Settings
    private var year = 0
    private var month = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        settings = Settings(this)
        drawBehindBars(findViewById(R.id.content), padTop = true)
        findViewById<Button>(R.id.previous).setOnClickListener { move(-1) }
        findViewById<Button>(R.id.next).setOnClickListener { move(1) }
        findViewById<Button>(R.id.today).setOnClickListener { showToday() }
        showToday()
    }

    private fun showToday() {
        val today = Updater.today(settings).hijri
        year = today.year
        month = today.month
        show()
    }

    private fun move(months: Int) {
        val index = year * 12 + month - 1 + months
        if (index / 12 !in FIRST_YEAR..LAST_YEAR) return
        year = index / 12
        month = index % 12 + 1
        show()
    }

    private fun show() {
        val start = Hijri.monthStart(year, month, settings.adjustment)
        val days = List(Hijri.monthLength(year, month)) { Day(start.plusDays(it.toLong()), settings.adjustment) }
        findViewById<TextView>(R.id.title).text = getString(R.string.month_title, days[0].hijri.monthName, year)
        findViewById<TextView>(R.id.span).text =
            getString(R.string.month_span, days.first().gregorian, days.last().gregorian)
        findViewById<MonthView>(R.id.month).days = days

        val list = findViewById<LinearLayout>(R.id.occasions)
        list.removeAllViews()
        for (day in days) {
            val name = Occasions.nameOf(day.hijri) ?: continue
            val row = layoutInflater.inflate(R.layout.row_occasion, list, false)
            row.findViewById<TextView>(R.id.name).text = name
            row.findViewById<TextView>(R.id.detail).text =
                getString(R.string.day_detail, day.weekday, day.hijri.day, day.hijri.monthName)
            list.addView(row)
        }
    }

    private companion object {
        // Well inside the range the Umm al-Qura tables cover.
        const val FIRST_YEAR = 1400
        const val LAST_YEAR = 1550
    }
}
