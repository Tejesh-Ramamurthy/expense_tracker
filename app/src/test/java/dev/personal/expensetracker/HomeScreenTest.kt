package dev.personal.expensetracker

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.data.FakeInbox
import dev.personal.expensetracker.data.IncomingSms
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import dev.personal.expensetracker.ui.AppTheme
import dev.personal.expensetracker.ui.DashboardActions
import dev.personal.expensetracker.ui.DashboardScreen
import dev.personal.expensetracker.ui.PaymentsScreen
import dev.personal.expensetracker.ui.formatMonth
import dev.personal.expensetracker.ui.formatPeriod
import dev.personal.expensetracker.widget.EXTRA_PAYMENT_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowContentResolver
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Opens the whole app on a simulated phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
class HomeScreenTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val inbox = FakeInbox()

    @Before
    fun setUp() {
        ShadowContentResolver.registerProviderInternal("sms", inbox)
        (RuntimeEnvironment.getApplication() as ExpenseApp).authenticator = FakeAuthenticator(always = true)
    }

    private fun allowSms() =
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

    private fun sms(body: String, on: LocalDate) {
        val at = on.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        inbox.messages += IncomingSms("VM-MYBANK-S", body, at)
    }

    /** The dashboard is long, so most of it has to be scrolled to. */
    private fun scrollTo(text: String) {
        compose.waitUntil(10_000) {
            runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text)) }.isSuccess
        }
    }

    private fun openList() {
        scrollTo("SEE ALL PAYMENTS")
        compose.onNodeWithText("SEE ALL PAYMENTS").performClick()
        waitFor("All payments")
    }

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText(text).assertIsDisplayed() }.isSuccess }

    @Test
    fun `asks for SMS access first`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("ALLOW SMS ACCESS").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/permission.png")
        }
    }

    @Test
    fun `shows this month, then steps back to the last one`() {
        allowSms()
        val today = LocalDate.now()
        val lastMonth = today.withDayOfMonth(1).minusDays(1)
        sms("Rs.300 debited from A/c XX1234 at OLD SHOP.", lastMonth)
        sms("Rs.120.50 debited from A/c XX1234 at NEW SHOP.", today)
        sms("Rs.1,000 credited to A/c XX1234 from DEMO FRIEND.", today)
        sms("123456 is your OTP for Rs 999 at SHOP.", today)
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("IN +₹1,000")
            compose.onNodeWithText("120.50").assertIsDisplayed()
            compose.onNodeWithText("LAST MONTH, IN FULL ₹300").assertIsDisplayed()
            openList()
            waitFor("NEW SHOP")
            compose.onNodeWithText("OLD SHOP").assertDoesNotExist()
            compose.onNodeWithContentDescription("Next month").assertIsNotEnabled()

            compose.onNodeWithContentDescription("Previous month").performClick()
            waitFor("OLD SHOP")
            compose.onNodeWithText(formatMonth(YearMonth.from(lastMonth)).uppercase()).assertIsDisplayed()
            compose.onNodeWithText("1 PAYMENT, ₹300 SPENT").assertIsDisplayed()
            compose.onNodeWithText("NEW SHOP").assertDoesNotExist()
            compose.onNodeWithContentDescription("Previous month").assertIsNotEnabled()

            compose.onNodeWithContentDescription("Next month").performClick()
            waitFor("NEW SHOP")
        }
    }

    @Test
    fun `says so when there is nothing to show`() {
        allowSms()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("No bank messages found yet").assertIsDisplayed() }.isSuccess }
        }
    }

    @Test
    fun `pictures of the month screen`() {
        val payments = listOf(
            payment(649_00, "2026-12-05", merchant = "A VERY LONG RESTAURANT NAME AND COMPANY", category = "Food"),
            payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food"),
            payment(12_450_00, "2026-12-04", merchant = "CRED", category = "Transfers", isCardBill = true),
            payment(275_00, "2026-12-04", merchant = null),
            payment(1_250_00, "2026-12-02", merchant = "HOME CENTRE", category = "Shopping"),
            payment(85_000_00, "2026-12-01", Direction.IN, "DEMO STUDIO"),
        )
        val huge = payments + payment(12_34_567_89, "2026-12-01", merchant = "CAR DEALER")
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            for ((name, list) in listOf("month" to payments, "month-large" to huge)) {
                activity.onActivity {
                    it.setContent {
                        val state = HomeState(true, false, summarize(list, Period(YearMonth.of(2026, 12))), hasPreviousMonth = true, anyFound = true)
                        AppTheme { PaymentsScreen(state, Listing("All payments", state.summary.spentPaise, state.summary.days), {}, {}, {}, {}, {}) }
                    }
                }
                compose.onNodeWithText("CARD BILL, NOT COUNTED").assertIsDisplayed()
                compose.onRoot().captureRoboImage("build/screenshots/$name.png")
            }
        }
    }

    @Test
    @Config(qualifiers = "w412dp-h2600dp-420dpi")
    fun `picture of the dashboard`() {
        val payments = listOf(
            payment(649_00, "2026-12-05", merchant = "A VERY LONG RESTAURANT NAME AND COMPANY", category = "Food").from("SBI", "5678", PaymentType.UPI),
            payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food").from("SBI", "5678", PaymentType.UPI),
            payment(12_450_00, "2026-12-04", merchant = "CRED", category = "Transfers", isCardBill = true),
            payment(275_00, "2026-12-04", merchant = null),
            payment(12_250_00, "2026-12-02", merchant = "HOME CENTRE", category = "Shopping").from("HDFC Bank", "1234", PaymentType.CREDIT_CARD),
            payment(40_00, "2026-12-02", merchant = "METRO RAIL", category = "Transport"),
            payment(85_000_00, "2026-12-01", Direction.IN, "DEMO STUDIO"),
            payment(9_800_00, "2026-11-03", merchant = "CROMA", category = "Shopping"),
        )
        val period = Period(YearMonth.of(2026, 12))
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            activity.onActivity {
                it.setContent {
                    val state = HomeState(
                        true, false, summarize(payments, period), dashboard(payments, period, LocalDate.of(2026, 12, 5)),
                        hasPreviousMonth = true, anyFound = true,
                    )
                    AppTheme { DashboardScreen(state, build = 10, DashboardActions()) }
                }
            }
            compose.onNodeWithText("Where it went").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/dashboard.png")
        }
    }

    @Test
    fun `the uncategorized count opens just those payments`() {
        allowSms()
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL.", LocalDate.now())
        sms("Rs.12 debited from A/c XX1234 at SWIGGY.", LocalDate.now())
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor("1 UNCATEGORIZED")
            compose.onNodeWithText("1 UNCATEGORIZED").performClick()
            waitFor("CORNER STALL")
            compose.onNodeWithText("1 PAYMENT, ₹11 SPENT").assertIsDisplayed()
            compose.onNodeWithText("SWIGGY").assertDoesNotExist()
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("1 UNCATEGORIZED")
        }
    }

    @Test
    fun `filters by payment type, and exports just those rows to a file`() {
        allowSms()
        val today = LocalDate.now()
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL via UPI.", today)
        sms("Rs.22 spent on your Credit Card XX9999 at CARD SHOP.", today)
        sms("Rs.33 debited from A/c XX1234 at OLD STALL via UPI.", today.minusMonths(2))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor("33") // 11 + 22 this month
            compose.onNodeWithText("ALL ACCOUNTS AND TYPES").performClick()
            waitFor("ALL TYPES")
            compose.onNode(hasText("UPI") and isSelectable()).performClick()
            compose.onNodeWithText("DONE").performClick()
            waitFor("11")

            scrollTo("EXPORT TO CSV")
            compose.onNodeWithText("EXPORT TO CSV").performClick()
            waitFor("SAVE 1 PAYMENT")
            compose.onNodeWithText("CUSTOM").performClick()
            compose.onNodeWithText("FROM", substring = true).assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/export.png")
            compose.onNodeWithText("FROM", substring = true).performClick()
            waitFor("OK")
            compose.onNodeWithText("OK").performClick()
            compose.onNodeWithText("SAVE 1 PAYMENT").assertIsDisplayed()
            compose.onNodeWithText("ALL TIME").performClick()
            compose.onNodeWithText("SAVE 2 PAYMENTS").performClick()

            val file = Uri.parse("content://files/expenses.csv")
            val written = ByteArrayOutputStream()
            scenario.onActivity {
                shadowOf(it.contentResolver).registerOutputStream(file, written)
                val request = shadowOf(it).nextStartedActivityForResult
                assertEquals(Intent.ACTION_CREATE_DOCUMENT, request.intent.action)
                assertEquals("expenses-all.csv", request.intent.getStringExtra(Intent.EXTRA_TITLE))
                shadowOf(it).receiveResult(request.intent, Activity.RESULT_OK, Intent().setData(file))
            }
            compose.waitUntil(10_000) { written.size() > 0 }
            val rows = written.toString("UTF-8").trim().lines().drop(1)
            assertEquals(listOf("11.00", "33.00"), rows.map { it.split(",")[1] })
        }
    }

    @Test
    fun `the month start setting changes the totals and is remembered`() {
        allowSms()
        val app = RuntimeEnvironment.getApplication() as ExpenseApp
        val start = Period.containing(LocalDate.now(), 8).start
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL.", start)
        sms("Rs.500 debited from A/c XX1234 at CORNER STALL.", start.minusDays(1))
        ActivityScenario.launch(MainActivity::class.java).use {
            scrollTo("8TH")
            compose.onNodeWithText("8TH").performClick()
            compose.waitUntil(10_000) { runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToIndex(0) }.isSuccess }
            waitFor(formatPeriod(Period.containing(LocalDate.now(), 8)).uppercase())
            compose.onNodeWithText("11").assertIsDisplayed()
        }
        assertEquals(8, Settings(app).monthStart.value)
    }

    @Test
    fun `tapping a payment sets its merchant's category`() {
        allowSms()
        val today = LocalDate.now()
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL.", today)
        sms("Rs.12 debited from A/c XX1234 at CORNER STALL.", today)
        ActivityScenario.launch(MainActivity::class.java).use {
            openList()
            waitFor("₹11")
            compose.onAllNodesWithText("UNCATEGORIZED").assertCountEquals(2)

            compose.onNodeWithText("₹11").performClick()
            waitFor("GROCERIES")
            compose.onNodeWithText("GROCERIES").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithText("GROCERIES").fetchSemanticsNodes().size == 2 }
            compose.onNodeWithText("FOOD").assertDoesNotExist()

            compose.onNodeWithText("₹12").performClick()
            waitFor("+ NEW CATEGORY")
            compose.onNodeWithText("+ NEW CATEGORY").performClick()
            compose.onNode(hasSetTextAction()).performTextInput("Snacks")
            compose.onNodeWithText("ADD").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithText("SNACKS").fetchSemanticsNodes().size == 2 }
            compose.onNodeWithText("FOOD").assertDoesNotExist()
        }
    }

    @Test
    fun `opens the skipped messages and comes back`() {
        allowSms()
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL.", LocalDate.now())
        sms("USD 20.00 spent using Card XX1234 on FIGMA.", LocalDate.now())
        sms("Txn of INR 300 on Card XX1234 was declined.", LocalDate.now())
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scrollTo("SKIPPED MESSAGES")
            compose.onNodeWithText("SKIPPED MESSAGES").performClick()
            waitFor("USD 20.00 spent using Card XX1234 on FIGMA.")
            compose.onNodeWithText("CHECK THESE").assertIsDisplayed()
            compose.onNodeWithText("SKIPPED ON PURPOSE").assertIsDisplayed()
            compose.onNodeWithText("PAYMENT FAILED").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/skipped.png")

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("SPENT")
        }
    }

    @Test
    fun `a tap in the widget opens that payment's category sheet`() {
        allowSms()
        val app = RuntimeEnvironment.getApplication() as ExpenseApp
        val at = System.currentTimeMillis()
        val (old, new) = runBlocking {
            app.store.save(listOf(IncomingSms("VM-MYBANK-S", "Rs.21 debited from A/c XX1234 at OLD STALL.", at - 90 * 86_400_000L)))
            app.store.save(listOf(IncomingSms("VM-MYBANK-S", "Rs.22 debited from A/c XX1234 at NEW STALL.", at)))
            app.store.all.first().map { it.id }.sorted()
        }
        fun tapped(id: Long) = Intent(app, MainActivity::class.java).putExtra(EXTRA_PAYMENT_ID, id)

        ActivityScenario.launch<MainActivity>(tapped(old)).use { scenario ->
            compose.waitUntil(10_000) { sheetIsFor("OLD STALL") }
            // The app is already open when the next tap comes.
            scenario.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, tapped(new)) }
            compose.waitUntil(10_000) { sheetIsFor("NEW STALL") }
        }
    }

    private fun sheetIsFor(merchant: String) =
        compose.onAllNodesWithText("every payment with $merchant", substring = true).fetchSemanticsNodes().isNotEmpty()
}
