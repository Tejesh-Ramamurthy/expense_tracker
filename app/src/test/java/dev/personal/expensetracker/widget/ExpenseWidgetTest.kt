package dev.personal.expensetracker.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasStartActivityClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasText
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.Period
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.payment
import dev.personal.expensetracker.sms.Direction
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ExpenseWidgetTest {
    private val december = Period(YearMonth.of(2026, 12))
    private val payments = listOf(
        payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food"),
        payment(12_450_00, "2026-12-04", merchant = "CRED", category = "Transfers", isCardBill = true),
        payment(85_000_00, "2026-12-01", Direction.IN, "DEMO STUDIO"),
        payment(300_00, "2026-11-30", merchant = "OLD SHOP", category = "Shopping"),
    )

    private fun widget(payments: List<Payment>, check: GlanceAppWidgetUnitTest.() -> Unit) = runGlanceAppWidgetUnitTest {
        setContext(RuntimeEnvironment.getApplication())
        setAppWidgetSize(DpSize(320.dp, 240.dp))
        provideComposable { WidgetContent(widgetData(payments, december)) }
        check()
    }

    @Test
    fun `counts only this month but lists the latest payments from any month`() {
        val data = widgetData(payments, december)
        assertEquals(120_50L, data.spentPaise)
        assertEquals(payments, data.recent)
    }

    @Test
    fun `follows a month that starts on the 8th`() {
        val late = Period(YearMonth.of(2026, 11), 8)
        assertEquals(420_50L, widgetData(payments, late).spentPaise)
        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            provideComposable { WidgetContent(widgetData(payments, late)) }
            onNode(hasText("8 NOV – 7 DEC 2026")).assertExists()
        }
    }

    @Test
    fun `keeps the list short enough for a widget`() =
        assertEquals(30, widgetData(List(200) { payment(1, "2026-12-01") }, december).recent.size)

    @Test
    fun `shows the month, its total and each payment`() = widget(payments) {
        onNode(hasText("DECEMBER 2026")).assertExists()
        onNode(hasContentDescription("Spent ₹120.50")).assertExists()
        onNode(hasText("chaipoint")).assertExists()
        onNode(hasText("FOOD")).assertExists()
        onNode(hasText("+₹85,000")).assertExists()
    }

    @Test
    fun `tapping a payment opens the app on that payment`() = widget(payments) {
        for (p in payments) {
            onNode(hasStartActivityClickAction<MainActivity>(actionParametersOf(PAYMENT_ID to p.transaction.id))).assertExists()
        }
    }

    @Test
    fun `says so when there is nothing to show`() = widget(emptyList()) {
        onNode(hasText("No payments yet. Tap to open.")).assertExists()
    }
}
