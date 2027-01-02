package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.ui.formatPaymentType
import java.time.LocalDate
import java.util.Locale

/** A file Excel opens as it is: one row for each payment, in the order given. */
fun toCsv(payments: List<Payment>): String = buildString {
    append('\uFEFF') // tells Excel the text is Unicode
    row("Date", "Amount", "Money in or out", "Merchant", "Category", "Bank", "Account", "Payment type")
    for (payment in payments) {
        val transaction = payment.transaction
        row(
            LocalDate.ofEpochDay(transaction.epochDay).toString(),
            "%d.%02d".format(Locale.ROOT, transaction.amountPaise / 100, transaction.amountPaise % 100),
            if (transaction.direction == Direction.IN) "In" else "Out",
            text(transaction.merchant ?: UNKNOWN),
            text(payment.category ?: "Uncategorized"),
            text(transaction.knownBank ?: UNKNOWN),
            // With the X's, Excel keeps a leading zero.
            transaction.knownDigits?.let { "XX$it" } ?: UNKNOWN,
            formatPaymentType(transaction.knownType),
        )
    }
}

private const val UNKNOWN = "Unknown"

private fun StringBuilder.row(vararg cells: String) {
    cells.joinTo(this, ",") { cell ->
        if (cell.any { it in ",\"\r\n" }) "\"${cell.replace("\"", "\"\"")}\"" else cell
    }
    append("\r\n")
}

/** Names come from messages anyone can send, so don't let a spreadsheet run one as a formula. */
private fun text(value: String) = if (value.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
