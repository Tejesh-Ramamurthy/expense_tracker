package dev.personal.expensetracker.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MentionsMoneyTest {
    @Test fun `amounts in any style`() {
        for (text in listOf("Rs.500 spent", "INR 1,200.00", "₹99", "A/C X1234 debited by 120.5 on", "USD 20.00 spent", "500 rupees"))
            assertTrue(text, mentionsMoney(text))
    }

    @Test fun `numbers that are not money`() {
        for (text in listOf("Your parcel 12345 arrives at 5", "123456 is your login code", "Call 1800 200 300", ""))
            assertFalse(text, mentionsMoney(text))
    }
}
