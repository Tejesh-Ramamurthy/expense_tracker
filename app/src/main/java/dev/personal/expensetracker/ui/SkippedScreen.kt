package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.personal.expensetracker.data.SkippedMessage
import dev.personal.expensetracker.data.SkippedMessages
import dev.personal.expensetracker.sms.SkipReason
import java.time.Instant
import java.time.ZoneId

/** Bank messages that were not saved, so missed payments can be found. [messages] is null while loading. */
@Composable
fun SkippedScreen(messages: List<SkippedMessage>?, onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().background(AppColors.Background).padding(horizontal = 20.dp),
        contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
    ) {
        item {
            Row(Modifier.padding(top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                SquareButton("<", "Back", enabled = true, onBack)
                Spacer(Modifier.width(16.dp))
                DotLabel("Skipped messages")
            }
        }
        item {
            Text(
                if (messages == null) "Reading messages…"
                else "Messages from the last ${SkippedMessages.DAYS} days that mention money but weren't saved. Press and hold to copy.",
                color = AppColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        val (check, onPurpose) = messages.orEmpty().partition { it.needsLook }
        if (messages != null) {
            section("Check these", check, ifEmpty = "Nothing to check")
            section("Skipped on purpose", onPurpose, ifEmpty = "None")
        }
        item { Box(Modifier.padding(16.dp)) }
    }
}

private fun LazyListScope.section(title: String, messages: List<SkippedMessage>, ifEmpty: String) {
    item { Box(Modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() }) { Label(title, AppColors.Text) } }
    if (messages.isEmpty()) {
        item { Text(ifEmpty, color = AppColors.TextSecondary, style = MaterialTheme.typography.bodyMedium) }
    }
    items(messages) { MessageRow(it) }
}

@Composable
private fun MessageRow(message: SkippedMessage) {
    val day = Instant.ofEpochMilli(message.receivedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    Column {
        HorizontalDivider(color = AppColors.Border)
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { Label(describe(message.reason), AppColors.Text) }
                Label(formatDay(day))
            }
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(message.sender, color = AppColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text(message.body, color = AppColors.Text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun describe(reason: SkipReason): String = when (reason) {
    SkipReason.PHONE_NUMBER_SENDER -> "From a phone number"
    SkipReason.OTP -> "OTP"
    SkipReason.PAYMENT_REQUEST -> "Payment request"
    SkipReason.DUE_REMINDER -> "Reminder"
    SkipReason.FAILED -> "Payment failed"
    SkipReason.OFFER -> "Offer"
    SkipReason.BILL_RECEIPT -> "Receipt for a bill"
    SkipReason.NOT_A_TRANSACTION -> "No payment found"
    SkipReason.NOT_UNDERSTOOD -> "Couldn't read amount"
}
