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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.sp
import dev.personal.expensetracker.HomeState
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.sms.Direction

@Composable
fun HomeScreen(state: HomeState, build: Int, onPreviousMonth: () -> Unit, onNextMonth: () -> Unit, onOpen: (Payment) -> Unit) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val summary = state.summary
    // A new month starts at the top of its list.
    key(summary.month) {
        LazyColumn(
            Modifier.fillMaxSize().background(AppColors.Background).padding(horizontal = 20.dp),
            contentPadding = insets,
        ) {
            item { Header(state, onPreviousMonth, onNextMonth) }
            if (summary.days.isEmpty() && !state.importing) {
                item {
                    Empty(if (state.anyFound) "No payments in ${formatMonth(summary.month)}" else "No bank messages found yet")
                }
            }
            summary.days.forEach { day ->
                item(key = "day ${day.epochDay}") {
                    Box(Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() }) { Label(formatDay(day.epochDay)) }
                }
                items(day.payments, key = { it.transaction.id }) { PaymentRow(it, onClick = { onOpen(it) }) }
            }
            item { Box(Modifier.padding(vertical = 32.dp)) { Label("Build $build") } }
        }
    }
}

@Composable
private fun Header(state: HomeState, onPreviousMonth: () -> Unit, onNextMonth: () -> Unit) {
    val summary = state.summary
    Column(Modifier.padding(top = 16.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { DotLabel(formatMonth(summary.month)) }
            MonthButton("<", "Previous month", state.hasPreviousMonth, onPreviousMonth)
            Spacer(Modifier.width(8.dp))
            MonthButton(">", "Next month", state.hasNextMonth, onNextMonth)
        }
        Spacer(Modifier.height(24.dp))
        Label("Spent")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "₹",
                Modifier.alignByBaseline(),
                color = AppColors.TextSecondary,
                style = MaterialTheme.typography.headlineMedium,
            )
            val total = MaterialTheme.typography.displayLarge
            BasicText(
                formatRupees(summary.spentPaise).drop(1),
                Modifier.alignByBaseline(),
                style = total.copy(color = AppColors.Text),
                maxLines = 1,
                // Large totals shrink to stay on one line.
                autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = total.fontSize),
            )
        }
        Spacer(Modifier.height(8.dp))
        Label(if (state.importing) "Reading messages…" else "In +${formatRupees(summary.receivedPaise)}")
    }
}

@Composable
private fun MonthButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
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
private fun PaymentRow(payment: Payment, onClick: () -> Unit) {
    val transaction = payment.transaction
    val incoming = transaction.direction == Direction.IN
    val quiet = !payment.isCounted
    Column {
        HorizontalDivider(color = AppColors.Border)
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Change category", onClick = onClick).padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    transaction.merchant ?: "Unknown",
                    color = if (quiet || transaction.merchant == null) AppColors.TextSecondary else AppColors.Text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Label(
                    when {
                        payment.isCounted -> payment.category ?: "Uncategorized"
                        transaction.isCardBill -> "Card bill, not counted"
                        else -> "${payment.category}, not counted"
                    },
                )
            }
            Text(
                (if (incoming) "+" else "") + formatRupees(transaction.amountPaise),
                color = if (quiet) AppColors.TextSecondary else AppColors.Text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun Empty(text: String) {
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
internal fun Label(text: String) {
    Text(text.uppercase(), color = AppColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
}
