package app.hijriwallpaper

import java.time.DayOfWeek
import java.time.LocalDate

data class Occasion(val name: String, val date: LocalDate, val daysLeft: Int)

object Occasions {
    private const val WHITE_DAYS = "الأيام البيض"

    fun nameOf(hijri: Hijri): String? = when (hijri.month to hijri.day) {
        1 to 1 -> "رأس السنة الهجرية"
        1 to 10 -> "عاشوراء"
        9 to 1 -> "أول رمضان"
        10 to 1 -> "عيد الفطر"
        12 to 9 -> "يوم عرفة"
        12 to 10 -> "عيد الأضحى"
        // In Ramadan everyone fasts already, and 13 Dhu al-Hijjah is a day on which fasting is not allowed.
        else -> if (hijri.day == 13 && hijri.month != 9 && hijri.month != 12) WHITE_DAYS else null
    }

    /** The next date of each occasion, soonest first. */
    fun upcoming(today: LocalDate, adjustment: Int, count: Int): List<Occasion> =
        (0..385).asSequence()
            .mapNotNull { days ->
                val date = today.plusDays(days.toLong())
                nameOf(Hijri.of(date, adjustment))?.let { Occasion(it, date, days) }
            }
            .distinctBy { it.name }
            .take(count)
            .toList()

    /** Why [date] is a recommended day to fast, or null if it is not one. */
    fun fastingReason(date: LocalDate, adjustment: Int): String? {
        val hijri = Hijri.of(date, adjustment)
        val (day, month) = hijri.day to hijri.month
        return when {
            month == 9 -> null
            month == 10 && day == 1 -> null
            month == 12 && day in 10..13 -> null
            month == 12 && day == 9 -> "يوم عرفة"
            month == 1 && day == 10 -> "عاشوراء"
            month == 1 && day == 9 -> "تاسوعاء"
            day in 13..15 -> WHITE_DAYS
            date.dayOfWeek == DayOfWeek.MONDAY -> "يوم الاثنين"
            date.dayOfWeek == DayOfWeek.THURSDAY -> "يوم الخميس"
            else -> null
        }
    }

    /** "اليوم", "غدًا", "بعد 5 أيام", "بعد 30 يومًا". */
    fun daysText(days: Int): String = when {
        days == 0 -> "اليوم"
        days == 1 -> "غدًا"
        days == 2 -> "بعد يومين"
        days % 100 in 3..10 -> "بعد $days أيام"
        days % 100 in 11..99 -> "بعد $days يومًا"
        else -> "بعد $days يوم"
    }
}
