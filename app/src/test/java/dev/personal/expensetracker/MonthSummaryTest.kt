package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.Direction.IN
import dev.personal.expensetracker.sms.Direction.OUT
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

private var nextId = 1L

fun payment(
    paise: Long,
    date: String,
    direction: Direction = OUT,
    merchant: String? = "SHOP",
    category: String? = null,
    isCardBill: Boolean = false,
) = Payment(StoredTransaction(
    id = nextId++, amountPaise = paise, direction = direction, merchant = merchant,
    epochDay = LocalDate.parse(date).toEpochDay(), receivedAt = 0, reference = null,
    sender = "VM-MYBANK-S", fingerprint = "", isCardBill = isCardBill,
), category)

class MonthSummaryTest {
    private val december = Period(YearMonth.of(2026, 12))

    @Test
    fun `counts only the chosen month, including its first and last day`() {
        val all = listOf("2027-01-01", "2026-12-31", "2026-12-01", "2026-11-30").map { payment(10_00, it) }
        assertEquals(20_00L, summarize(all, december).spentPaise)
    }

    @Test
    fun `keeps money in apart from money out`() {
        val summary = summarize(listOf(payment(120_50, "2026-12-02"), payment(500_00, "2026-12-02", IN)), december)
        assertEquals(120_50L, summary.spentPaise)
        assertEquals(500_00L, summary.receivedPaise)
    }

    @Test
    fun `lists transfers both ways without counting them`() {
        val sent = payment(9_000_00, "2026-12-02", category = "Transfers")
        val received = payment(7_000_00, "2026-12-02", IN, category = "Transfers")
        val summary = summarize(listOf(sent, received, payment(10_00, "2026-12-02")), december)
        assertEquals(0L, summary.receivedPaise)
        assertEquals(10_00L, summary.spentPaise)
        assertEquals(3, summary.days.single().payments.size)
    }

    @Test
    fun `groups by day in the order given`() {
        val (a, b, c) = listOf("2026-12-09", "2026-12-09", "2026-12-04").map { payment(1, it) }
        val days = summarize(listOf(a, b, c), december).days
        assertEquals(listOf(listOf(a, b), listOf(c)), days.map { it.payments })
        assertEquals(LocalDate.of(2026, 12, 9).toEpochDay(), days.first().epochDay)
    }
}
