package dev.personal.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Covers the whole app. [canUnlock] is false when the phone itself has no screen lock. */
@Composable
fun LockScreen(canUnlock: Boolean, onUnlock: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.Bottom),
    ) {
        DotLabel("Expenses")
        Text("Locked", color = AppColors.Text, style = MaterialTheme.typography.displayLarge)
        Text(
            if (canUnlock) "Use your fingerprint, or your phone's PIN or pattern."
            else "This app opens with your phone's screen lock, and your phone doesn't have one yet. Add a PIN, pattern or fingerprint in Settings, then come back.",
            color = AppColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (canUnlock) ActionButton("Unlock", filled = true, onUnlock)
        else ActionButton("Open phone settings", filled = true, onOpenSettings)
    }
}
