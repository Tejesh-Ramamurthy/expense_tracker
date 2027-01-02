package dev.personal.expensetracker.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.payment
import dev.personal.expensetracker.sms.Categories
import dev.personal.expensetracker.sms.PaymentType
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

    private fun showSource(change: StoredTransaction.() -> StoredTransaction) =
        show(payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food").let { it.copy(transaction = it.transaction.change()) })

    @Test
    fun `shows the bank, account and payment type`() {
        showSource { copy(bank = "HDFC Bank", accountDigits = "1234", paymentType = PaymentType.CREDIT_CARD) }
        compose.onNodeWithText("HDFC BANK 1234").assertExists()
        compose.onNodeWithText("CREDIT CARD").assertExists()
        compose.onRoot().captureRoboImage("build/screenshots/sheet-source.png")
    }

    @Test
    fun `says unknown when the message didn't say`() {
        showSource { this }
        compose.onAllNodesWithText("UNKNOWN").assertCountEquals(2)
    }

    @Test
    fun `a correction made by hand is what shows`() {
        showSource { copy(bank = "HDFC Bank", accountDigits = "1234", bankFix = "SBI", paymentTypeFix = PaymentType.OTHER) }
        compose.onNodeWithText("SBI 1234").assertExists()
        compose.onAllNodesWithText("OTHER").assertCountEquals(2) // the type, and the category chip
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
