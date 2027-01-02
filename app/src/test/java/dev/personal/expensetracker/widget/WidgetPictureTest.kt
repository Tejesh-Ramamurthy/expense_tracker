package dev.personal.expensetracker.widget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.runComposition
import com.github.takahirom.roborazzi.captureRoboImage
import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.Period
import dev.personal.expensetracker.data.IncomingSms
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.payment
import dev.personal.expensetracker.sms.Direction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.time.YearMonth

/** Builds the widget the way a launcher does, to check it loads and how it looks. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
class WidgetPictureTest {
    private val payments = listOf(
        payment(649_00, "2026-12-05", merchant = "A VERY LONG RESTAURANT NAME", category = "Food"),
        payment(120_50, "2026-12-05", merchant = "chaipoint", category = "Food"),
        payment(12_450_00, "2026-12-04", merchant = "CRED", category = "Transfers", isCardBill = true),
        payment(275_00, "2026-12-04", merchant = null),
        payment(85_000_00, "2026-12-01", Direction.IN, "DEMO STUDIO"),
    )

    @Test
    fun `lists payments and has more to scroll to`() {
        val list = picture("widget", DpSize(360.dp, 260.dp), payments).findList()!!
        assertEquals(payments.size, list.adapter.count)
        assertTrue(list.canScrollVertically(1))
    }

    @Test
    fun `narrow, with a large total`() {
        picture("widget-small", DpSize(190.dp, 140.dp), payments + payment(12_34_567_89, "2026-12-01", merchant = "CAR DEALER"))
    }

    @Test
    fun `nothing to show`() {
        assertNull(picture("widget-empty", DpSize(360.dp, 180.dp), emptyList()).findList())
    }

    @OptIn(ExperimentalGlanceApi::class)
    @Test
    fun `a widget on screen changes when a payment arrives`() = runBlocking {
        val app = RuntimeEnvironment.getApplication() as ExpenseApp
        fun sms(rupees: Int) = listOf(IncomingSms("VM-MYBANK-S", "Rs.$rupees debited from A/c XX1234 at SHOP.", System.currentTimeMillis()))
        app.store.save(sms(5))

        withTimeout(20_000) {
            var payments = 1
            ExpenseWidget().runComposition(app, sizes = listOf(DpSize(360.dp, 260.dp))).first { views ->
                val shown = host(views, app).findList()?.adapter?.count
                if (shown == 1 && payments == 1) app.store.save(sms(6)).also { payments = 2 }
                shown == 2
            }
        }
        Unit
    }

    private fun host(views: RemoteViews, context: Context): View =
        AppWidgetHostView(context).also { it.addView(views.apply(context, it)) }

    private fun View.findList(): ListView? = when (this) {
        is ListView -> this
        is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).findList() }
        else -> null
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun picture(name: String, size: DpSize, payments: List<Payment>): View {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val views = runBlocking {
            GlanceRemoteViews().compose(activity, size) { WidgetContent(widgetData(payments, Period(YearMonth.of(2026, 12)))) }
        }.remoteViews
        val density = activity.resources.displayMetrics.density
        val (width, height) = (size.width.value * density).toInt() to (size.height.value * density).toInt()
        // Android only fills a widget's list inside a widget host.
        val frame = AppWidgetHostView(activity)
        activity.setContentView(frame, FrameLayout.LayoutParams(width, height))
        frame.addView(views.apply(activity, frame))
        repeat(3) {
            ShadowLooper.idleMainLooper()
            frame.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
            frame.layout(0, 0, width, height)
        }
        frame.captureRoboImage("build/screenshots/$name.png")
        return frame
    }
}
