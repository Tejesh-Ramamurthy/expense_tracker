package dev.personal.expensetracker.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import dev.personal.expensetracker.R
import dev.personal.expensetracker.ui.AppColors
import dev.personal.expensetracker.ui.formatRupees
import kotlin.math.ceil

private const val DIGITS_DP = 44f
private const val SIGN_DP = 18f
private const val GAP_DP = 6f

/** The total in Doto with a small rupee sign, shrunk if it would be wider than [maxWidthDp]. */
internal fun drawTotal(context: Context, paise: Long, maxWidthDp: Float): Bitmap {
    val density = context.resources.displayMetrics.density
    val digits = formatRupees(paise).drop(1)
    val doto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.doto)
        fontVariationSettings = "'wght' 900, 'ROND' 100"
        color = AppColors.Text.toArgb()
        textSize = DIGITS_DP * density
    }
    val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.space_mono_regular)
        color = AppColors.TextSecondary.toArgb()
        textSize = SIGN_DP * density
    }
    val signWidth = mono.measureText("₹") + GAP_DP * density
    val room = maxOf(maxWidthDp * density - signWidth, density)
    val wanted = doto.measureText(digits)
    if (wanted > room) doto.textSize *= room / wanted

    val metrics = doto.fontMetrics
    val bitmap = Bitmap.createBitmap(
        ceil(signWidth + doto.measureText(digits)).toInt().coerceAtLeast(1),
        ceil(metrics.descent - metrics.ascent).toInt().coerceAtLeast(1),
        Bitmap.Config.ARGB_8888,
    )
    bitmap.density = context.resources.displayMetrics.densityDpi
    Canvas(bitmap).apply {
        drawText("₹", 0f, -metrics.ascent, mono)
        drawText(digits, signWidth, -metrics.ascent, doto)
    }
    return bitmap
}
