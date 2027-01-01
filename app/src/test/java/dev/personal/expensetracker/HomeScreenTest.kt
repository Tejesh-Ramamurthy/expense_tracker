package dev.personal.expensetracker

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.data.FakeInbox
import dev.personal.expensetracker.data.IncomingSms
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
import java.time.LocalDateTime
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

    private fun sms(body: String, day: Int) {
        val at = LocalDateTime.of(2026, 12, day, 12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        inbox.messages += IncomingSms("VM-MYBANK-S", body, at)
    }

    @Test
    fun `asks for SMS access first`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("ALLOW SMS ACCESS").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/permission.png")
        }
    }

    @Test
    fun `lists the payments in the inbox`() {
        allowSms()
        sms("Rs.85,000.00 credited to A/c XX1234 on 01-12-26 from DEMO STUDIO.", 1)
        sms("Rs.1,25,499.00 spent on your Card ending 1234 at HOME CENTRE on 02/12/26.", 2)
        sms("INR 275.00 has been debited from your account XXX123 on 03/12/2026.", 3)
        sms("Rs.120.50 debited from A/c XX1234 on 04-12-26 to VPA chaipoint@ybl.", 4)
        sms("123456 is your OTP for Rs 999 at SHOP.", 4)
        sms("Rs.649 spent on your Card XX1234 at A VERY LONG RESTAURANT NAME AND COMPANY on 05/12/26.", 5)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("₹1,25,499").assertIsDisplayed() }.isSuccess }
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("BUILD ${BuildConfig.VERSION_CODE}").assertIsDisplayed() }.isSuccess }
            compose.onNodeWithText("5").assertIsDisplayed()
            compose.onNodeWithText("+₹85,000").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/screenshots/list.png")
        }
    }

    @Test
    fun `says so when there is nothing to show`() {
        allowSms()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("No bank messages found yet").assertIsDisplayed() }.isSuccess }
        }
    }
}
