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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.expensetracker.Comparison
import dev.personal.expensetracker.Filter
import dev.personal.expensetracker.HomeState
import dev.personal.expensetracker.MerchantTotal
import dev.personal.expensetracker.Settings
import dev.personal.expensetracker.TypeFilter
import dev.personal.expensetracker.data.CategoryIcon
import dev.personal.expensetracker.data.Payment
import kotlin.math.absoluteValue

/** Everything that can be tapped on the dashboard. */
class DashboardActions(
    val onPreviousMonth: () -> Unit = {},
    val onNextMonth: () -> Unit = {},
    val onOpen: (Payment) -> Unit = {},
    val onShowAll: () -> Unit = {},
    /** Null asks for the payments without a category. */
    val onShowCategory: (String?) -> Unit = {},
    val onFilter: (Filter) -> Unit = {},
    val onExport: () -> Unit = {},
    val onMonthStart: (Int) -> Unit = {},
    val onShowSkipped: () -> Unit = {},
)

@Composable
fun DashboardScreen(state: HomeState, build: Int, actions: DashboardActions) {
    val board = state.dashboard
    // Another month starts at the top.
    key(state.summary.period) {
        LazyColumn(
            Modifier.fillMaxSize().background(AppColors.Background).padding(horizontal = 20.dp),
            contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
        ) {
            item { Header(state, actions) }
            item { FilterButton(state.filter, state.accounts, actions.onFilter) }
            if (state.summary.days.isEmpty() && !state.importing) {
                item {
                    Empty(if (state.anyFound) "No payments in ${formatPeriod(state.summary.period)}" else "No bank messages found yet")
                }
            }
            if (board.uncategorized > 0) {
                item { Uncategorized(board.uncategorized, onClick = { actions.onShowCategory(null) }) }
            }
            section("Where it went", board.categories) { Bar(it.name ?: "Uncategorized", it.paise, it.share, it.icon) { actions.onShowCategory(it.name) } }
            section("How you paid", board.types) { total ->
                Bar(formatPaymentType(total.type), total.paise, total.share) {
                    actions.onFilter(state.filter.copy(type = TypeFilter(total.type)))
                }
            }
            section("Top merchants", board.merchants) { MerchantRow(it) }
            section("Biggest expenses", board.biggest) { PaymentRow(it, showDay = true, onClick = { actions.onOpen(it) }) }
            section("Recent", board.recent) { PaymentRow(it, showDay = true, onClick = { actions.onOpen(it) }) }
            if (board.recent.isNotEmpty()) {
                item { Box(Modifier.padding(top = 16.dp)) { ActionButton("See all payments", filled = false, actions.onShowAll) } }
            }
            item { Footer(state.summary.period.startDay, build, actions) }
        }
    }
}

private fun <T> LazyListScope.section(title: String, rows: List<T>, row: @Composable (T) -> Unit) {
    if (rows.isEmpty()) return
    item {
        Text(
            title,
            Modifier.padding(top = 40.dp, bottom = 12.dp).semantics { heading() },
            color = AppColors.Text,
            style = MaterialTheme.typography.titleLarge,
        )
    }
    items(rows) { row(it) }
}

@Composable
private fun Header(state: HomeState, actions: DashboardActions) {
    val summary = state.summary
    Column(Modifier.padding(top = 16.dp, bottom = 16.dp)) {
        MonthBar(state, actions.onPreviousMonth, actions.onNextMonth) { DotLabel(formatPeriod(summary.period)) }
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
                autoSize = TextAutoSize.StepBased(minFontSize = 25.sp, maxFontSize = total.fontSize),
            )
        }
        state.dashboard.comparison?.let { ComparisonText(it) }
        Spacer(Modifier.height(12.dp))
        Label(if (state.importing) "Reading messages…" else "In +${formatRupees(summary.receivedPaise)}")
    }
}

@Composable
private fun ComparisonText(comparison: Comparison) {
    val difference = comparison.differencePaise
    val sameDays = if (comparison.toDate) " by this day" else ""
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            when {
                difference == 0L -> "Same as last month$sameDays"
                else -> "${formatRupees(difference.absoluteValue)} ${if (difference > 0) "more" else "less"} than last month$sameDays"
            },
            color = AppColors.Text,
            style = MaterialTheme.typography.bodySmall,
        )
        Label("Last month, in full ${formatRupees(comparison.lastMonthPaise)}")
    }
}

@Composable
private fun Uncategorized(count: Int, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(shape)
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { DotLabel("$count uncategorized") }
        Label("Sort >", AppColors.Text)
    }
}

@Composable
private fun Bar(name: String, paise: Long, share: Float, icon: CategoryIcon? = null, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Show payments", onClick = onClick).padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) CategoryImage(icon)
            Box(Modifier.weight(1f)) { Label(name, AppColors.Text) }
            Label(formatShare(share))
            Text(formatRupees(paise), color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
        }
        Box(Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.small).background(AppColors.Border)) {
            Box(Modifier.fillMaxWidth(share).fillMaxHeight().clip(MaterialTheme.shapes.small).background(AppColors.Text))
        }
    }
}

@Composable
private fun MerchantRow(total: MerchantTotal) {
    Column {
        HorizontalDivider(color = AppColors.Border)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    total.name,
                    color = AppColors.Text,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Label(countPayments(total.payments))
            }
            Text(formatRupees(total.paise), color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Footer(startDay: Int, build: Int, actions: DashboardActions) {
    Column(Modifier.padding(top = 48.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label("Month starts on the")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Settings.MONTH_STARTS.forEach { day ->
                    Chip(if (day == 1) "1st" else "${day}th", selected = day == startDay) { actions.onMonthStart(day) }
                }
            }
        }
        ActionButton("Export to CSV", filled = false, actions.onExport)
        ActionButton("Skipped messages", filled = false, actions.onShowSkipped)
        Label("Build $build")
    }
}
