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

data class HomeState(
    val smsAllowed: Boolean,
    val importing: Boolean,
    val summary: MonthSummary,
    val dashboard: Dashboard = Dashboard(),
    /** The list that is open on top of the dashboard. */
    val listing: Listing? = null,
    val hasPreviousMonth: Boolean = false,
    val hasNextMonth: Boolean = false,
    /** False until the first transaction is found, in any month. */
    val anyFound: Boolean = false,
    /** The payment whose category sheet is open. */
    val editing: Payment? = null,
    val categories: List<Category> = emptyList(),
)

/** [category] is null for payments without one. */
data class CategoryFilter(val category: String?)

data class Listing(val title: String, val spentPaise: Long, val days: List<Day>)

/** [messages] is null while they are being read. */
data class Skipped(val messages: List<SkippedMessage>?)

val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

class HomeViewModel(private val app: ExpenseApp) : ViewModel() {
    /** What the user is looking at, as opposed to what is stored. */
    private data class View(
        val smsAllowed: Boolean,
        val importing: Boolean = false,
        val today: LocalDate = LocalDate.now(),
        val monthsBack: Long = 0,
        val editingId: Long? = null,
        val listOpen: Boolean = false,
        val listFilter: CategoryFilter? = null,
    )

    private val view = MutableStateFlow(View(hasSmsAccess()))

    val state: StateFlow<HomeState> =
        combine(view, app.categories.payments, app.categories.all, app.settings.monthStart, ::homeState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HomeState(view.value.smsAllowed, importing = true, MonthSummary(Period.containing(view.value.today, app.settings.monthStart.value))),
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

    private fun homeState(view: View, payments: List<Payment>, categories: List<Category>, startDay: Int): HomeState {
        val period = Period.containing(view.today, startDay).minusMonths(view.monthsBack)
        val oldest = payments.lastOrNull()?.transaction?.epochDay
        return HomeState(
            smsAllowed = view.smsAllowed,
            importing = view.importing,
            summary = summarize(payments, period),
            dashboard = dashboard(payments, period, view.today),
            listing = if (view.listOpen) listing(payments, period, view.listFilter) else null,
            hasPreviousMonth = oldest != null && oldest < period.start.toEpochDay(),
            hasNextMonth = view.monthsBack > 0,
            anyFound = payments.isNotEmpty(),
            editing = payments.find { it.transaction.id == view.editingId },
            categories = categories,
        )
    }

    private fun listing(payments: List<Payment>, period: Period, filter: CategoryFilter?): Listing {
        val shown = summarize(if (filter == null) payments else payments.filter { it.category == filter.category }, period)
        val title = if (filter == null) "All payments" else filter.category ?: "Uncategorized"
        return Listing(title, shown.spentPaise, shown.days)
    }

    /** Opens the list of payments: all of them, or one category's. */
    fun showList(filter: CategoryFilter? = null) = view.update { it.copy(listOpen = true, listFilter = filter) }

    fun hideList() = view.update { it.copy(listOpen = false) }

    fun setMonthStart(day: Int) {
        app.settings.setMonthStart(day)
        view.update { it.copy(monthsBack = 0) }
        viewModelScope.launch { updateWidget(app) }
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
        view.update { it.copy(smsAllowed = allowed, today = LocalDate.now(), importing = allowed || busy) }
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
