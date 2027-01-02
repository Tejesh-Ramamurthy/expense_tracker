package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.Direction

data class Day(val epochDay: Long, val payments: List<Payment>)

data class MonthSummary(
    val period: Period,
    val spentPaise: Long = 0,
    val receivedPaise: Long = 0,
    /** Newest day first. */
    val days: List<Day> = emptyList(),
)

/** [all] must be sorted newest first. */
fun summarize(all: List<Payment>, period: Period): MonthSummary {
    val inMonth = all.filter { it.transaction.epochDay in period }
    fun total(direction: Direction) =
        inMonth.filter { it.isCounted && it.transaction.direction == direction }.sumOf { it.transaction.amountPaise }
    return MonthSummary(
        period = period,
        spentPaise = total(Direction.OUT),
        receivedPaise = total(Direction.IN),
        days = inMonth.groupBy { it.transaction.epochDay }.map { (day, payments) -> Day(day, payments) },
    )
}
