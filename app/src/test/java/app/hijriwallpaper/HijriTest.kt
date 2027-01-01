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
    fun `adjustment moves the hijri date but not the weekday`() {
        val date = LocalDate.parse("2025-03-01")
        val adjusted = Hijri.of(date, 1)
        assertEquals(2, adjusted.day)
        assertEquals("السبت", adjusted.weekday)
        assertEquals(8, Hijri.of(date, -1).month)
    }

    @Test
    fun `digits are written in Arabic`() {
        assertEquals("١٤٤٨", Hijri.arabicDigits("1448"))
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
