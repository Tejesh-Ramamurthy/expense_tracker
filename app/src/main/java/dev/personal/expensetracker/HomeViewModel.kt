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
import java.time.LocalDate
import java.time.YearMonth

data class HomeState(
    val smsAllowed: Boolean,
    val importing: Boolean,
    val summary: MonthSummary,
    val hasPreviousMonth: Boolean = false,
    val hasNextMonth: Boolean = false,
    /** False until the first transaction is found, in any month. */
    val anyFound: Boolean = false,
)

val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

class HomeViewModel(private val app: ExpenseApp) : ViewModel() {
    private val smsAllowed = MutableStateFlow(hasSmsAccess())
    private val importing = MutableStateFlow(false)
    private val currentMonth = MutableStateFlow(YearMonth.now())

    /** How many months back the user has gone. */
    private val monthsBack = MutableStateFlow(0L)

    val state: StateFlow<HomeState> =
        combine(smsAllowed, importing, currentMonth, monthsBack, app.store.all, ::homeState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                HomeState(smsAllowed.value, importing = true, MonthSummary(currentMonth.value)),
            )

    private fun homeState(
        smsAllowed: Boolean,
        importing: Boolean,
        currentMonth: YearMonth,
        monthsBack: Long,
        all: List<StoredTransaction>,
    ): HomeState {
        val month = currentMonth.minusMonths(monthsBack)
        val oldest = all.lastOrNull()?.let { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) }
        return HomeState(
            smsAllowed = smsAllowed,
            importing = importing,
            summary = summarize(all, month),
            hasPreviousMonth = oldest != null && oldest < month,
            hasNextMonth = monthsBack > 0,
            anyFound = all.isNotEmpty(),
        )
    }

    fun changeMonth(by: Int) {
        val allowed = if (by < 0) state.value.hasPreviousMonth else state.value.hasNextMonth
        if (allowed) monthsBack.value -= by
    }

    /** Called whenever the app comes to the front: picks up permission changes and missed messages. */
    fun refresh() {
        currentMonth.value = YearMonth.now()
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
