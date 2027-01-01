package dev.personal.expensetracker.sms

import dev.personal.expensetracker.sms.SkipReason.*
import org.junit.Assert.assertEquals
import org.junit.Test

class SkippedMessagesTest {
    private val payment = "Rs.250.00 debited from A/c XX1234 on 05-12-26 to VPA cafe@ybl."

    @Test fun `plain phone numbers`() {
        for (sender in listOf("+919900000000", "9900000000", "+91 99000 00000", "56161"))
            assertEquals(sender, PHONE_NUMBER_SENDER, skipped(payment, sender))
    }

    @Test fun `OTP for a purchase`() {
        assertEquals(OTP, skipped("123456 is OTP for txn of INR 2,499.00 at FLIPKART on HDFC Bank card ending 1234. Valid for 5 mins. Do not share OTP with anyone."))
        assertEquals(OTP, skipped("Do not share 123456, your OTP for txn of Rs 500 on card XX1234 at ZOMATO."))
        assertEquals(OTP, skipped("Your one-time password is 4321 for payment of Rs 100 from a/c XX1234."))
    }

    @Test fun `payment requests`() {
        assertEquals(PAYMENT_REQUEST, skipped("DEMO SHOP has requested Rs.350.00 from you via UPI. On approving the request, Rs.350.00 will be debited from your A/c XX1234."))
        assertEquals(PAYMENT_REQUEST, skipped("DEMO SHOP sent you a payment request of Rs 90 on UPI. Pay now."))
        assertEquals(PAYMENT_REQUEST, skipped("You have a UPI collect request of INR 640 from demo@upi."))
    }

    @Test fun `bills that are due`() {
        assertEquals(DUE_REMINDER, skipped("Your SBI Credit Card XX1234 statement is sent to your email. Total Amt Due: Rs 12,450.00, Min Amt Due: Rs 620.00, due on 20/12/26."))
        assertEquals(DUE_REMINDER, skipped("Reminder: electricity bill of Rs 1,830 is due on 10-12-26. Ignore if already paid."))
        assertEquals(DUE_REMINDER, skipped("E-Mandate! Rs.649.00 will be deducted on 08/12/26 from HDFC Bank Card 1234 For NETFLIX mandate."))
        assertEquals(DUE_REMINDER, skipped("Your SIP of Rs 2000 is scheduled and will be auto-debited from A/c XX1234 on 10-Dec-26."))
    }

    @Test fun `payments that did not go through`() {
        assertEquals(FAILED, skipped("Txn of INR 3,000.00 at MAKEMYTRIP on Card XX1234 was declined due to insufficient limit."))
        assertEquals(FAILED, skipped("Your UPI payment of Rs 500 to cafe@ybl has failed. If debited, amount will be credited back to your A/c XX1234 in 3 days."))
        assertEquals(FAILED, skipped("Transaction of Rs.1,000 from A/c XX1234 was unsuccessful. Amount debited will be reversed."))
    }

    @Test fun `offers`() {
        assertEquals(OFFER, skipped("Congratulations! A pre-approved loan of Rs 5,00,000 can be credited to your A/c XX1234. Apply now."))
        assertEquals(OFFER, skipped("Get Rs 2,00,000 credited to your account in 10 seconds. Limited period offer, T&C apply."))
        assertEquals(OFFER, skipped("Flat 20% off up to Rs 150 when you pay with your Bank Card. Shop now!"))
        assertEquals("promotional sender", OFFER, skipped("Rs 100 credited to your wallet account! Play today.", sender = "AD-GAMESX-P"))
    }

    @Test fun `receipts for a bill you paid`() {
        assertEquals(BILL_RECEIPT, skipped("Payment of Rs 12,450.00 received towards your SBI Credit Card ending 1234 on 05/12/26. Thank you."))
        assertEquals(BILL_RECEIPT, skipped("Dear Customer, we have received payment of INR 8,000.00 on your ICICI Bank Credit Card XX1234 on 05-Dec-26."))
        assertEquals(BILL_RECEIPT, skipped("Your payment of Rs 4,300 has been credited to your Credit Card XX1234. Available limit is Rs 90,000."))
        assertEquals(BILL_RECEIPT, skipped("We have received your payment of Rs.299 for your mobile account 1234.", sender = "VM-TELCOX-S"))
    }

    @Test fun `messages with no money moving`() {
        assertEquals(NOT_A_TRANSACTION, skipped("Your parcel is out for delivery and will reach you today."))
        assertEquals(NOT_A_TRANSACTION, skipped("Available balance in A/c XX1234 as on 05-12-26 is Rs 45,000.00."))
    }

    @Test fun `foreign currency is flagged, not read as the card limit`() {
        assertEquals(NOT_UNDERSTOOD, skipped("USD 20.00 spent using ICICI Bank Card XX1234 on 05-Dec-26 on FIGMA. Avl Limit: INR 98,351.00."))
    }
}
