package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.HomeState
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.Direction

/** Step 3: a plain list to check against the bank. The month total arrives in step 4. */
@Composable
fun HomeScreen(state: HomeState, build: Int) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    LazyColumn(
        Modifier.fillMaxSize().background(AppColors.Background).padding(horizontal = 20.dp),
        contentPadding = insets,
    ) {
        item {
            Column(Modifier.padding(top = 24.dp, bottom = 32.dp)) {
                DotLabel("Transactions found")
                Spacer(Modifier.height(8.dp))
                Text("${state.transactions.size}", color = AppColors.Text, style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(8.dp))
                Label(if (state.importing) "Reading messages…" else "Build $build")
            }
        }
        if (state.transactions.isEmpty() && !state.importing) {
            item { Empty() }
        }
        items(state.transactions, key = { it.id }) { TransactionRow(it) }
    }
}

@Composable
private fun TransactionRow(transaction: StoredTransaction) {
    val incoming = transaction.direction == Direction.IN
    Column {
        HorizontalDivider(color = AppColors.Border)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    transaction.merchant ?: "Unknown",
                    color = if (transaction.merchant == null) AppColors.TextSecondary else AppColors.Text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Label(formatDay(transaction.epochDay))
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    (if (incoming) "+" else "") + formatRupees(transaction.amountPaise),
                    color = AppColors.Text,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (incoming) Label("In")
            }
        }
    }
}

@Composable
private fun Empty() {
    Box(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, AppColors.Border, MaterialTheme.shapes.medium)
            .padding(20.dp),
    ) {
        Text("No bank messages found yet", color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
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
