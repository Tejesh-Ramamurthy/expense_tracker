package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.data.Payment
import kotlinx.coroutines.launch

private const val LONGEST_NAME = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySheet(
    payment: Payment,
    categories: List<String>,
    onPick: (String) -> Unit,
    onAdd: (String) -> Unit,
    onClose: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun finish() {
        scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        containerColor = AppColors.Surface,
        contentColor = AppColors.Text,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(Modifier.padding(vertical = 12.dp).size(width = 32.dp, height = 2.dp).background(AppColors.TextSecondary))
        },
    ) {
        CategoryPicker(
            payment,
            categories,
            onPick = { onPick(it); finish() },
            onAdd = { onAdd(it); finish() },
        )
    }
}

/** What the sheet holds. */
@Composable
fun CategoryPicker(payment: Payment, categories: List<String>, onPick: (String) -> Unit, onAdd: (String) -> Unit) {
    val transaction = payment.transaction
    var adding by rememberSaveable(transaction.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(transaction.merchant ?: "Unknown", color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
                Label(formatDay(transaction.epochDay))
            }
            Text(
                signedAmount(transaction),
                color = AppColors.Text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Detail("Account", formatAccount(transaction))
            Detail("Paid by", formatPaymentType(transaction.paymentTypeFix ?: transaction.paymentType))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { name -> Chip(name, selected = name == payment.category) { onPick(name) } }
            if (!adding) Chip("+ New category", selected = false) { adding = true }
        }
        if (adding) NewCategory(onAdd)
        Text(
            when {
                transaction.merchant == null -> "The message didn't name anyone, so this changes only this payment."
                else -> "Applies to every payment with ${transaction.merchant}, past and future."
            } + " Transfers aren't counted in your totals.",
            color = AppColors.TextSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Detail(name: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.weight(1f)) { Label(name) }
        Label(value, AppColors.Text)
    }
}

@Composable
private fun NewCategory(onAdd: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val submit = { if (name.isNotBlank()) onAdd(name) }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = name,
            onValueChange = { name = it.take(LONGEST_NAME) },
            modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "New category name" },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text),
            cursorBrush = SolidColor(AppColors.Accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            decorationBox = { field ->
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, AppColors.TextSecondary, MaterialTheme.shapes.small)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) Text("Name", color = AppColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    field()
                }
            },
        )
        Chip("Add", selected = name.isNotBlank(), onClick = submit)
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) AppColors.Text else AppColors.Background)
            .border(1.dp, if (selected) AppColors.Text else AppColors.Border, shape)
            .selectable(selected, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            color = if (selected) AppColors.Background else AppColors.Text,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
