package dev.personal.expensetracker.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.payment
import dev.personal.expensetracker.sms.Categories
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
class CategorySheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()
    private val added = mutableListOf<String>()

    private fun show(payment: Payment) = compose.activity.runOnUiThread {
        compose.activity.setContent {
            AppTheme {
                Box(Modifier.background(AppColors.Surface)) {
                    CategoryPicker(payment, Categories.BUILT_IN + "Pets", onPick = {}, onAdd = { added += it })
                }
            }
        }
    }

    @Test
    fun `marks the current category and says what a choice covers`() {
        show(payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food"))
        compose.onNodeWithText("FOOD").assertIsSelected()
        compose.onNodeWithText("every payment with chaipoint", substring = true).assertExists()
        compose.onRoot().captureRoboImage("build/screenshots/sheet.png")
    }

    @Test
    fun `a blank new category is not added`() {
        show(payment(120_50, "2026-12-05", merchant = null))
        compose.onNodeWithText("only this payment", substring = true).assertExists()
        compose.onNodeWithText("+ NEW CATEGORY").performClick()
        compose.onNodeWithText("ADD").performClick()
        assertEquals(emptyList<String>(), added)
        compose.onRoot().captureRoboImage("build/screenshots/sheet-new.png")
    }
}
