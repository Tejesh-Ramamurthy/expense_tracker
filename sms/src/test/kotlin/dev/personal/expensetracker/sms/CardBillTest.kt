package dev.personal.expensetracker.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Paying a card bill from the bank must not be counted on top of the card's own purchases. */
class CardBillTest {
    @Test fun `bank messages for paying a card bill`() {
        for (body in listOf(
            "Rs.12,450.00 debited from A/c XX1234 on 05-12-26 towards Credit Card payment. Ref 600000000030",
            "INR 8,000 debited from A/c XX1234 on 05-DEC-26. Info: BIL/CREDIT CARD BILL/600000000031.",
            "Rs 4,300 paid from A/c XX1234 to HDFC Credit Card XX9876 on 05-12-26.",
            "Rs.5,000.00 debited from a/c XX1234 on 05-12-26 to VPA cred.club@axisb (UPI Ref No 600000000032)",
            "Sent Rs.5000.00\nFrom HDFC Bank A/C *1234\nTo CRED\nOn 05/12/26\nRef 600000000033",
            "Rs 900 debited from A/c XX1234 on 05-12-26 for CC PAYMENT.",
            "Your A/c XX1234 is debited with Rs 700 on 05-12-26 for autopay of SBI Card bill.",
        )) assertTrue(body, found(body).isCardBill)
    }

    @Test fun `spending on a card is not a card bill`() {
        for (body in listOf(
            "Rs.499.00 spent on your SBI Credit Card ending 1234 at NETFLIX on 05/12/26.",
            "INR 1,649.00 spent using ICICI Bank Credit Card XX1234 on 05-Dec-26 on SWIGGY. Call 1800 to block credit card.",
            "Transaction of Rs.320.00 on your Credit Card XX1234 at PVR CINEMAS on 05/12/26 was successful.",
            "Rs 60 debited from your Credit Card XX1234 for payment to UBER on 05/12/26.",
            "Rs.80 debited from A/c XX1234 on 05-12-26 to VPA sacred.books@ybl.",
            "Rs 5000 withdrawn from Card XX1234 at MG ROAD on 05-12-26.",
        )) assertFalse(body, found(body).isCardBill)
    }

    @Test fun `a refund to a card is not a card bill`() =
        assertFalse(found("Refund of Rs.899.00 from MYNTRA has been credited to your Credit Card ending 1234 on 05/12/26.").isCardBill)
}
