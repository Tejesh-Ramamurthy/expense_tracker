package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.painterResource
import dev.personal.expensetracker.data.CategoryIcon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.Filter
import dev.personal.expensetracker.HomeState
import dev.personal.expensetracker.Listing
import dev.personal.expensetracker.data.Payment

/** Every payment of a month, or only those of one category. */
@Composable
fun PaymentsScreen(
    state: HomeState,
    listing: Listing,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onFilter: (Filter) -> Unit,
    onOpen: (Payment) -> Unit,
) {
    // Another month starts at the top of its list.
    key(state.summary.period) {
        LazyColumn(
            Modifier.fillMaxSize().background(AppColors.Background).padding(horizontal = 20.dp),
            contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
        ) {
            item {
                Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonthBar(state, onPreviousMonth, onNextMonth) { SquareButton("<", "Back", enabled = true, onBack) }
                    Spacer(Modifier.height(8.dp))
                    DotLabel(formatPeriod(state.summary.period))
                    Text(listing.title, color = AppColors.Text, style = MaterialTheme.typography.headlineLarge)
                    Label("${countPayments(listing.days.sumOf { it.payments.size })}, ${formatRupees(listing.spentPaise)} spent")
                    FilterButton(state.filter, state.accounts, onFilter)
                }
            }
            if (listing.days.isEmpty()) item { Empty("No payments here") }
            listing.days.forEach { day ->
                item(key = "day ${day.epochDay}") {
                    Box(Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() }) { Label(formatDay(day.epochDay)) }
                }
                items(day.payments, key = { it.transaction.id }) { PaymentRow(it, onClick = { onOpen(it) }) }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

/** Arrows to other months, with [start] on the other side. */
@Composable
internal fun MonthBar(state: HomeState, onPreviousMonth: () -> Unit, onNextMonth: () -> Unit, start: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { start() }
        SquareButton("←", "Previous month", state.hasPreviousMonth, onPreviousMonth)
        Spacer(Modifier.width(8.dp))
        SquareButton("→", "Next month", state.hasNextMonth, onNextMonth)
    }
}

@Composable
internal fun SquareButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier
            .size(48.dp)
            .clip(shape)
            .border(1.dp, AppColors.Border, shape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = if (enabled) AppColors.Text else AppColors.Border, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun PaymentRow(payment: Payment, showDay: Boolean = false, onClick: () -> Unit) {
    val transaction = payment.transaction
    val quiet = !payment.isCounted
    Column {
        HorizontalDivider(color = AppColors.Border)
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Change category", onClick = onClick).padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryImage(payment.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    transaction.merchant ?: "Unknown",
                    color = if (quiet || transaction.merchant == null) AppColors.TextSecondary else AppColors.Text,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Label((if (showDay) "${formatDay(transaction.epochDay)} · " else "") + statusLabel(payment))
            }
            Text(
                signedAmount(transaction),
                color = if (quiet) AppColors.TextSecondary else AppColors.Text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun CategoryImage(icon: CategoryIcon) {
    Icon(painterResource(icon.drawable), contentDescription = null, Modifier.size(24.dp), tint = AppColors.TextSecondary)
}

@Composable
internal fun Empty(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .background(AppColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, AppColors.Border, MaterialTheme.shapes.medium)
            .padding(20.dp),
    ) {
        Text(text, color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun DotLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).background(AppColors.Accent, CircleShape))
        Label(text)
    }
}

@Composable
internal fun Label(text: String, color: Color = AppColors.TextSecondary) {
    Text(text.uppercase(), color = color, style = MaterialTheme.typography.labelMedium)
}
