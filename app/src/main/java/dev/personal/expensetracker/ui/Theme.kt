package dev.personal.expensetracker.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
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

@OptIn(ExperimentalTextApi::class)
private val Doto = FontFamily(
    Font(
        R.font.doto,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(900),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
)

private val SpaceMono = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold),
)

private val typography = Typography(
    // The big total
    displayLarge = TextStyle(fontFamily = Doto, fontWeight = FontWeight.Black, fontSize = 72.sp, lineHeight = 76.sp),
    // The currency sign beside it. Doto has no rupee glyph, so this is Space Mono.
    headlineMedium = TextStyle(fontFamily = SpaceMono, fontSize = 28.sp, lineHeight = 36.sp),
    bodyMedium = TextStyle(fontFamily = SpaceMono, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = SpaceMono, fontSize = 12.sp, lineHeight = 18.sp),
    // Uppercase labels
    labelMedium = TextStyle(fontFamily = SpaceMono, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.sp),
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
