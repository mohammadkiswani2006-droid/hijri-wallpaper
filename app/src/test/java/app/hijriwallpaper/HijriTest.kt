package app.hijriwallpaper

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HijriTest {
    private fun check(gregorian: String, day: Int, month: Int, year: Int) {
        val hijri = Hijri.of(LocalDate.parse(gregorian))
        assertEquals(Triple(day, month, year), Triple(hijri.day, hijri.month, hijri.year))
    }

    @Test
    fun `matches known Umm al-Qura dates`() {
        check("2024-03-11", 1, 9, 1445)
        check("2024-07-07", 1, 1, 1446)
        check("2025-03-01", 1, 9, 1446)
        check("2025-03-30", 1, 10, 1446)
    }

    @Test
    fun `adjustment moves the date across a month boundary`() {
        val date = LocalDate.parse("2025-03-01")
        assertEquals(2, Hijri.of(date, 1).day)
        assertEquals(8, Hijri.of(date, -1).month)
    }

    @Test
    fun `text uses English digits`() {
        assertEquals("1 رمضان 1446", Hijri.of(LocalDate.parse("2025-03-01")).text)
    }

    @Test
    fun `every design differs from the one before it`() {
        for (day in 20_000L..24_000L) {
            val today = Design.of(day, 0)
            val tomorrow = Design.of(day + 1, 0)
            assertNotEquals(today.pattern, tomorrow.pattern)
            assertNotEquals(today.palette, tomorrow.palette)
            // Skipping a design today must not bring the same one back tomorrow.
            assertNotEquals(Design.of(day, 1), Design.of(day + 1, 1))
        }
    }
}
