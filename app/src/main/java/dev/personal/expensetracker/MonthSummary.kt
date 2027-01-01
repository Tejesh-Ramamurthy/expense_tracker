package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.Direction
import java.time.YearMonth

data class Day(val epochDay: Long, val payments: List<Payment>)

data class MonthSummary(
    val month: YearMonth,
    val spentPaise: Long = 0,
    val receivedPaise: Long = 0,
    /** Newest day first. */
    val days: List<Day> = emptyList(),
)

/** [all] must be sorted newest first. */
fun summarize(all: List<Payment>, month: YearMonth): MonthSummary {
    val dates = month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()
    val inMonth = all.filter { it.transaction.epochDay in dates }
    fun total(direction: Direction) =
        inMonth.filter { it.isCounted && it.transaction.direction == direction }.sumOf { it.transaction.amountPaise }
    return MonthSummary(
        month = month,
        spentPaise = total(Direction.OUT),
        receivedPaise = total(Direction.IN),
        days = inMonth.groupBy { it.transaction.epochDay }.map { (day, payments) -> Day(day, payments) },
    )
}
