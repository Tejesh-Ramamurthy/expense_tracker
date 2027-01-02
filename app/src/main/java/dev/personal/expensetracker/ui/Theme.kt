package dev.personal.expensetracker.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.expensetracker.R

object AppColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val Border = Color(0xFF222222)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF999999)
    val Accent = Color(0xFFD71921)
}

private val InstrumentSerif = FontFamily(Font(R.font.instrument_serif))

private val SpaceMono = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold),
)

/** A major third scale: each size is 1.25 times the one before. */
private object Size {
    val XS = 13.sp
    val S = 16.sp
    val M = 20.sp
    val L = 25.sp
    val XL = 31.sp
    val XXL = 39.sp
    val XXXL = 49.sp
}

private val typography = Typography(
    // The big total
    displayLarge = TextStyle(fontFamily = InstrumentSerif, fontSize = Size.XXXL, lineHeight = 52.sp),
    displayMedium = TextStyle(fontFamily = InstrumentSerif, fontSize = Size.XXL, lineHeight = 44.sp),
    // Screen titles
    headlineLarge = TextStyle(fontFamily = InstrumentSerif, fontSize = Size.XL, lineHeight = 36.sp),
    // The currency sign beside the total. Instrument Serif has no rupee sign, so this is Space Mono.
    headlineMedium = TextStyle(fontFamily = SpaceMono, fontSize = Size.L, lineHeight = 32.sp),
    // Section titles
    titleLarge = TextStyle(fontFamily = InstrumentSerif, fontSize = Size.L, lineHeight = 30.sp),
    // Merchant names
    titleMedium = TextStyle(fontFamily = InstrumentSerif, fontSize = Size.M, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = SpaceMono, fontSize = Size.S, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = SpaceMono, fontSize = Size.XS, lineHeight = 20.sp),
    // Uppercase labels
    labelMedium = TextStyle(fontFamily = SpaceMono, fontSize = Size.XS, lineHeight = 18.sp, letterSpacing = 0.5.sp),
)

private val shapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
)

private val colors = darkColorScheme(
    primary = AppColors.Text,
    onPrimary = AppColors.Background,
    background = AppColors.Background,
    onBackground = AppColors.Text,
    surface = AppColors.Surface,
    onSurface = AppColors.Text,
    onSurfaceVariant = AppColors.TextSecondary,
    outline = AppColors.Border,
    error = AppColors.Accent,
)

/** Dark only, whatever the phone is set to. */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
