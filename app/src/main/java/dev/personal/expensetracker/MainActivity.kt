package dev.personal.expensetracker

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.personal.expensetracker.ui.AppTheme
import dev.personal.expensetracker.ui.CategorySheet
import dev.personal.expensetracker.ui.DashboardActions
import dev.personal.expensetracker.ui.DashboardScreen
import dev.personal.expensetracker.ui.ExportScreen
import dev.personal.expensetracker.ui.PaymentsScreen
import dev.personal.expensetracker.ui.PermissionScreen
import dev.personal.expensetracker.ui.SkippedScreen
import dev.personal.expensetracker.widget.EXTRA_PAYMENT_ID

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels {
        viewModelFactory { initializer { HomeViewModel(application as ExpenseApp) } }
    }

    private val createCsv = registerForActivityResult(CreateDocument("text/csv")) { viewModel.finishExport(it) }

    private val dashboardActions by lazy {
        DashboardActions(
            onPreviousMonth = { viewModel.changeMonth(-1) },
            onNextMonth = { viewModel.changeMonth(1) },
            onOpen = { viewModel.edit(it.transaction.id) },
            onShowAll = { viewModel.showList() },
            onShowCategory = { viewModel.showList(CategoryFilter(it)) },
            onFilter = viewModel::setFilter,
            onExport = { viewModel.showExport(true) },
            onMonthStart = viewModel::setMonthStart,
            onShowSkipped = viewModel::showSkipped,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openTappedPayment(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val skipped by viewModel.skipped.collectAsStateWithLifecycle()
            var refused by rememberSaveable { mutableStateOf(false) }
            val permission = rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
                refused = !answers.values.all { it }
                viewModel.refresh()
            }
            AppTheme {
                val openSkipped = skipped
                if (state.smsAllowed && openSkipped != null) {
                    BackHandler(onBack = viewModel::hideSkipped)
                    SkippedScreen(openSkipped.messages, onBack = viewModel::hideSkipped)
                } else if (state.smsAllowed) {
                    val listing = state.listing
                    val exportable = state.exportable
                    if (exportable != null) {
                        BackHandler { viewModel.showExport(false) }
                        ExportScreen(
                            exportable,
                            state.filter,
                            state.summary.period,
                            onBack = { viewModel.showExport(false) },
                            onSave = { fileName, rows -> viewModel.prepareExport(rows); createCsv.launch(fileName) },
                        )
                    } else if (listing != null) {
                        BackHandler(onBack = viewModel::hideList)
                        PaymentsScreen(
                            state,
                            listing,
                            onBack = viewModel::hideList,
                            onPreviousMonth = { viewModel.changeMonth(-1) },
                            onNextMonth = { viewModel.changeMonth(1) },
                            onFilter = viewModel::setFilter,
                            onOpen = { viewModel.edit(it.transaction.id) },
                        )
                    } else {
                        DashboardScreen(state, BuildConfig.VERSION_CODE, dashboardActions)
                    }
                    state.editing?.let { payment ->
                        CategorySheet(
                            payment,
                            categories = state.categories,
                            accounts = state.accounts,
                            onPick = { viewModel.choose(payment, it) },
                            onAdd = { name, icon -> viewModel.addAndChoose(payment, name, icon) },
                            onFixAccount = { viewModel.fixAccount(payment, it) },
                            onFixType = { viewModel.fixType(payment, it) },
                            onClose = { viewModel.edit(null) },
                        )
                    }
                } else {
                    PermissionScreen(
                        blocked = refused,
                        onAllow = { permission.launch(SMS_PERMISSIONS) },
                        onOpenAppInfo = {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTappedPayment(intent)
    }

    /** A tap on a payment in the widget opens its category sheet. */
    private fun openTappedPayment(intent: Intent) {
        if (!intent.hasExtra(EXTRA_PAYMENT_ID)) return
        viewModel.hideSkipped()
        viewModel.showExport(false)
        viewModel.edit(intent.getLongExtra(EXTRA_PAYMENT_ID, 0))
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}
