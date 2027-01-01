package dev.personal.expensetracker.sms

import dev.personal.expensetracker.sms.Direction.IN
import dev.personal.expensetracker.sms.Direction.OUT
import dev.personal.expensetracker.sms.SkipReason.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** Less common wordings, each one a way the reader could plausibly slip. */
class MoreWordingsTest {
    private fun check(body: String, paise: Long, direction: Direction, merchant: String?) {
        val t = found(body)
        assertEquals(body, Triple(paise, direction, merchant), Triple(t.amountPaise, t.direction, t.merchant))
    }

    @Test fun `bank transfer out by IMPS`() = check("Rs 2,000.00 debited from A/c XX1234 on 05-12-26 towards IMPS to DEMO LANDLORD. IMPS Ref 600000000020.", 2000_00, OUT, "DEMO LANDLORD")
    @Test fun `transfer to another account number`() = check("INR 700.00 debited from A/c no. XX1234 and credited to A/c XX9876 on 05-12-26 via IMPS. Ref 600000000021", 700_00, OUT, null)
    @Test fun `time before the payee`() = check("Rs.55 debited from A/c XX1234 at 14:20 on 05-12-26 to JUICE BAR. Ref 600000000022", 55_00, OUT, "JUICE BAR")
    @Test fun `thank you for using your card`() = check("Thank you for using your Card ending 1234 for a purchase of Rs 1,050.00 at DECATHLON on 05/12/26.", 1050_00, OUT, "DECATHLON")
    @Test fun `transaction of an amount on a card`() = check("Transaction of Rs.320.00 on your Card XX1234 at PVR CINEMAS on 05/12/26 was successful.", 320_00, OUT, "PVR CINEMAS")
    @Test fun `autopay that has run`() = check("Your A/c XX1234 is debited with Rs 119.00 on 05-12-26 for SPOTIFY autopay. UMN 12ab@okbank", 119_00, OUT, "SPOTIFY")
    @Test fun `phone number VPA`() = check("Rs 40.00 debited from a/c XX1234 on 05-12-26 to VPA 9900000000@ybl (UPI Ref No 600000000023)", 40_00, OUT, "9900000000")
    @Test fun `no spaces after colons`() = check("Your a/c XX1234 debited for Rs:90.00 on 05-12-26 trf to PARKING LOT. UPI Ref:600000000024. Avl Bal Rs:100.00", 90_00, OUT, "PARKING LOT")
    @Test fun `refund credited by a merchant`() = check("Your A/c XX1234 is credited with Rs 450.00 on 05-12-26 towards refund from AJIO. Avl Bal Rs 8,000", 450_00, IN, "AJIO")
    @Test fun `interest`() = check("Interest of Rs.312.00 credited to your A/c XX1234 on 05-12-26. Avl Bal Rs 8,312.00", 312_00, IN, null)
    @Test fun `credit alert with VPA`() = check("Credit Alert!\nRs.20.00 credited to HDFC Bank A/c XX1234 on 05-12-26 from VPA demo.pal@okaxis (UPI 600000000025)", 20_00, IN, "demo.pal")
    @Test fun `payment received into the account is income`() = check("Payment of Rs 600 from DEMO CLIENT received in your A/c XX1234 on 05-12-26. Ref 600000000026", 600_00, IN, "DEMO CLIENT")
    @Test fun `bill paid from the bank account`() = check("Rs 999.00 paid to JIO FIBER from A/c XX1234 on 05-12-26.", 999_00, OUT, "JIO FIBER")

    @Test fun `refund that has only been started`() = assertEquals(NOT_A_TRANSACTION, skipped("Refund of Rs 450 initiated by AJIO. It will be credited to your A/c XX1234 in 5 days."))
    @Test fun `autopay being set up`() = assertEquals(DUE_REMINDER, skipped("UPI mandate for Rs 119.00 to SPOTIFY is created on your A/c XX1234."))
    @Test fun `low balance notice`() = assertEquals(NOT_A_TRANSACTION, skipped("Balance in your A/c XX1234 is below Rs 10,000. Please maintain the minimum balance."))
    @Test fun `EMI conversion offer on a past spend`() = assertEquals(OFFER, skipped("Convert your recent spends of up to Rs 9,000 on your Bank Card into EMI. Apply now."))
    @Test fun `cheque that bounced`() = assertEquals(FAILED, skipped("Cheque of Rs 5,000 from A/c XX1234 could not be processed due to insufficient funds."))

    @Test fun `advice about failed payments does not hide a real one`() = check("Rs 3,000 debited from A/c XX1234 on 05-12-26 at CITY FUEL. In case of a failed transaction, amount will be reversed in 5 days.", 3000_00, OUT, "CITY FUEL")
    @Test fun `an absurdly long number is not an amount`() = assertEquals(NOT_UNDERSTOOD, skipped("Rs 99999999999999999999999 debited from A/c XX1234."))

    @Test(timeout = 20_000) fun `cut off or garbled messages never crash`() {
        val samples = listOf(
            "INR 99.00 debited\nA/c no. XX1234\n05-12-26, 14:20:33\nUPI/P2M/600000000005/BLUE CAFE\nNot you? SMS BLOCKUPI",
            "Payment of Rs 12,450.00 received towards your SBI Credit Card ending 1234 on 05/12/26. Thank you.",
            "Update! INR 85,000.00 deposited in A/c XX1234 on 05-DEC-26 for NEFT Cr-ABCD0000001-DEMO STUDIO-DEC SALARY. Avl bal INR 1,000.",
        )
        for (s in samples) for (i in 0..s.length) for (junk in listOf("", "\n", "Rs,,", "₹🙂", "-")) {
            SmsReader.read(sms(s.take(i) + junk))
            SmsReader.read(sms(junk + s.drop(i)))
        }
        SmsReader.read(sms("payment Rs 1 to A/c bal ".repeat(400)))
    }
}
