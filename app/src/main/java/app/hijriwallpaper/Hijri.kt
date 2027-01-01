package app.hijriwallpaper

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A Hijri (Umm al-Qura) date. */
data class Hijri(val day: Int, val month: Int, val year: Int) {
    /** For example "23 رجب 1448". */
    val text: String get() = "$day ${MONTHS[month - 1]} $year"

    companion object {
        private val MONTHS = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )

        /** [adjustment] shifts the result, for places whose moon sighting differs. */
        fun of(date: LocalDate, adjustment: Int = 0): Hijri {
            val hijri = HijrahDate.from(date.plusDays(adjustment.toLong()))
            return Hijri(
                day = hijri.get(ChronoField.DAY_OF_MONTH),
                month = hijri.get(ChronoField.MONTH_OF_YEAR),
                year = hijri.get(ChronoField.YEAR_OF_ERA),
            )
        }
    }
}
