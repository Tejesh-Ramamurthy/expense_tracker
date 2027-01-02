package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.PaymentType
import dev.personal.expensetracker.sms.PaymentType.CREDIT_CARD
import dev.personal.expensetracker.sms.PaymentType.UPI
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

fun Payment.from(bank: String?, digits: String?, type: PaymentType? = null) =
    copy(transaction = transaction.copy(bank = bank, accountDigits = digits, paymentType = type))

class FilterTest {
    private val upi = payment(1_00, "2026-12-01").from("HDFC Bank", "1234", UPI)
    private val card = payment(2_00, "2026-12-01").from("HDFC Bank", "9999", CREDIT_CARD)
    private val sbi = payment(4_00, "2026-12-01").from("SBI", "1234", UPI)
    private val unknown = payment(8_00, "2026-12-01")
    private val all = listOf(upi, card, sbi, unknown)

    private fun shown(filter: Filter) = all.filter(filter::matches)

    @Test fun `no filter shows everything`() = assertEquals(all, shown(Filter()))

    @Test fun `an account is its bank and digits together`() =
        assertEquals(listOf(upi), shown(Filter(account = Account("HDFC Bank", "1234"))))

    @Test fun `type, and both at once`() {
        assertEquals(listOf(upi, sbi), shown(Filter(type = TypeFilter(UPI))))
        assertEquals(listOf(sbi), shown(Filter(Account("SBI", "1234"), TypeFilter(UPI))))
    }

    @Test fun `unknown can be picked too`() {
        assertEquals(listOf(unknown), shown(Filter(account = Account(null, null))))
        assertEquals(listOf(unknown), shown(Filter(type = TypeFilter(null))))
    }

    @Test fun `a correction made by hand decides`() {
        val fixed = upi.copy(transaction = upi.transaction.copy(bankFix = "SBI", accountDigitsFix = "", paymentTypeFix = CREDIT_CARD))
        assertEquals(true, Filter(Account("SBI", null), TypeFilter(CREDIT_CARD)).matches(fixed))
        assertEquals(false, Filter(type = TypeFilter(UPI)).matches(fixed))
    }

    @Test fun `accounts are listed by use, with unknown last`() =
        assertEquals(
            listOf(Account("SBI", "1234"), Account("HDFC Bank", "1234"), Account(null, null)),
            accountsIn(listOf(unknown, unknown, unknown, upi, sbi, sbi)),
        )

    @Test fun `the dashboard splits spending by payment type, largest first`() {
        val types = dashboard(all, Period(YearMonth.of(2026, 12)), LocalDate.of(2027, 2, 1)).types
        assertEquals(listOf(null to 8_00L, UPI to 5_00L, CREDIT_CARD to 2_00L), types.map { it.type to it.paise })
        assertEquals(1f, types.map { it.share }.sum(), 0.001f)
    }
}
