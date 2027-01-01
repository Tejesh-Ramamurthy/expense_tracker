package dev.personal.expensetracker.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatTest {
    private val first = sms("Rs 60 debited from A/c XX1234 on 05-12-26.")

    @Test fun `the same text delivered again is a repeat`() {
        assertTrue(first.copy(receivedAt = RECEIVED.plusMinutes(3)).isRepeatOf(first))
        assertTrue(first.isRepeatOf(first.copy(receivedAt = RECEIVED.plusMinutes(3))))
    }

    @Test fun `a different network route is still a repeat`() =
        assertTrue(first.copy(sender = "AD-MYBANK-S", body = first.body + " \n").isRepeatOf(first))

    @Test fun `same text much later is a new payment`() =
        assertFalse(first.copy(receivedAt = RECEIVED.plusHours(2)).isRepeatOf(first))

    @Test fun `different text or bank is not a repeat`() {
        assertFalse(first.copy(body = first.body.replace("60", "61")).isRepeatOf(first))
        assertFalse(first.copy(sender = "VM-OTHERB-S").isRepeatOf(first))
    }
}
