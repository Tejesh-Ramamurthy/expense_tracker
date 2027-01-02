package dev.personal.expensetracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PeriodTest {
    private fun on(date: String, startDay: Int) =
        Period.containing(LocalDate.parse(date), startDay).let { "${it.start} ${it.end}" }

    @Test fun `from the 1st, it is the calendar month`() {
        assertEquals("2026-12-01 2026-12-31", on("2026-12-01", 1))
        assertEquals("2026-12-01 2026-12-31", on("2026-12-31", 1))
    }

    @Test fun `from the 8th, the first week belongs to the month before`() {
        assertEquals("2026-11-08 2026-12-07", on("2026-12-07", 8))
        assertEquals("2026-12-08 2027-01-07", on("2026-12-08", 8))
        assertEquals("2026-12-08 2027-01-07", on("2027-01-01", 8))
    }

    @Test fun `every day falls in exactly one month, for both settings`() {
        for (startDay in listOf(1, 8)) {
            var day = LocalDate.of(2027, 1, 1)
            while (day.year < 2029) {
                val period = Period.containing(day, startDay)
                assertTrue(day.toEpochDay() in period)
                assertFalse(day.toEpochDay() in period.minusMonths(1))
                assertEquals(period.start.minusDays(1), period.minusMonths(1).end)
                day = day.plusDays(1)
            }
        }
    }

    @Test fun `steps back over the new year`() =
        assertEquals(Period(YearMonth.of(2026, 12), 8), Period(YearMonth.of(2027, 1), 8).minusMonths(1))
}
