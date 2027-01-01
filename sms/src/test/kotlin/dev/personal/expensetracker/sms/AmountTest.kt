package dev.personal.expensetracker.sms

import org.junit.Assert.assertEquals
import org.junit.Test

/** The balance or card limit must never be taken for the amount. */
class AmountTest {
    @Test fun `balance before the amount`() =
        assertEquals(60_00, found("Avl Bal in A/c XX1234 is Rs 9,999.00. Rs 60.00 debited on 05-12-26 to VPA cafe@ybl.").amountPaise)

    @Test fun `balance after the amount`() {
        for (tail in listOf(
            "Avl Bal Rs 9,999.00", "Avl. Lmt: INR 9,999.00", "Available balance is INR 9,999", "Total Bal:Rs.9999.00CR",
            "New Bal :INR 9999", "Rs 9,999 is your available limit", "Clear Bal Rs.9,999", "Outstanding: Rs 9,999",
        )) assertEquals(tail, 60_00, found("A/c XX1234 debited by Rs 60.00 on 05-12-26. $tail.").amountPaise)
    }

    @Test fun `loan size mentioned before the instalment`() =
        assertEquals(12_000_00, found("For your loan of Rs 5,00,000, EMI of Rs 12,000 has been debited from A/c XX1234.").amountPaise)

    @Test fun `amount styles`() {
        for ((text, paise) in listOf(
            "Rs.5" to 5_00L, "Rs 5.5" to 5_50L, "INR 1,00,000.00" to 100000_00L, "₹99.99" to 99_99L, "INR12" to 12_00L, "RS. 7/-" to 7_00L,
        )) assertEquals(text, paise, found("$text debited from A/c XX1234 on 05-12-26.").amountPaise)
    }
}
