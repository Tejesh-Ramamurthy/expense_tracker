package dev.personal.expensetracker.sms

import dev.personal.expensetracker.sms.Direction.IN
import dev.personal.expensetracker.sms.Direction.OUT
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Messages that are real money moving, in the wording styles Indian banks use. */
class TransactionsTest {
    private fun check(body: String, paise: Long, direction: Direction, merchant: String?, reference: String? = null) =
        assertEquals(Transaction(paise, direction, merchant, LocalDate.of(2026, 12, 5), reference), found(body))

    // UPI out

    @Test fun `upi sent, one fact per line`() = check(
        "Sent Rs.250.00\nFrom HDFC Bank A/C *1234\nTo SWIGGY\nOn 05/12/26\nRef 600000000001\nNot You?\nCall 18000000000/SMS BLOCK UPI to 7300000000",
        250_00, OUT, "SWIGGY", "600000000001",
    )

    @Test fun `upi debit to a VPA`() = check(
        "HDFC Bank: Rs 80.00 debited from a/c **1234 on 05-12-26 to VPA chaipoint@ybl (UPI Ref No 600000000002). Not you? Call on 18000000000 to report",
        80_00, OUT, "chaipoint", "600000000002",
    )

    @Test fun `upi debit with no currency symbol`() = check(
        "Dear UPI user A/C X1234 debited by 120.5 on date 05Dec26 trf to GREEN GROCERS Refno 600000000003. If not u? call 1800000000. -SBI",
        120_50, OUT, "GREEN GROCERS", "600000000003",
    )

    @Test fun `upi debit naming the other side as credited`() = check(
        "ICICI Bank Acct XX123 debited for Rs 340.00 on 05-Dec-26; METRO RAIL credited. UPI:600000000004. Call 18000000000 for dispute. SMS BLOCK 123 to 9200000000.",
        340_00, OUT, "METRO RAIL", "600000000004",
    )

    @Test fun `upi debit with slash separated details`() = check(
        "INR 99.00 debited\nA/c no. XX1234\n05-12-26, 14:20:33\nUPI/P2M/600000000005/BLUE CAFE\nNot you? SMS BLOCKUPI Cust ID to 919900000000\nAxis Bank",
        99_00, OUT, "BLUE CAFE", "600000000005",
    )

    @Test fun `upi sent in one line`() = check(
        "Sent Rs.45.00 from Kotak Bank AC X1234 to teastall@okaxis on 05-12-26.UPI Ref 600000000006. Not you, https://example.com/fraud",
        45_00, OUT, "teastall", "600000000006",
    )

    @Test fun `short Dr and Cr wording`() = check(
        "Rs.610.00 Dr. from A/C XXXXXX1234 and Cr. to bookshop@upi. Ref:600000000007. AvlBal:Rs9000.50(2026:12:05 14:20:33). Not you? Call 18000000000-BOB",
        610_00, OUT, "bookshop", "600000000007",
    )

    @Test fun `wallet payment`() = check(
        "Paid Rs.150 to City Pharmacy from Paytm Wallet. Txn ID 600000000008.",
        150_00, OUT, "City Pharmacy", "600000000008",
    )

    // Cards and cash

    @Test fun `card spend with time stuck to the date`() = check(
        "Spent Rs.1299 On HDFC Bank Card 1234 At AMAZON PAY On 2026-12-05:14:20:33.Not You? To Block+Reissue Call 18000000000/SMS BLOCK CC 1234 to 7300000000",
        1299_00, OUT, "AMAZON PAY",
    )

    @Test fun `card spend on a date on a merchant`() = check(
        "INR 1,649.00 spent using ICICI Bank Card XX1234 on 05-Dec-26 on NETFLIX. Avl Limit: INR 98,351.00. If not you, call 1800000000/SMS BLOCK 1234 to 9200000000.",
        1649_00, OUT, "NETFLIX",
    )

    @Test fun `card spend with merchant on its own line`() = check(
        "Spent INR 560\nAxis Bank Card no. XX1234\n05-12-26 14:20:33 IST\nBIG BAZAAR\nAvl Limit: INR 48210.75\nNot you? SMS BLOCK 1234 to 919900000000",
        560_00, OUT, "BIG BAZAAR",
    )

