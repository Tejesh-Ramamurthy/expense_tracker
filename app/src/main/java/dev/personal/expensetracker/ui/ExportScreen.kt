package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.Filter
import dev.personal.expensetracker.Period
import dev.personal.expensetracker.data.Payment
import java.time.LocalDate

private enum class Range { MONTH, ALL, CUSTOM }

private const val MILLIS_PER_DAY = 86_400_000L

/** Picks the dates to export. [payments] already follow the [filter]. */
@Composable
fun ExportScreen(
    payments: List<Payment>,
    filter: Filter,
    period: Period,
    onBack: () -> Unit,
    onSave: (fileName: String, rows: List<Payment>) -> Unit,
) {
    var range by rememberSaveable { mutableStateOf(Range.MONTH) }
    var from by rememberSaveable { mutableLongStateOf(period.start.toEpochDay()) }
    var to by rememberSaveable { mutableLongStateOf(period.end.toEpochDay()) }
    val dates = when (range) {
        Range.ALL -> null
        Range.MONTH -> period.start.toEpochDay()..period.end.toEpochDay()
        Range.CUSTOM -> from..to
    }
    val rows = if (dates == null) payments else payments.filter { it.transaction.epochDay in dates }
    val fileName =
        if (dates == null) "expenses-all.csv" else "expenses-${LocalDate.ofEpochDay(dates.first)}-to-${LocalDate.ofEpochDay(dates.last)}.csv"

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SquareButton("<", "Back", enabled = true, onBack)
        Text("Export", color = AppColors.Text, style = MaterialTheme.typography.headlineLarge)
        Label("Dates")
        Choices {
            Chip(formatPeriod(period), selected = range == Range.MONTH) { range = Range.MONTH }
            Chip("All time", selected = range == Range.ALL) { range = Range.ALL }
            Chip("Custom", selected = range == Range.CUSTOM) { range = Range.CUSTOM }
        }
        if (range == Range.CUSTOM) {
            DateRow("From", from) { from = it; to = maxOf(to, it) }
            DateRow("To", to) { to = it; from = minOf(from, it) }
        }
        Label("Filter")
        Text(describe(filter) ?: "All accounts and types", color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
        ActionButton(if (rows.isEmpty()) "No payments to save" else "Save ${countPayments(rows.size)}", filled = rows.isNotEmpty()) {
            if (rows.isNotEmpty()) onSave(fileName, rows)
        }
        Text(
            "Makes a CSV file, which opens in Excel. Transfers and card bills are included, marked Transfers, so leave them out " +
                "when you compare with your totals. The file isn't locked: anyone who can open it can read it.",
            color = AppColors.TextSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRow(name: String, epochDay: Long, onPick: (Long) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Chip("$name ${formatDate(epochDay)}", selected = false) { open = true }
    }
    if (open) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = epochDay * MILLIS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                Chip("OK", selected = true) {
                    picker.selectedDateMillis?.let { onPick(Math.floorDiv(it, MILLIS_PER_DAY)) }
                    open = false
                }
            },
            dismissButton = { Chip("Cancel", selected = false) { open = false } },
        ) { DatePicker(picker, showModeToggle = false) }
    }
}
