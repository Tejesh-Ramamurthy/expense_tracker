package dev.personal.expensetracker

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.personal.expensetracker.data.StoredTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeState(
    val smsAllowed: Boolean,
    val importing: Boolean = false,
    val transactions: List<StoredTransaction> = emptyList(),
)

val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

class HomeViewModel(private val app: ExpenseApp) : ViewModel() {
    private val smsAllowed = MutableStateFlow(hasSmsAccess())
    private val importing = MutableStateFlow(false)

    val state: StateFlow<HomeState> = combine(smsAllowed, importing, app.store.all, ::HomeState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(smsAllowed.value, importing = true))

    /** Called whenever the app comes to the front: picks up permission changes and missed messages. */
    fun refresh() {
        smsAllowed.value = hasSmsAccess()
        if (!smsAllowed.value || importing.value) return
        importing.value = true
        viewModelScope.launch {
            try {
                app.importer.import()
            } finally {
                importing.value = false
            }
        }
    }

    private fun hasSmsAccess() = SMS_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(app, it) == PackageManager.PERMISSION_GRANTED
    }
}
