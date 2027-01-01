package dev.personal.expensetracker.sms

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateTest {
    private fun dateOf(text: String) = found("Rs 60 debited from A/c XX1234 $text.").date

    @Test fun `date styles`() {
        for (text in listOf("on 04-12-26", "on 04/12/2026", "on 04-Dec-26", "on 04Dec26", "on 4 Dec 2026", "on 2026-12-04", "on 04.12.2026", "(2026:12:04 09:00:00)"))
            assertEquals(text, LocalDate.of(2026, 12, 4), dateOf(text))
    }

    @Test fun `no date uses the day it arrived`() = assertEquals(LocalDate.of(2026, 12, 5), dateOf("via UPI"))

    @Test fun `a future or impossible date is ignored`() {
        assertEquals(LocalDate.of(2026, 12, 5), dateOf("for bill due 20-12-26"))
        assertEquals(LocalDate.of(2026, 12, 5), dateOf("on 45-19-26"))
    }

    @Test fun `a payment just before midnight on new year's eve`() {
        val result = SmsReader.read(
            sms("Rs 60 debited from A/c XX1234 on 31-12-26.", at = java.time.LocalDateTime.of(2027, 1, 1, 0, 2)),
        ) as SmsResult.Found
        assertEquals(LocalDate.of(2026, 12, 31), result.transaction.date)
    }
}
