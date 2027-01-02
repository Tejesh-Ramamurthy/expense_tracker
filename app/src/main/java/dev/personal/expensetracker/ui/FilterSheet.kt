package dev.personal.expensetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.Account
import dev.personal.expensetracker.Filter
import dev.personal.expensetracker.TypeFilter
import dev.personal.expensetracker.sms.PaymentType

/** Shows the filter that is on. Tapping it opens the choices. */
@Composable
internal fun FilterButton(filter: Filter, accounts: List<Account>, onFilter: (Filter) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Chip(describe(filter) ?: "All accounts and types", selected = filter.isOn) { open = true }
    if (open) {
        BottomSheet(onClose = { open = false }) { FilterChoices(filter, accounts, onFilter, onDone = it) }
    }
}

/** Null when no filter is on. */
internal fun describe(filter: Filter): String? = listOfNotNull(
    filter.account?.let { if (it == NO_ACCOUNT) "Unknown account" else formatAccount(it) },
    filter.type?.let { if (it.type == null) "Unknown type" else formatPaymentType(it.type) },
).joinToString(" · ").ifEmpty { null }

private val NO_ACCOUNT = Account(null, null)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilterChoices(filter: Filter, accounts: List<Account>, onFilter: (Filter) -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Show", color = AppColors.Text, style = MaterialTheme.typography.titleLarge)
        Label("Account")
        Choices {
            Chip("All accounts", selected = filter.account == null) { onFilter(filter.copy(account = null)) }
            // The one in use stays on offer, even if its last payment was just corrected.
            (accounts + listOfNotNull(filter.account)).distinct().forEach {
                Chip(formatAccount(it), selected = it == filter.account) { onFilter(filter.copy(account = it)) }
            }
        }
        Label("Paid by")
        Choices {
            Chip("All types", selected = filter.type == null) { onFilter(filter.copy(type = null)) }
            (PaymentType.entries + null).forEach {
                Chip(formatPaymentType(it), selected = filter.type == TypeFilter(it)) { onFilter(filter.copy(type = TypeFilter(it))) }
            }
        }
        ActionButton("Done", filled = true, onDone)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Choices(content: @Composable () -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
