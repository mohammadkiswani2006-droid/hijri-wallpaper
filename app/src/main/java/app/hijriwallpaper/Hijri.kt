package app.hijriwallpaper

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A Hijri (Umm al-Qura) date with its Arabic wording. */
data class Hijri(val day: Int, val month: Int, val year: Int, val weekday: String, val gregorian: String) {
    val monthName: String get() = MONTHS[month - 1]

    companion object {
        private val MONTHS = listOf(
            "محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة",
        )
        private val WEEKDAYS = listOf(
            "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد",
        )

        /** [adjustment] shifts only the Hijri date, for places whose moon sighting differs. */
        fun of(date: LocalDate, adjustment: Int = 0): Hijri {
            val hijri = HijrahDate.from(date.plusDays(adjustment.toLong()))
            return Hijri(
                day = hijri.get(ChronoField.DAY_OF_MONTH),
                month = hijri.get(ChronoField.MONTH_OF_YEAR),
                year = hijri.get(ChronoField.YEAR_OF_ERA),
                weekday = WEEKDAYS[date.dayOfWeek.value - 1],
                gregorian = arabicDigits("${date.dayOfMonth} / ${date.monthValue} / ${date.year}"),
            )
        }

        fun arabicDigits(text: String): String =
            text.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
    }
}
