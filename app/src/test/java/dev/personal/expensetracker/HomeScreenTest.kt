package dev.personal.expensetracker

import android.Manifest
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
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
import dev.personal.expensetracker.ui.AppTheme
import dev.personal.expensetracker.ui.HomeScreen
import dev.personal.expensetracker.ui.formatMonth
import dev.personal.expensetracker.widget.EXTRA_PAYMENT_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    fun setUp() = ShadowContentResolver.registerProviderInternal("sms", inbox)

    private fun allowSms() =
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

    private fun sms(body: String, on: LocalDate) {
        val at = on.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        inbox.messages += IncomingSms("VM-MYBANK-S", body, at)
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
            waitFor("NEW SHOP")
            waitFor("IN +₹1,000")
            compose.onNodeWithText("120.50").assertIsDisplayed()
            compose.onNodeWithText("OLD SHOP").assertDoesNotExist()
            compose.onNodeWithContentDescription("Next month").assertIsNotEnabled()

            compose.onNodeWithContentDescription("Previous month").performClick()
            waitFor("OLD SHOP")
            compose.onNodeWithText(formatMonth(YearMonth.from(lastMonth)).uppercase()).assertIsDisplayed()
            compose.onNodeWithText("300").assertIsDisplayed()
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
                        val state = HomeState(true, false, summarize(list, YearMonth.of(2026, 12)), hasPreviousMonth = true, anyFound = true)
                        AppTheme { HomeScreen(state, build = 5, onPreviousMonth = {}, onNextMonth = {}, onOpen = {}, onShowSkipped = {}) }
                    }
                }
                compose.onNodeWithText("CARD BILL, NOT COUNTED").assertIsDisplayed()
                compose.onRoot().captureRoboImage("build/screenshots/$name.png")
            }
        }
    }

    @Test
    fun `tapping a payment sets its merchant's category`() {
        allowSms()
        val today = LocalDate.now()
        sms("Rs.11 debited from A/c XX1234 at CORNER STALL.", today)
        sms("Rs.12 debited from A/c XX1234 at CORNER STALL.", today)
        ActivityScenario.launch(MainActivity::class.java).use {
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
            waitFor("SKIPPED MESSAGES")
            compose.onNodeWithText("SKIPPED MESSAGES").performClick()
            waitFor("USD 20.00 spent using Card XX1234 on FIGMA.")
            compose.onNodeWithText("CHECK THESE").assertIsDisplayed()
            compose.onNodeWithText("SKIPPED ON PURPOSE").assertIsDisplayed()
            compose.onNodeWithText("PAYMENT FAILED").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/skipped.png")

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("CORNER STALL")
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
