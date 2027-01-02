package dev.personal.expensetracker

import dev.personal.expensetracker.sms.Direction.IN
import dev.personal.expensetracker.sms.PaymentType.DEBIT_CARD
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTest {
    private fun rows(vararg payments: dev.personal.expensetracker.data.Payment) =
        toCsv(payments.toList()).removePrefix("\uFEFF").split("\r\n")

    private fun merchant(name: String) = rows(payment(1_00, "2026-12-05", merchant = name))[1].removePrefix("2026-12-05,1.00,Out,").substringBefore(",Uncategorized")

    @Test fun `has the columns in order, and one row for each payment`() {
        val card = payment(1_250_50, "2026-12-05", merchant = "CROMA", category = "Shopping").from("HDFC Bank", "0123", DEBIT_CARD)
        assertEquals(
            listOf(
                "Date,Amount,Money in or out,Merchant,Category,Bank,Account,Payment type",
                "2026-12-05,1250.50,Out,CROMA,Shopping,HDFC Bank,XX0123,Debit card",
                "2026-12-01,85000.00,In,Unknown,Uncategorized,Unknown,Unknown,Unknown",
                "",
            ),
            rows(card, payment(85_000_00, "2026-12-01", IN, merchant = null)),
        )
    }

    @Test fun `starts with the mark that makes Excel read it as Unicode`() = assertTrue(toCsv(emptyList()).startsWith("\uFEFF"))

    @Test fun `commas, quotes and line breaks stay inside their cell`() {
        assertEquals("\"A, B\"", merchant("A, B"))
        assertEquals("\"The \"\"Best\"\" Shop\"", merchant("The \"Best\" Shop"))
        assertEquals("\"A\nB\"", merchant("A\nB"))
    }

    @Test fun `a merchant name can't run as a formula`() {
        for (name in listOf("=1+1", "+91 SHOP", "-SHOP", "@SHOP")) assertEquals("'$name", merchant(name))
    }

    @Test fun `small amounts keep both decimals`() = assertTrue(rows(payment(5, "2026-12-05"))[1].startsWith("2026-12-05,0.05,"))
}
