package app.hijriwallpaper

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A Hijri (Umm al-Qura) date. */
data class Hijri(val day: Int, val month: Int, val year: Int) {
    val monthName: String get() = MONTHS[month - 1]

    /** For example "23 رجب 1448". */
    val text: String get() = "$day $monthName $year"

    /** For example "الثالث والعشرون". */
    val dayInWords: String get() = DAYS[day - 1]

    companion object {
        private val MONTHS = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
        private val UNITS = listOf(
            "الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع", "الثامن", "التاسع",
        )
        private val DAYS = UNITS + "العاشر" + "الحادي عشر" + "الثاني عشر" +
            UNITS.drop(2).map { "$it عشر" } + "العشرون" + "الحادي والعشرون" +
            UNITS.drop(1).map { "$it والعشرون" } + "الثلاثون"

        /** [adjustment] shifts the result, for places whose moon sighting differs. */
        fun of(date: LocalDate, adjustment: Int = 0): Hijri {
            val hijri = HijrahDate.from(date.plusDays(adjustment.toLong()))
            return Hijri(
                day = hijri.get(ChronoField.DAY_OF_MONTH),
                month = hijri.get(ChronoField.MONTH_OF_YEAR),
                year = hijri.get(ChronoField.YEAR_OF_ERA),
            )
        }

        /** The Gregorian date of the first day of a Hijri month. */
        fun monthStart(year: Int, month: Int, adjustment: Int = 0): LocalDate =
            LocalDate.from(HijrahDate.of(year, month, 1)).minusDays(adjustment.toLong())

        fun monthLength(year: Int, month: Int): Int = HijrahDate.of(year, month, 1).lengthOfMonth()
    }
}

/** One calendar day, in both calendars. */
class Day(val date: LocalDate, adjustment: Int) {
    val hijri = Hijri.of(date, adjustment)
    val weekday: String get() = WEEKDAYS[date.dayOfWeek.value - 1]
    val gregorian: String get() = "${date.dayOfMonth} / ${date.monthValue} / ${date.year}"

    private companion object {
        val WEEKDAYS = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
    }
}
