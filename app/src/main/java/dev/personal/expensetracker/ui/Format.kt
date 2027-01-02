package dev.personal.expensetracker.ui

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 12549950 becomes ₹1,25,499.50. */
fun formatRupees(paise: Long): String {
    val rupees = (paise / 100).toString()
    val lastThree = rupees.takeLast(3)
    val pairs = rupees.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    val fraction = if (paise % 100 == 0L) "" else ".%02d".format(Locale.ROOT, paise % 100)
    return "₹" + (if (pairs.isEmpty()) lastThree else "$pairs,$lastThree") + fraction
}

private val day = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private val month = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

fun formatMonth(value: YearMonth): String = value.format(month)

fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(day)

/** Money in gets a plus sign. */
fun signedAmount(transaction: StoredTransaction): String =
    (if (transaction.direction == Direction.IN) "+" else "") + formatRupees(transaction.amountPaise)

/** The category, and whether the payment is left out of the totals. */
fun statusLabel(payment: Payment): String = when {
    payment.isCounted -> payment.category ?: "Uncategorized"
    payment.transaction.isCardBill -> "Card bill, not counted"
    else -> "${payment.category}, not counted"
}

/** The bank and last digits, with corrections made by hand first. */
fun formatAccount(transaction: StoredTransaction): String =
    listOfNotNull(transaction.bankFix ?: transaction.bank, transaction.accountDigitsFix ?: transaction.accountDigits)
        .joinToString(" ")
        .ifEmpty { "Unknown" }

fun formatPaymentType(type: PaymentType?): String = when (type) {
    PaymentType.UPI -> "UPI"
    PaymentType.DEBIT_CARD -> "Debit card"
    PaymentType.CREDIT_CARD -> "Credit card"
    PaymentType.OTHER -> "Other"
    null -> "Unknown"
}
