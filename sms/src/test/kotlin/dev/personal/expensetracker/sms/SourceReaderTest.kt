package dev.personal.expensetracker.sms

import dev.personal.expensetracker.sms.PaymentType.CREDIT_CARD
import dev.personal.expensetracker.sms.PaymentType.DEBIT_CARD
import dev.personal.expensetracker.sms.PaymentType.OTHER
import dev.personal.expensetracker.sms.PaymentType.UPI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceReaderTest {
    private fun source(body: String, sender: String = "VM-MYSHOP-S"): PaymentSource {
        val sms = sms(body, sender)
        return SourceReader.read(sms, (SmsReader.read(sms) as? SmsResult.Found)?.transaction?.direction ?: Direction.OUT)
    }

    private fun check(sender: String, body: String, bank: String?, digits: String?, type: PaymentType?) =
        assertEquals(body, PaymentSource(bank, digits, type), source(body, sender))

    @Test fun `UPI payments`() {
        check("VM-HDFCBK-S", "Sent Rs.250.00\nFrom HDFC Bank A/C *1234\nTo SWIGGY\nOn 05/12/26\nRef 600000000001\nNot You?\nCall 18000000000/SMS BLOCK UPI to 7300000000", "HDFC Bank", "1234", UPI)
        check("AD-SBIUPI-S", "Dear UPI user A/C X1234 debited by 120.5 on date 05Dec26 trf to GREEN GROCERS Refno 600000000003. If not u? call 1800000000. -SBI", "SBI", "1234", UPI)
        check("JD-ICICIT-S", "ICICI Bank Acct XX123 debited for Rs 340.00 on 05-Dec-26; METRO RAIL credited. UPI:600000000004. Call 18000000000 for dispute.", "ICICI Bank", "123", UPI)
        check("VM-AXISBK-S", "INR 99.00 debited\nA/c no. XX1234\n05-12-26, 14:20:33\nUPI/P2M/600000000005/BLUE CAFE\nNot you? SMS BLOCKUPI Cust ID to 919900000000\nAxis Bank", "Axis Bank", "1234", UPI)
        check("VM-KOTAKB-S", "Received Rs.500.00 in your Kotak Bank AC X1234 from asha.demo@okicici on 05-12-26.UPI Ref:600000000009.", "Kotak Bank", "1234", UPI)
    }

    @Test fun `credit cards`() {
        check("VM-SBICRD-S", "Rs.499.00 spent on your SBI Credit Card ending 1234 at NETFLIX on 05/12/26.", "SBI", "1234", CREDIT_CARD)
        check("VM-HDFCBK-S", "Spent Rs.1299 On HDFC Bank Card 1234 At AMAZON PAY On 2026-12-05:14:20:33.Not You? To Block+Reissue Call 18000000000/SMS BLOCK CC 1234 to 7300000000", "HDFC Bank", "1234", CREDIT_CARD)
        check("VM-ICICIB-S", "INR 1,649.00 spent using ICICI Bank Card XX1234 on 05-Dec-26 on NETFLIX. Avl Limit: INR 98,351.00.", "ICICI Bank", "1234", CREDIT_CARD)
        check("VM-AXISBK-S", "Spent INR 560\nAxis Bank Card no. XX1234\n05-12-26 14:20:33 IST\nBIG BAZAAR\nAvl Limit: INR 48210.75", "Axis Bank", "1234", CREDIT_CARD)
        check("VM-HDFCBK-S", "Refund of Rs.899.00 from MYNTRA has been credited to your Credit Card ending 1234 on 05/12/26.", "HDFC Bank", "1234", CREDIT_CARD)
    }

    @Test fun `debit cards and cash machines`() {
        check("VM-CANBNK-S", "Rs.799 spent on your Debit Card XX1234 at CROMA on 05-12-26.", "Canara Bank", "1234", DEBIT_CARD)
        check("VM-HDFCBK-S", "Rs.5000 withdrawn from HDFC Bank Card x1234 at MG ROAD on 2026-12-05:10:11:12. Avl bal Rs.12,000.00.", "HDFC Bank", "1234", DEBIT_CARD)
        check("VM-HDFCBK-S", "Rs.60 spent on HDFC Bank Card x1234 at SHOP. Not you? SMS BLOCK DC 1234 to 7300000000", "HDFC Bank", "1234", DEBIT_CARD)
    }

    @Test fun `bank transfers and auto-debits`() {
        check("VM-HDFCBK-S", "INR 2,100.00 debited from HDFC Bank XX1234 on 05-DEC-26. Info: ACH D- LIFE INSURANCE CO-00000001. Avl bal:INR 54,000.00", "HDFC Bank", "1234", OTHER)
        check("VM-HDFCBK-S", "INR 85,000.00 deposited in HDFC Bank A/c XX1234 on 05-DEC-26 for NEFT Cr-ABCD0000001-DEMO STUDIO PVT LTD-DEC SALARY.", "HDFC Bank", "1234", OTHER)
        check("VM-KOTAKB-S", "Your EMI of Rs 7,500.00 due on 05/12/2026 for Loan XX9876 has been debited from your A/c XX1234.", "Kotak Bank", "1234", OTHER)
        check("VM-PAYTMB-S", "Paid Rs.150 to City Pharmacy from Paytm Wallet. Txn ID 600000000008.", "Paytm", null, OTHER)
    }

    @Test fun `stays unknown when the message doesn't say`() {
        check("VM-CANBNK-S", "An amount of INR 275.00 has been DEBITED to your account XXX123 on 05/12/2026. Total Avail.bal INR 5,000.00.", "Canara Bank", "123", null)
        check("VM-MYBANK-S", "Rs.430 spent on your Card ending 1234 at SHOP on 05/12/26.", null, "1234", null)
        check("VM-MYBANK-S", "Rs 60 debited from your account.", null, null, null)
    }

    @Test fun `a bank transfer that mentions UPI safety tips elsewhere is judged by the payment`() =
        assertEquals(OTHER, source("Rs 900 debited from A/c XX1234 by NEFT. Never share your UPI PIN with anyone.").type)

    @Test fun `paying a card bill is not a credit card purchase`() {
        assertNull(source("Rs.12,450.00 debited from A/c XX1234 on 05-12-26 towards Credit Card payment.").type)
        assertEquals(UPI, source("Rs 4,300 sent from A/c XX1234 to HDFC Credit Card XX9876 via UPI.").type)
        assertEquals("1234", source("Rs 4,300 paid from A/c XX1234 to HDFC Credit Card XX9876.").accountDigits)
    }

    @Test fun `picks your account, not the other person's`() {
        assertEquals("1234", source("INR 700.00 debited from A/c no. XX1234 and credited to A/c XX9876 via IMPS.").accountDigits)
        assertEquals("1234", source("A/c XX9876 has sent Rs 500 which is credited to your A/c XX1234.").accountDigits)
    }

    @Test fun `account numbers in any style, last four digits at most`() {
        for (text in listOf("A/c XXXXXXXX1234", "a/c **1234", "Acct XX1234", "A/C X1234", "account no. 1234", "a/c ending with 1234", "A/c ...1234", "account 12345671234"))
            assertEquals(text, "1234", source("Rs 60 debited from $text on 05-12-26.").accountDigits)
    }

    @Test fun `a date is not an account number`() =
        assertNull(source("Rs 60 debited from your account 05-12-26.").accountDigits)

    @Test fun `a payment app message names the bank in its text`() {
        assertEquals("HDFC Bank", source("Paid Rs.250 to Cafe from HDFC Bank A/c XX1234. UPI Ref 600000000001", "VM-PAYAPP-S").bank)
        assertEquals("the other side's bank is not yours", null, source("Rs 60 debited from A/c XX1234 to VPA demo@hdfcbank.", "VM-PAYAPP-S").bank)
    }

    @Test fun `a bank's sender name wins over a bank named in the text`() =
        assertEquals("ICICI Bank", source("Rs 60 credited to A/c XX123 from HDFC Bank account of DEMO.", "VM-ICICIB-S").bank)

    @Test(timeout = 20_000) fun `cut off messages never crash`() {
        val body = "Rs.5000 withdrawn from HDFC Bank Card x1234 at MG ROAD on 2026-12-05:10:11:12. Avl bal Rs.12,000.00. UPI/NEFT a/c **"
        for (i in 0..body.length) { source(body.take(i)); source(body.drop(i)) }
        source("your a/c XX ".repeat(500))
    }
}
