package dev.personal.expensetracker.ui

import java.time.LocalDate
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

private val day = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(day)
