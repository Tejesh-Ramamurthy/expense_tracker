package dev.personal.expensetracker

import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.Direction
import java.time.YearMonth

data class Day(val epochDay: Long, val transactions: List<StoredTransaction>)

data class MonthSummary(
    val month: YearMonth,
    val spentPaise: Long = 0,
    val receivedPaise: Long = 0,
    /** Newest day first. */
    val days: List<Day> = emptyList(),
)

/** [all] must be sorted newest first. */
fun summarize(all: List<StoredTransaction>, month: YearMonth): MonthSummary {
    val dates = month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()
    val inMonth = all.filter { it.epochDay in dates }
    return MonthSummary(
        month = month,
        spentPaise = inMonth.filter { it.direction == Direction.OUT && !it.isCardBill }.sumOf { it.amountPaise },
        receivedPaise = inMonth.filter { it.direction == Direction.IN }.sumOf { it.amountPaise },
        days = inMonth.groupBy { it.epochDay }.map { (day, transactions) -> Day(day, transactions) },
    )
}
