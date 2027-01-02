package dev.personal.expensetracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.Account
import dev.personal.expensetracker.account
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.PaymentType

private enum class Editing { NOTHING, ACCOUNT, TYPE }

/** The account and payment type of one payment. Tap either to correct it. */
@Composable
internal fun SourceEditor(
    transaction: StoredTransaction,
    accounts: List<Account>,
    onFixAccount: (Account?) -> Unit,
    onFixType: (PaymentType?) -> Unit,
) {
    var editing by rememberSaveable(transaction.id) { mutableStateOf(Editing.NOTHING) }
    fun toggle(what: Editing) { editing = if (editing == what) Editing.NOTHING else what }
    Column {
        Detail("Account", formatAccount(transaction.account)) { toggle(Editing.ACCOUNT) }
        if (editing == Editing.ACCOUNT) {
            AccountChoices(
                transaction.account,
                accounts,
                isFixed = transaction.bankFix != null || transaction.accountDigitsFix != null,
                onPick = { onFixAccount(it); editing = Editing.NOTHING },
            )
        }
        Detail("Paid by", formatPaymentType(transaction.knownType)) { toggle(Editing.TYPE) }
        if (editing == Editing.TYPE) {
            val pick = { type: PaymentType? -> onFixType(type); editing = Editing.NOTHING }
            Choices {
                PaymentType.entries.forEach { Chip(formatPaymentType(it), selected = it == transaction.knownType) { pick(it) } }
                if (transaction.paymentTypeFix != null) Chip("Undo my change", selected = false) { pick(null) }
            }
        }
    }
}

@Composable
private fun Detail(name: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Change", role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { Label(name) }
        Label(value, AppColors.Text)
        Label("Edit")
    }
}

@Composable
private fun AccountChoices(current: Account, accounts: List<Account>, isFixed: Boolean, onPick: (Account?) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Choices {
            accounts.filter { it != Account(null, null) }.forEach { Chip(formatAccount(it), selected = it == current) { onPick(it) } }
            if (!adding) Chip("+ Other account", selected = false) { adding = true }
            if (isFixed) Chip("Undo my change", selected = false) { onPick(null) }
        }
        if (adding) {
            var bank by rememberSaveable { mutableStateOf(current.bank.orEmpty()) }
            var digits by rememberSaveable { mutableStateOf(current.digits.orEmpty()) }
            TextEntry(
                bank, "Bank", { bank = it.take(30) },
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            TextEntry(
                digits, "Last 4 digits", { typed -> digits = typed.filter { it in '0'..'9' }.take(4) },
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            val ready = bank.isNotBlank() || digits.isNotEmpty()
            Chip("Save account", selected = ready) {
                if (ready) onPick(Account(bank.trim().ifEmpty { null }, digits.ifEmpty { null }))
            }
        }
    }
}
