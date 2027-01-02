package dev.personal.expensetracker

import java.time.LocalDate
import java.time.YearMonth

/** One month of spending. With [startDay] 8, December runs from 8 December to 7 January. */
data class Period(val month: YearMonth, val startDay: Int = 1) {
    val start: LocalDate get() = month.atDay(startDay)
    val end: LocalDate get() = month.plusMonths(1).atDay(startDay).minusDays(1)

    operator fun contains(epochDay: Long) = epochDay in start.toEpochDay()..end.toEpochDay()

    fun minusMonths(count: Long) = copy(month = month.minusMonths(count))

    companion object {
        fun containing(date: LocalDate, startDay: Int) = Period(YearMonth.from(date).minusMonths(if (date.dayOfMonth < startDay) 1 else 0), startDay)
    }
}
