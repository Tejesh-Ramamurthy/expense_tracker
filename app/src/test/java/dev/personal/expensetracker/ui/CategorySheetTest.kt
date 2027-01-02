package dev.personal.expensetracker.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.Account
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.data.Category
import dev.personal.expensetracker.data.CategoryIcon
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
    private val fixes = mutableListOf<Any?>()
    private val added = mutableListOf<Pair<String, CategoryIcon?>>()

    private fun show(payment: Payment) = compose.activity.runOnUiThread {
        compose.activity.setContent {
            AppTheme {
                Box(Modifier.background(AppColors.Surface)) {
                    CategoryPicker(
                        payment, Categories.BUILT_IN.map { Category(it) } + Category("Pets", CategoryIcon.PETS),
                        accounts = listOf(Account("SBI", "5678"), Account(null, null)),
                        onPick = {}, onAdd = { name, icon -> added += name to icon },
                        onFixAccount = { fixes += it }, onFixType = { fixes += it },
                    )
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
    fun `a new category is added with the icon picked for it`() {
        show(payment(120_50, "2026-12-05", merchant = "chaipoint"))
        compose.onNodeWithText("+ NEW CATEGORY").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Gym")
        compose.onNodeWithContentDescription("Dumbbell").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithText("ADD").performScrollTo().performClick()
        assertEquals(listOf("Gym" to CategoryIcon.FITNESS), added)
    }

    @Test
    fun `the account can be corrected to a known one or a new one`() {
        showSource { this }
        compose.onNodeWithText("ACCOUNT").performClick()
        compose.onRoot().captureRoboImage("build/screenshots/sheet-account.png")
        compose.onNodeWithText("SBI 5678").performClick()
        compose.onNodeWithText("ACCOUNT").performClick()
        compose.onNodeWithText("+ OTHER ACCOUNT").performClick()
        compose.onNodeWithContentDescription("Bank").performTextInput("My Bank")
        compose.onNodeWithContentDescription("Last 4 digits").performTextInput("99-99x1")
        compose.onNodeWithText("SAVE ACCOUNT").performScrollTo().performClick()
        assertEquals(listOf(Account("SBI", "5678"), Account("My Bank", "9999")), fixes)
    }

    @Test
    fun `the payment type can be corrected, and a correction undone`() {
        showSource { copy(paymentTypeFix = PaymentType.UPI) }
        compose.onNodeWithText("PAID BY").performClick()
        compose.onNodeWithText("DEBIT CARD").performClick()
        compose.onNodeWithText("PAID BY").performClick()
        compose.onNodeWithText("UNDO MY CHANGE").performClick()
        assertEquals(listOf(PaymentType.DEBIT_CARD, null), fixes)
    }

    @Test
    fun `a blank new category is not added`() {
        show(payment(120_50, "2026-12-05", merchant = null))
        compose.onNodeWithText("only this payment", substring = true).assertExists()
        compose.onNodeWithText("+ NEW CATEGORY").performClick()
        compose.onNodeWithText("ADD").performClick()
        assertEquals(emptyList<Any>(), added)
        compose.onRoot().captureRoboImage("build/screenshots/sheet-new.png")
    }
}
