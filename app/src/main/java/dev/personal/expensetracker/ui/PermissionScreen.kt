package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val UNBLOCK_STEPS = listOf(
    "Open app info with the button below.",
    "Tap the three dots at the top right, then \"Allow restricted settings\". If you don't see it, skip this step.",
    "Tap Permissions, then SMS, then Allow.",
    "Come back here.",
)

/** Shown until the app may read SMS. [blocked] is true once Android has turned the request down. */
@Composable
fun PermissionScreen(blocked: Boolean, onAllow: () -> Unit, onOpenAppInfo: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        DotLabel("SMS access")
        if (blocked) {
            Body("Android blocked SMS access. This is normal for apps installed outside the Play Store. To allow it:")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UNBLOCK_STEPS.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${index + 1}", color = AppColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        Body(step)
                    }
                }
            }
            ActionButton("Open app info", filled = true, onOpenAppInfo)
            ActionButton("Ask again", filled = false, onAllow)
        } else {
            Body("Expenses finds your payments by reading the SMS your bank sends you.")
            Body("Everything stays on this phone. The app has no internet access.")
            ActionButton("Allow SMS access", filled = true, onAllow)
        }
    }
}

@Composable
private fun Body(text: String) = Text(text, color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)

@Composable
internal fun ActionButton(text: String, filled: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (filled) AppColors.Text else AppColors.Surface)
            .border(1.dp, if (filled) AppColors.Text else AppColors.Border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            color = if (filled) AppColors.Background else AppColors.Text,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
