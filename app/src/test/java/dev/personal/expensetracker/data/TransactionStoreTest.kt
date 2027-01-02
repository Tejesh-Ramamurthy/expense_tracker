package dev.personal.expensetracker.data

import dev.personal.expensetracker.Account
import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import dev.personal.expensetracker.sms.fingerprint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TransactionStoreTest {
    private val store = (RuntimeEnvironment.getApplication() as ExpenseApp).store
    private val noon = LocalDateTime.of(2026, 12, 5, 12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val minute = 60_000L

    private val cafe = IncomingSms("VM-MYBANK-S", "Rs.250.00 debited from A/c XX1234 on 04-12-26 to VPA cafe@ybl. Ref 600000000001", noon)
    private val noReference = IncomingSms("VM-MYBANK-S", "Rs.20 debited from A/c XX1234 at METRO.", noon)

    private fun saved(vararg messages: IncomingSms) = runBlocking {
        messages.forEach { store.save(listOf(it)) }
        store.all.first()
    }

    @Test
    fun `saves what the message says`() {
        val t = saved(cafe).single()
        assertEquals(250_00L, t.amountPaise)
        assertEquals(Direction.OUT, t.direction)
        assertEquals("cafe", t.merchant)
        assertEquals(LocalDate.of(2026, 12, 4).toEpochDay(), t.epochDay)
        assertEquals("600000000001", t.reference)
        assertEquals(noon, t.receivedAt)
    }

    @Test
    fun `ignores messages that are not transactions`() =
        assertEquals(0, saved(IncomingSms("VM-MYBANK-S", "123456 is your OTP for Rs 500 at SHOP.", noon)).size)

    @Test
    fun `the same message twice is saved once`() =
        assertEquals(1, saved(noReference, noReference.copy(sender = "AD-MYBANK-S", receivedAt = noon + 2 * minute)).size)

    @Test
    fun `the same wording later in the day is another payment`() =
        assertEquals(2, saved(noReference, noReference.copy(receivedAt = noon + 300 * minute)).size)

    @Test
    fun `bank and UPI app texting about one payment is saved once`() {
        val fromApp = IncomingSms("VM-PAYAPP-S", "Paid Rs.250 to Cafe from Bank A/c XX1234. UPI Ref 600000000001", noon + minute)
        assertEquals(1, saved(cafe, fromApp).size)
    }

    @Test
    fun `a reversal with the same reference is kept`() {
        val reversal = IncomingSms("VM-MYBANK-S", "Rs.250.00 credited to A/c XX1234 on 05-12-26 as refund. Ref 600000000001", noon + minute)
        assertEquals(setOf(Direction.OUT, Direction.IN), saved(cafe, reversal).map { it.direction }.toSet())
    }

    @Test
    fun `reading a message again corrects what was stored`() = runBlocking {
        val original = saved(cafe).single()
        val dao = store.dao
        dao.update(original.copy(amountPaise = 1, merchant = "wrong"))
        assertEquals(listOf(original), saved(cafe))
    }

    @Test
    fun `newest payment comes first`() {
        val older = cafe.copy(body = cafe.body.replace("04-12", "01-12").replace("0001", "0002"), receivedAt = noon + minute)
        assertEquals(listOf("600000000001", "600000000002"), saved(older, cafe).map { it.reference })
    }

    @Test
    fun `remembers that a payment was a card bill`() {
        val bill = IncomingSms("VM-MYBANK-S", "Rs.9,000 debited from A/c XX1234 on 04-12-26 towards Credit Card payment.", noon)
        assertEquals(listOf(true), saved(bill).map { it.isCardBill })
        runBlocking { store.dao.update(saved(bill).single().copy(isCardBill = false)) }
        assertEquals("corrected when read again", listOf(true), saved(bill).map { it.isCardBill })
    }

    private val hdfcUpi = IncomingSms("VM-HDFCBK-S", "Rs.80.00 debited from a/c **1234 on 04-12-26 to VPA cafe@ybl (UPI Ref No 600000000005)", noon)

    private fun StoredTransaction.source() = listOf(bank, accountDigits, paymentType)

    @Test
    fun `saves the bank, account and payment type`() =
        assertEquals(listOf("HDFC Bank", "1234", PaymentType.UPI), saved(hdfcUpi).single().source())

    @Test
    fun `reading an old message again fills in its bank, account and type, and nothing else`() = runBlocking {
        val complete = saved(hdfcUpi).single()
        store.dao.update(complete.copy(bank = null, accountDigits = null, paymentType = null, category = "Food"))
        assertEquals(listOf(complete.copy(category = "Food")), saved(hdfcUpi))
    }

    @Test
    fun `corrections made by hand survive reading the message again`() = runBlocking {
        val fixed = saved(hdfcUpi).single().copy(bankFix = "My Bank", accountDigitsFix = "9999", paymentTypeFix = PaymentType.OTHER)
        store.dao.update(fixed)
        assertEquals(listOf(fixed), saved(hdfcUpi))
    }

    @Test
    fun `a second message about the payment fills in what the first left out`() {
        val app = IncomingSms("VM-PAYAPP-S", "Paid Rs.80 to Cafe via UPI from your bank. Ref 600000000005", noon - minute)
        assertEquals(listOf("HDFC Bank", "1234", PaymentType.UPI), saved(app, hdfcUpi).single().source())
        assertEquals("and keeps it when both are read again", listOf("HDFC Bank", "1234", PaymentType.UPI), saved(app).single().source())
    }

    @Test
    fun `a saved payment is never deleted, even if its message would now be skipped`() = runBlocking {
        val otp = IncomingSms("VM-MYBANK-S", "123456 is your OTP for Rs 500 at SHOP.", noon)
        val kept = saved(cafe).single().copy(fingerprint = otp.toSmsMessage().fingerprint())
        store.dao.update(kept)
        assertEquals(listOf(kept), saved(otp))
    }

    @Test
    fun `an account and type can be corrected, and put back`() = runBlocking {
        val id = saved(hdfcUpi).single().id
        store.fixAccount(id, Account("SBI", null))
        store.fixType(id, PaymentType.DEBIT_CARD)
        val fixed = saved(hdfcUpi).single()
        assertEquals(listOf("SBI", null, PaymentType.DEBIT_CARD), listOf(fixed.knownBank, fixed.knownDigits, fixed.knownType))

        store.fixAccount(id, null)
        store.fixType(id, null)
        val back = saved(hdfcUpi).single()
        assertEquals(listOf("HDFC Bank", "1234", PaymentType.UPI), listOf(back.knownBank, back.knownDigits, back.knownType))
    }
}
