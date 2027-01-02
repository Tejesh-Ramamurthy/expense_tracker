package dev.personal.expensetracker

import dev.personal.expensetracker.data.CategoryIcon
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import dev.personal.expensetracker.sms.merchantGroup
import dev.personal.expensetracker.sms.merchantKey
import java.time.LocalDate

/** [name] is null for spending without a category. [share] is the part of all spending, from 0 to 1. */
data class CategoryTotal(val name: String?, val icon: CategoryIcon, val paise: Long, val share: Float)

/** [type] is null when the messages didn't say. */
data class TypeTotal(val type: PaymentType?, val paise: Long, val share: Float)

data class MerchantTotal(val name: String, val payments: Int, val paise: Long)

/** [toDate] is true when only the same days of last month are compared, because this month isn't over. */
data class Comparison(val lastMonthPaise: Long, val differencePaise: Long, val toDate: Boolean)

data class Dashboard(
    /** Null when nothing is known about last month. */
    val comparison: Comparison? = null,
    /** Largest first. They add up to the month's spending. */
    val categories: List<CategoryTotal> = emptyList(),
    val types: List<TypeTotal> = emptyList(),
    val merchants: List<MerchantTotal> = emptyList(),
    val biggest: List<Payment> = emptyList(),
    val recent: List<Payment> = emptyList(),
    val uncategorized: Int = 0,
)

/** [all] must be sorted newest first. */
fun dashboard(all: List<Payment>, period: Period, today: LocalDate): Dashboard {
    val inMonth = all.filter { it.transaction.epochDay in period }
    val spending = inMonth.filter { it.isSpending }
    return Dashboard(
        comparison = compare(all, period, today),
        categories = categoryTotals(spending),
        types = typeTotals(spending),
        merchants = merchantTotals(spending).take(MOST_ROWS),
        biggest = spending.sortedByDescending { it.transaction.amountPaise }.take(MOST_ROWS),
        recent = inMonth.take(MOST_ROWS),
        uncategorized = inMonth.count { it.category == null },
    )
}

private const val MOST_ROWS = 5

private val Payment.isSpending get() = isCounted && transaction.direction == Direction.OUT

private fun List<Payment>.total() = sumOf { it.transaction.amountPaise }

private fun categoryTotals(spending: List<Payment>): List<CategoryTotal> {
    val all = spending.total()
    return spending.groupBy { it.category }
        .map { (name, payments) -> CategoryTotal(name, payments.first().icon, payments.total(), payments.total().toFloat() / all) }
        .sortedByDescending { it.paise }
}

private fun typeTotals(spending: List<Payment>): List<TypeTotal> {
    val all = spending.total()
    return spending.groupBy { it.transaction.knownType }
        .map { (type, payments) -> TypeTotal(type, payments.total(), payments.total().toFloat() / all) }
        .sortedByDescending { it.paise }
}

private fun merchantTotals(spending: List<Payment>): List<MerchantTotal> =
    spending.filter { it.transaction.merchant != null }
        .groupBy { payment -> payment.transaction.merchant!!.let { merchantKey(it)?.let(::merchantGroup) ?: it } }
        .map { (_, payments) -> MerchantTotal(payments.first().transaction.merchant!!, payments.size, payments.total()) }
        .sortedByDescending { it.paise }

private fun compare(all: List<Payment>, period: Period, today: LocalDate): Comparison? {
    val last = period.minusMonths(1)
    if (all.none { it.transaction.epochDay <= last.end.toEpochDay() }) return null
    val spending = all.filter { it.isSpending }
    val lastMonth = spending.filter { it.transaction.epochDay in last }
    val thisMonth = spending.filter { it.transaction.epochDay in period }.total()

    val daysIn = today.toEpochDay() - period.start.toEpochDay()
    val toDate = today.toEpochDay() in period
    val comparable = if (toDate) lastMonth.filter { it.transaction.epochDay <= last.start.toEpochDay() + daysIn } else lastMonth
    return Comparison(lastMonth.total(), thisMonth - comparable.total(), toDate)
}
