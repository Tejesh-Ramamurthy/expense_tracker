package dev.personal.expensetracker

import android.Manifest
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.data.FakeInbox
import dev.personal.expensetracker.data.IncomingSms
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.ui.AppTheme
import dev.personal.expensetracker.ui.HomeScreen
import dev.personal.expensetracker.ui.formatMonth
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
            transaction(649_00, "2026-12-05", merchant = "A VERY LONG RESTAURANT NAME AND COMPANY"),
            transaction(120_50, "2026-12-05", merchant = "chaipoint"),
            transaction(12_450_00, "2026-12-04", merchant = "CRED", isCardBill = true),
            transaction(275_00, "2026-12-04", merchant = null),
            transaction(1_250_00, "2026-12-02", merchant = "HOME CENTRE"),
            transaction(85_000_00, "2026-12-01", Direction.IN, "DEMO STUDIO"),
        )
        val huge = payments + transaction(12_34_567_89, "2026-12-01", merchant = "CAR DEALER")
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            for ((name, list) in listOf("month" to payments, "month-large" to huge)) {
                activity.onActivity {
                    it.setContent {
                        val state = HomeState(true, false, summarize(list, YearMonth.of(2026, 12)), hasPreviousMonth = true, anyFound = true)
                        AppTheme { HomeScreen(state, build = 4, onPreviousMonth = {}, onNextMonth = {}) }
                    }
                }
                compose.onNodeWithText("CARD BILL, NOT COUNTED").assertIsDisplayed()
                compose.onRoot().captureRoboImage("build/screenshots/$name.png")
            }
        }
    }
}
