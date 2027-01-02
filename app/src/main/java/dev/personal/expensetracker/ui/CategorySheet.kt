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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.painterResource
import dev.personal.expensetracker.Account
import dev.personal.expensetracker.data.Category
import dev.personal.expensetracker.data.CategoryIcon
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
import dev.personal.expensetracker.sms.PaymentType
import kotlinx.coroutines.launch

private const val LONGEST_NAME = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySheet(
    payment: Payment,
    categories: List<Category>,
    accounts: List<Account>,
    onPick: (String) -> Unit,
    onAdd: (String, CategoryIcon?) -> Unit,
    onFixAccount: (Account?) -> Unit,
    onFixType: (PaymentType?) -> Unit,
    onClose: () -> Unit,
) {
    BottomSheet(onClose) { finish ->
        CategoryPicker(
            payment,
            categories,
            accounts,
            onPick = { onPick(it); finish() },
            onAdd = { name, icon -> onAdd(name, icon); finish() },
            onFixAccount,
            onFixType,
        )
    }
}

/** [content] is given a way to slide the sheet closed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BottomSheet(onClose: () -> Unit, content: @Composable (finish: () -> Unit) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val finish: () -> Unit = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } }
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
    ) { content(finish) }
}

/** What the sheet holds. */
@Composable
fun CategoryPicker(
    payment: Payment,
    categories: List<Category>,
    accounts: List<Account>,
    onPick: (String) -> Unit,
    onAdd: (String, CategoryIcon?) -> Unit,
    onFixAccount: (Account?) -> Unit,
    onFixType: (PaymentType?) -> Unit,
) {
    val transaction = payment.transaction
    var adding by rememberSaveable(transaction.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(transaction.merchant ?: "Unknown", color = AppColors.Text, style = MaterialTheme.typography.titleLarge)
                Label(formatDay(transaction.epochDay))
            }
            Text(
                signedAmount(transaction),
                color = AppColors.Text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SourceEditor(transaction, accounts, onFixAccount, onFixType)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { Chip(it.name, selected = it.name == payment.category, it.icon) { onPick(it.name) } }
            if (!adding) Chip("+ New category", selected = false) { adding = true }
        }
        if (adding) NewCategory(onAdd)
        Text(
            when {
                transaction.merchant == null -> "The message didn't name anyone, so a category changes only this payment."
                else -> "A category applies to every payment with ${transaction.merchant}, past and future. Account and type change only this one."
            } + " Transfers aren't counted in your totals.",
            color = AppColors.TextSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun NewCategory(onAdd: (String, CategoryIcon?) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    var icon by rememberSaveable { mutableStateOf<CategoryIcon?>(null) }
    val submit = { if (name.isNotBlank()) onAdd(name, icon) }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextEntry(
            name, "Category name", { name = it.take(LONGEST_NAME) },
            Modifier.focusRequester(focus),
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            onDone = submit,
        )
        Label("Icon")
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CategoryIcon.CHOICES.forEach { IconChoice(it, selected = it == (icon ?: CategoryIcon.LABEL)) { icon = it } }
        }
        Chip("Add", selected = name.isNotBlank(), onClick = submit)
    }
}

@Composable
internal fun TextEntry(
    value: String,
    hint: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onDone: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint }.then(modifier),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text),
        cursorBrush = SolidColor(AppColors.Accent),
        keyboardOptions = keyboard,
        keyboardActions = KeyboardActions(onDone = onDone?.let { done -> { done() } }),
        decorationBox = { field ->
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, AppColors.TextSecondary, MaterialTheme.shapes.small)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(hint, color = AppColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                field()
            }
        },
    )
}

@Composable
private fun IconChoice(icon: CategoryIcon, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier
            .size(48.dp)
            .clip(shape)
            .background(if (selected) AppColors.Text else AppColors.Background)
            .border(1.dp, if (selected) AppColors.Text else AppColors.Border, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon.drawable), icon.label, Modifier.size(20.dp), tint = if (selected) AppColors.Background else AppColors.Text)
    }
}

@Composable
internal fun Chip(text: String, selected: Boolean, icon: CategoryIcon? = null, onClick: () -> Unit) {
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
        val color = if (selected) AppColors.Background else AppColors.Text
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(painterResource(icon.drawable), contentDescription = null, Modifier.size(18.dp), tint = color)
            Text(text.uppercase(), color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
