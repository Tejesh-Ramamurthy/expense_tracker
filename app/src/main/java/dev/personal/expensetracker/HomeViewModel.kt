package dev.personal.expensetracker

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.personal.expensetracker.data.Category
import dev.personal.expensetracker.data.CategoryIcon
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.data.SkippedMessage
import dev.personal.expensetracker.widget.updateWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    /** The payment whose category sheet is open. */
    val editing: Payment? = null,
    val categories: List<Category> = emptyList(),
)

/** [messages] is null while they are being read. */
data class Skipped(val messages: List<SkippedMessage>?)

val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

class HomeViewModel(private val app: ExpenseApp) : ViewModel() {
    /** What the user is looking at, as opposed to what is stored. */
    private data class View(
        val smsAllowed: Boolean,
        val importing: Boolean = false,
        val currentMonth: YearMonth = YearMonth.now(),
        val monthsBack: Long = 0,
        val editingId: Long? = null,
    )

    private val view = MutableStateFlow(View(hasSmsAccess()))

    val state: StateFlow<HomeState> =
        combine(view, app.categories.payments, app.categories.all, ::homeState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HomeState(view.value.smsAllowed, importing = true, MonthSummary(view.value.currentMonth)),
        )

    /** Null while the skipped messages screen is closed. */
    val skipped: StateFlow<Skipped?> get() = openSkipped
    private val openSkipped = MutableStateFlow<Skipped?>(null)

    fun showSkipped() {
        val loading = Skipped(messages = null)
        openSkipped.value = loading
        // If the screen was closed in the meantime, leave it closed.
        viewModelScope.launch { openSkipped.compareAndSet(loading, Skipped(app.skippedMessages.find())) }
    }

    fun hideSkipped() {
        openSkipped.value = null
    }

    private fun homeState(view: View, payments: List<Payment>, categories: List<Category>): HomeState {
        val month = view.currentMonth.minusMonths(view.monthsBack)
        val oldest = payments.lastOrNull()?.let { YearMonth.from(LocalDate.ofEpochDay(it.transaction.epochDay)) }
        return HomeState(
            smsAllowed = view.smsAllowed,
            importing = view.importing,
            summary = summarize(payments, month),
            hasPreviousMonth = oldest != null && oldest < month,
            hasNextMonth = view.monthsBack > 0,
            anyFound = payments.isNotEmpty(),
            editing = payments.find { it.transaction.id == view.editingId },
            categories = categories,
        )
    }

    fun changeMonth(by: Int) {
        val allowed = if (by < 0) state.value.hasPreviousMonth else state.value.hasNextMonth
        if (allowed) view.update { it.copy(monthsBack = it.monthsBack - by) }
    }

    /** Opens the category sheet for a payment, or closes it. */
    fun edit(transactionId: Long?) = view.update { it.copy(editingId = transactionId) }

    fun choose(payment: Payment, category: String) {
        viewModelScope.launch {
            app.categories.choose(payment.transaction.id, category)
            updateWidget(app)
        }
    }

    fun addAndChoose(payment: Payment, name: String, icon: CategoryIcon?) {
        viewModelScope.launch {
            val category = app.categories.add(name, icon) ?: return@launch
            app.categories.choose(payment.transaction.id, category)
            updateWidget(app)
        }
    }

    /** Called whenever the app comes to the front: picks up permission changes and missed messages. */
    fun refresh() {
        val allowed = hasSmsAccess()
        val busy = view.value.importing
        view.update { it.copy(smsAllowed = allowed, currentMonth = YearMonth.now(), importing = allowed || busy) }
        if (!allowed || busy) return
        viewModelScope.launch {
            try {
                app.importer.import()
                updateWidget(app)
            } finally {
                view.update { it.copy(importing = false) }
            }
        }
    }

    private fun hasSmsAccess() = SMS_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(app, it) == PackageManager.PERMISSION_GRANTED
    }
}
