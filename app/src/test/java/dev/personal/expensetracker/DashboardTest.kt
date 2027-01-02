package dev.personal.expensetracker

import dev.personal.expensetracker.sms.Direction.IN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DashboardTest {
    private val december = Period(YearMonth.of(2026, 12))
    private val later = LocalDate.of(2027, 3, 1)
    private fun of(vararg payments: dev.personal.expensetracker.data.Payment, on: LocalDate = later, period: Period = december) =
        dashboard(payments.sortedByDescending { it.transaction.epochDay }, period, on)

    @Test
    fun `categories are largest first, with their share, and add up to the total`() {
        val all = arrayOf(
            payment(100_00, "2026-12-02", category = "Food"),
            payment(600_00, "2026-12-03", category = "Travel"),
            payment(200_00, "2026-12-04", category = "Food"),
            payment(100_00, "2026-12-04"),
            payment(900_00, "2026-12-04", category = "Transfers"),
            payment(900_00, "2026-12-04", IN, category = "Food"),
            payment(900_00, "2026-11-04", category = "Food"),
        )
        val categories = of(*all).categories
        assertEquals(listOf("Travel" to 600_00L, "Food" to 300_00L, null to 100_00L), categories.map { it.name to it.paise })
        assertEquals(listOf(0.6f, 0.3f, 0.1f), categories.map { it.share })
        assertEquals(summarize(all.toList(), december).spentPaise, categories.sumOf { it.paise })
    }

    @Test
    fun `top merchants add up every payment to the same merchant`() {
        val merchants = of(
            payment(100_00, "2026-12-02", merchant = "SWIGGY"),
            payment(150_00, "2026-12-03", merchant = "Swiggy Limited"),
            payment(200_00, "2026-12-04", merchant = "CROMA"),
            payment(900_00, "2026-12-04", merchant = null),
            payment(900_00, "2026-12-04", merchant = "FRIEND", category = "Transfers"),
            payment(900_00, "2026-12-04", IN, merchant = "STUDIO"),
        ).merchants
        assertEquals(listOf(MerchantTotal("Swiggy Limited", 2, 250_00), MerchantTotal("CROMA", 1, 200_00)), merchants)
    }

    @Test
    fun `lists the five biggest expenses and the five latest payments`() {
        val payments = (1..9).map { payment(it * 100L, "2026-12-0${10 - it}") }.toTypedArray()
        val board = of(*payments, payment(99_999, "2026-12-01", IN))
        assertEquals(listOf(900L, 800L, 700L, 600L, 500L), board.biggest.map { it.transaction.amountPaise })
        assertEquals(listOf(100L, 200L, 300L, 400L, 500L), board.recent.map { it.transaction.amountPaise })
    }

    @Test
    fun `counts payments without a category, in or out`() =
        assertEquals(2, of(payment(1, "2026-12-02"), payment(1, "2026-12-02", IN), payment(1, "2026-12-02", category = "Food"), payment(1, "2026-11-02")).uncategorized)

    @Test
    fun `a finished month is compared with the whole month before`() {
        val board = of(payment(500_00, "2026-12-20"), payment(200_00, "2026-11-02"), payment(400_00, "2026-11-30"))
        assertEquals(Comparison(600_00, -100_00, toDate = false), board.comparison)
    }

    @Test
    fun `the current month is compared with the same days of the month before`() {
        val payments = arrayOf(payment(500_00, "2026-12-10"), payment(200_00, "2026-11-10"), payment(400_00, "2026-11-11"))
        assertEquals(Comparison(600_00, 300_00, toDate = true), of(*payments, on = LocalDate.of(2026, 12, 10)).comparison)
    }

    @Test
    fun `the last day of a longer month is compared with all of a shorter one`() =
        assertEquals(
            Comparison(400_00, -400_00, toDate = true),
            of(payment(400_00, "2026-11-30"), payment(1, "2026-10-01"), on = LocalDate.of(2026, 12, 31)).comparison,
        )

    @Test
    fun `no comparison when there are no messages from the month before`() =
        assertNull(of(payment(500_00, "2026-12-10")).comparison)

    @Test
    fun `everything follows a month that starts on the 8th`() {
        val board = of(
            payment(100_00, "2027-01-07", category = "Food"),
            payment(200_00, "2026-12-08", category = "Food"),
            payment(50_00, "2026-12-07"),
            period = Period(YearMonth.of(2026, 12), 8),
        )
        assertEquals(300_00L, board.categories.single().paise)
        assertEquals(Comparison(50_00, 250_00, toDate = false), board.comparison)
        assertEquals(2, board.recent.size)
    }
}
