package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Placeholder for step 1: shows the look, with no data behind it yet. */
@Composable
fun HomeScreen(build: Int) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(8.dp).background(AppColors.Accent, CircleShape))
            Label("Spent this month")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "₹",
                Modifier.alignByBaseline(),
                color = AppColors.TextSecondary,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                "0",
                Modifier.alignByBaseline(),
                color = AppColors.Text,
                style = MaterialTheme.typography.displayLarge,
            )
        }
        Spacer(Modifier.height(32.dp))
        Label("Recent")
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .background(AppColors.Surface, MaterialTheme.shapes.medium)
                .border(1.dp, AppColors.Border, MaterialTheme.shapes.medium)
                .padding(20.dp),
        ) {
            Text("No transactions yet", color = AppColors.Text, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.weight(1f))
        Label("Build $build")
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), color = AppColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
}
