package app.hijriwallpaper

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OccasionsTest {
    @Test
    fun `counts down to Ramadan and the two Eids`() {
        val next = Occasions.upcoming(LocalDate.parse("2025-02-20"), 0, 7).associateBy { it.name }
        assertEquals(LocalDate.parse("2025-03-01"), next.getValue("أول رمضان").date)
        assertEquals(9, next.getValue("أول رمضان").daysLeft)
        assertEquals(LocalDate.parse("2025-03-30"), next.getValue("عيد الفطر").date)
        assertEquals(LocalDate.parse("2025-06-06"), next.getValue("عيد الأضحى").date)
        assertEquals(7, next.size)
    }

    @Test
    fun `never recommends fasting on forbidden days or during Ramadan`() {
        var date = LocalDate.parse("2025-01-01")
        repeat(3000) {
            val hijri = Hijri.of(date)
            val skip = hijri.month == 9 || (hijri.month == 10 && hijri.day == 1) ||
                (hijri.month == 12 && hijri.day in 10..13)
            if (skip) assertNull("$hijri", Occasions.fastingReason(date, 0))
            date = date.plusDays(1)
        }
    }

    @Test
    fun `recommends Mondays, Thursdays and Arafah`() {
        assertEquals("يوم الاثنين", Occasions.fastingReason(LocalDate.parse("2027-01-04"), 0))
        assertEquals("يوم عرفة", Occasions.fastingReason(LocalDate.parse("2025-06-05"), 0))
        assertNull(Occasions.fastingReason(LocalDate.parse("2027-01-05"), 0))
    }

    @Test
    fun `days are counted in correct Arabic`() {
        assertEquals("اليوم", Occasions.daysText(0))
        assertEquals("بعد 5 أيام", Occasions.daysText(5))
        assertEquals("بعد 30 يومًا", Occasions.daysText(30))
        assertEquals("بعد 100 يوم", Occasions.daysText(100))
        assertEquals("بعد 105 أيام", Occasions.daysText(105))
    }

    @Test
    fun `each day of the month has its name`() {
        fun words(day: Int) = Hijri(day, 1, 1448).dayInWords
        assertEquals("الأول", words(1))
        assertEquals("العاشر", words(10))
        assertEquals("الحادي عشر", words(11))
        assertEquals("الثالث عشر", words(13))
        assertEquals("التاسع عشر", words(19))
        assertEquals("العشرون", words(20))
        assertEquals("الحادي والعشرون", words(21))
        assertEquals("الرابع والعشرون", words(24))
        assertEquals("التاسع والعشرون", words(29))
        assertEquals("الثلاثون", words(30))
    }

    @Test
    fun `calendar months line up with their dates, also when adjusted`() {
        for (adjustment in -2..2) {
            for (month in 1..12) {
                val start = Hijri.monthStart(1448, month, adjustment)
                assertEquals(Hijri(1, month, 1448), Hijri.of(start, adjustment))
                val length = Hijri.monthLength(1448, month)
                assertEquals(length, Hijri.of(start.plusDays(length - 1L), adjustment).day)
                assertEquals(1, Hijri.of(start.plusDays(length.toLong()), adjustment).day)
            }
        }
    }

    @Test
    fun `every hadith has a source`() {
        assertEquals(30, Hadiths.all.size)
        assertTrue(Hadiths.all.all { it.text.isNotBlank() && it.source.isNotBlank() })
        assertEquals(30, Hadiths.all.distinctBy { it.text }.size)
    }
}
