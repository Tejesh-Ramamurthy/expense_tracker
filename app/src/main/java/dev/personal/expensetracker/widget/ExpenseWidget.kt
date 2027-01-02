package dev.personal.expensetracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.MainActivity
import dev.personal.expensetracker.Period
import dev.personal.expensetracker.R
import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.summarize
import dev.personal.expensetracker.ui.AppColors
import dev.personal.expensetracker.ui.formatDay
import dev.personal.expensetracker.ui.formatPeriod
import dev.personal.expensetracker.ui.formatRupees
import dev.personal.expensetracker.ui.signedAmount
import dev.personal.expensetracker.ui.statusLabel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Tells MainActivity which payment was tapped. */
const val EXTRA_PAYMENT_ID = "paymentId"
val PAYMENT_ID = ActionParameters.Key<Long>(EXTRA_PAYMENT_ID)

private const val MOST_ROWS = 30
private val PADDING = 16.dp

data class WidgetData(val period: Period, val spentPaise: Long, val recent: List<Payment>)

/** [payments] must be sorted newest first. */
fun widgetData(payments: List<Payment>, period: Period) =
    WidgetData(period, summarize(payments, period).spentPaise, payments.take(MOST_ROWS))

class ExpenseWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ExpenseApp
        val data = combine(app.categories.payments, app.settings.monthStart) { payments, startDay ->
            widgetData(payments, Period.containing(LocalDate.now(), startDay))
        }
        val loaded = data.first()
        // Keeps listening, because Android reuses a running widget session instead of starting over.
        provideContent {
            val current by data.collectAsState(loaded)
            WidgetContent(current)
        }
    }
}

class ExpenseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = ExpenseWidget()
}

/** Call after anything the widget shows has changed. */
suspend fun updateWidget(context: Context) = ExpenseWidget().updateAll(context)

@Composable
fun WidgetContent(data: WidgetData) {
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_background))
            .padding(horizontal = PADDING),
    ) {
        Column(GlanceModifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp).clickable(actionStartActivity<MainActivity>())) {
            WidgetText(formatPeriod(data.period).uppercase(), AppColors.TextSecondary, small = true)
            Spacer(GlanceModifier.height(6.dp))
            Total(data.spentPaise)
        }
        if (data.recent.isEmpty()) {
            Divider()
            Box(GlanceModifier.fillMaxWidth().padding(vertical = 14.dp).clickable(actionStartActivity<MainActivity>())) {
                WidgetText("No payments yet. Tap to open.", AppColors.Text)
            }
        } else {
            LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(data.recent, itemId = { it.transaction.id }) { PaymentRow(it) }
            }
        }
    }
}

/** Widgets can't use the app's own fonts for text, so the total is drawn as a picture. */
@Composable
private fun Total(paise: Long) {
    val context = LocalContext.current
    val width = LocalSize.current.width - PADDING * 2
    Image(
        ImageProvider(drawTotal(context, paise, maxWidthDp = width.value)),
        contentDescription = "Spent ${formatRupees(paise)}",
    )
}

@Composable
private fun PaymentRow(payment: Payment) {
    val transaction = payment.transaction
    val color = if (payment.isCounted) AppColors.Text else AppColors.TextSecondary
    Column(
        GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity<MainActivity>(actionParametersOf(PAYMENT_ID to transaction.id))),
    ) {
        Divider()
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                ImageProvider(payment.icon.drawable),
                contentDescription = null,
                modifier = GlanceModifier.size(20.dp),
                colorFilter = ColorFilter.tint(ColorProvider(AppColors.TextSecondary)),
            )
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                WidgetText(transaction.merchant ?: "Unknown", color)
                WidgetText(
                    "${formatDay(transaction.epochDay)} · ${statusLabel(payment)}".uppercase(),
                    AppColors.TextSecondary,
                    small = true,
                )
            }
            Spacer(GlanceModifier.width(12.dp))
            WidgetText(signedAmount(transaction), color)
        }
    }
}

@Composable
private fun Divider() = Box(GlanceModifier.fillMaxWidth().height(1.dp).background(AppColors.Border)) {}

@Composable
private fun WidgetText(text: String, color: Color, small: Boolean = false) = Text(
    text,
    style = TextStyle(ColorProvider(color), fontSize = if (small) 13.sp else 16.sp, fontFamily = FontFamily.Monospace),
    maxLines = 1,
)