    @Test fun `card spend with lakh style commas`() = check(
        "Rs.1,25,499.00 spent on your SBI Credit Card ending 1234 at HOME CENTRE on 05/12/26. Trxn. not done by you? Report at https://example.com",
        125499_00, OUT, "HOME CENTRE",
    )

    @Test fun `merchant with a dot in its name`() = check(
        "Rs.799 spent on HDFC Bank Card x1234 at BOOKING.COM on 05-12-26. Avl Lmt: Rs.20,000",
        799_00, OUT, "BOOKING.COM",
    )

    @Test fun `merchant with an ampersand and apostrophe`() = check(
        "Rs.430 spent on your Card ending 1234 at M/S TOM & JERRY'S on 05/12/26.",
        430_00, OUT, "TOM & JERRY'S",
    )

    @Test fun `cash from an ATM`() = check(
        "Rs.5000 withdrawn from HDFC Bank Card x1234 at MG ROAD BRANCH on 2026-12-05:10:11:12. Avl bal Rs.12,000.00. Not you? Call 18000000000",
        5000_00, OUT, "ATM withdrawal",
    )

    // Standing payments

    @Test fun `auto debit with an info field`() = check(
        "UPDATE: INR 2,100.00 debited from HDFC Bank XX1234 on 05-DEC-26. Info: ACH D- LIFE INSURANCE CO-00000001. Avl bal:INR 54,000.00",
        2100_00, OUT, "LIFE INSURANCE CO",
    )

    @Test fun `an EMI that was due and has been debited is a payment`() = check(
        "Your EMI of Rs 7,500.00 due on 05/12/2026 for Loan XX9876 has been debited from your A/c XX1234.",
        7500_00, OUT, null,
    )

    @Test fun `debit that names nobody`() = check(
        "An amount of INR 275.00 has been DEBITED to your account XXX123 on 05/12/2026. Total Avail.bal INR 5,000.00. - Canara Bank",
        275_00, OUT, null,
    )

    @Test fun `an OTP warning at the end does not hide a payment`() = check(
        "Rs.300.00 debited from A/c XX1234 on 05-12-26 to VPA florist@ybl. Never share your OTP or PIN with anyone.",
        300_00, OUT, "florist",
    )

    @Test fun `a sales line at the end does not hide a payment`() = check(
        "Rs.9,000 spent on your Card XX1234 at CROMA on 05/12/26. Convert to EMI, apply now. T&C apply.",
        9000_00, OUT, "CROMA",
    )

    // Money in

    @Test fun `upi received`() = check(
        "Received Rs.500.00 in your Kotak Bank AC X1234 from asha.demo@okicici on 05-12-26.UPI Ref:600000000009.",
        500_00, IN, "asha.demo", "600000000009",
    )

    @Test fun `upi credit from a linked VPA`() = check(
        "HDFC Bank: Rs. 75.00 credited to a/c XXXXXX1234 on 05-12-26 by a/c linked to VPA demo.friend@oksbi (UPI Ref No 600000000010).",
        75_00, IN, "demo.friend", "600000000010",
    )

    @Test fun `bank credit by transfer`() = check(
        "Dear SBI User, your A/c X1234-credited by Rs.1500 on 05Dec26 transfer from DEMO PERSON Ref No 600000000011 -SBI",
        1500_00, IN, "DEMO PERSON", "600000000011",
    )

    @Test fun `salary by NEFT`() = check(
        "Update! INR 85,000.00 deposited in HDFC Bank A/c XX1234 on 05-DEC-26 for NEFT Cr-ABCD0000001-DEMO STUDIO PVT LTD-DEC SALARY. Avl bal INR 1,02,000.00. Cheque deposits in A/C are subject to clearing",
        85000_00, IN, "DEMO STUDIO PVT LTD",
    )

    @Test fun `refund to a card is money in`() = check(
        "Refund of Rs.899.00 from MYNTRA has been credited to your Credit Card ending 1234 on 05/12/26.",
        899_00, IN, "MYNTRA",
    )

    @Test fun `reversal of a failed payment is money in`() = check(
        "Rs.200.00 debited on 05-12-26 for your failed UPI transaction has been reversed to your A/c XX1234. Ref 600000000012",
        200_00, IN, null, "600000000012",
    )
}
