package dev.personal.expensetracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle.State.CREATED
import androidx.lifecycle.Lifecycle.State.RESUMED
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.data.FakeInbox
import dev.personal.expensetracker.data.IncomingSms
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

/** Stands in for the fingerprint prompt, and answers only when told to. */
class FakeAuthenticator(var setUp: Boolean = true, private val always: Boolean = false) : Authenticator {
    var asked = 0
    private var waiting: ((Boolean) -> Unit)? = null

    override fun isSetUp(context: Context) = setUp
    override fun authenticate(activity: FragmentActivity, onResult: (Boolean) -> Unit) {
        asked++
        if (always) onResult(true) else waiting = onResult
    }

    fun answer(ok: Boolean) = waiting!!.also { waiting = null }(ok)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
class AppLockTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = RuntimeEnvironment.getApplication() as ExpenseApp
    private val finger = FakeAuthenticator()

    @Before
    fun setUp() {
        ShadowContentResolver.registerProviderInternal("sms", FakeInbox())
        shadowOf(app).grantPermissions(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
        app.authenticator = finger
        runBlocking {
            app.store.save(listOf(IncomingSms("VM-MYBANK-S", "Rs.77 debited from A/c XX1234 at CORNER STALL.", System.currentTimeMillis())))
        }
    }

    private fun shows(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun waitForAmount() = compose.waitUntil(10_000) { shows("77") }
    private fun assertLocked() {
        compose.onNodeWithText("Locked").assertIsDisplayed()
        assertEquals("no amount may show", false, shows("77") || shows("₹"))
    }

    private fun ActivityScenario<MainActivity>.answer(ok: Boolean) = onActivity { finger.answer(ok) }

    @Test
    fun `nothing shows until the prompt succeeds`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertEquals(1, finger.asked)
            assertLocked()
            compose.onRoot().captureRoboImage("build/screenshots/locked.png")
            it.answer(true)
            waitForAmount()
        }
    }

    @Test
    fun `cancelling leaves it locked, with a button to try again`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            it.answer(false)
            assertLocked()
            assertEquals("doesn't nag", 1, finger.asked)
            compose.onNodeWithText("UNLOCK").performClick()
            assertEquals(2, finger.asked)
            it.answer(true)
            waitForAmount()
        }
    }

    @Test
    fun `locks again on leaving, and is covered before it comes back`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            fun contentIsVisible(): Boolean {
                var visible = false
                scenario.onActivity { visible = it.findViewById<View>(android.R.id.content).visibility == View.VISIBLE }
                return visible
            }
            scenario.answer(true)
            waitForAmount()
            scenario.moveToState(CREATED)
            assertEquals("the last picture of the app is hidden", false, contentIsVisible())
            scenario.moveToState(RESUMED)
            compose.waitUntil(10_000) { shows("Locked") }
            assertLocked()
            assertEquals(true, contentIsVisible())
            assertEquals(2, finger.asked)
            scenario.answer(true)
            waitForAmount()
        }
    }

    @Test
    fun `leaving while still locked doesn't leave a blank screen`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.answer(false)
            scenario.moveToState(CREATED)
            scenario.moveToState(RESUMED)
            assertLocked()
            scenario.onActivity { assertEquals(View.VISIBLE, it.findViewById<View>(android.R.id.content).visibility) }
        }
    }

    @Test
    fun `turning the phone doesn't lock it`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            it.answer(true)
            waitForAmount()
            it.recreate()
            waitForAmount()
            assertEquals(1, finger.asked)
        }
    }

    @Test
    fun `a payment tapped in the widget opens only after unlocking`() {
        val id = runBlocking { app.store.all.first().single().id }
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java).putExtra(EXTRA_PAYMENT_ID, id)).use {
            assertLocked()
            assertEquals(false, shows("CORNER STALL"))
            it.answer(true)
            compose.waitUntil(10_000) { shows("every payment with CORNER STALL") }
        }
    }

    @Test
    fun `a phone without a screen lock is told to add one`() {
        finger.setUp = false
        ActivityScenario.launch(MainActivity::class.java).use {
            assertLocked()
            assertEquals(0, finger.asked)
            compose.onNodeWithText("OPEN PHONE SETTINGS").assertIsDisplayed()
        }
    }
}
