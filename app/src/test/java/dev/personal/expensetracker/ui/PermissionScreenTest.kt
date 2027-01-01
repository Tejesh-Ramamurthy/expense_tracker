package dev.personal.expensetracker.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.activity.compose.setContent
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
class PermissionScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `explains how to unblock SMS access`() {
        val taps = mutableListOf<String>()
        compose.activity.runOnUiThread {
            compose.activity.setContent {
                AppTheme { PermissionScreen(blocked = true, onAllow = { taps += "ask" }, onOpenAppInfo = { taps += "info" }) }
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/blocked.png")
        compose.onNodeWithText("OPEN APP INFO").assertIsDisplayed().performClick()
        compose.onNodeWithText("ASK AGAIN").assertIsDisplayed().performClick()
        assertEquals(listOf("info", "ask"), taps)
    }
}
