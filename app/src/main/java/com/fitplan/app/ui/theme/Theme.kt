package com.fitplan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.fitplan.app.R

/** Brand palette: deep graphite surfaces with electric accents. */
object FP {
    val Bg = Color(0xFF0B0D10)
    val Surface = Color(0xFF14171C)
    val Surface2 = Color(0xFF1C2027)
    val Surface3 = Color(0xFF262B34)
    val Outline = Color(0xFF2F3540)
    val Volt = Color(0xFFD4FF3A)
    val VoltDim = Color(0xFF9DBF1F)
    val Ember = Color(0xFFFF6B3D)
    val Cyan = Color(0xFF3DE0FF)
    val Violet = Color(0xFFA78BFA)
    val Pink = Color(0xFFFF4D8D)
    val Text = Color(0xFFF2F4F7)
    val TextDim = Color(0xFF9AA3B2)
    val TextFaint = Color(0xFF636B78)
    val Success = Color(0xFF3DDC84)
    val Danger = Color(0xFFFF4D5E)

    val VoltGradient = Brush.linearGradient(listOf(Color(0xFFE6FF7A), Volt, Color(0xFFA6E000)))
    val EmberGradient = Brush.linearGradient(listOf(Color(0xFFFF9A5C), Ember, Color(0xFFFF3D6E)))
    val CardGradient = Brush.verticalGradient(listOf(Surface2, Surface))
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun rubik(weight: Int) = Font(
    R.font.rubik,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Rubik = FontFamily(
    rubik(300), rubik(400), rubik(500), rubik(600), rubik(700), rubik(800), rubik(900),
)

private val base = TextStyle(fontFamily = Rubik, color = FP.Text)

val FPTypography = Typography(
    displayLarge = base.copy(fontSize = 64.sp, fontWeight = FontWeight.Black, lineHeight = 68.sp),
    displayMedium = base.copy(fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 52.sp),
    displaySmall = base.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 42.sp),
    headlineLarge = base.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp),
    headlineMedium = base.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    headlineSmall = base.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleLarge = base.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = base.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge = base.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = base.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = base.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, color = FP.TextDim),
    labelLarge = base.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    labelMedium = base.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = base.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp),
)

private val scheme = darkColorScheme(
    primary = FP.Volt,
    onPrimary = Color(0xFF111500),
    primaryContainer = Color(0xFF2E3A00),
    onPrimaryContainer = FP.Volt,
    secondary = FP.Ember,
    onSecondary = Color.White,
    tertiary = FP.Cyan,
    background = FP.Bg,
    onBackground = FP.Text,
    surface = FP.Surface,
    onSurface = FP.Text,
    surfaceVariant = FP.Surface2,
    onSurfaceVariant = FP.TextDim,
    surfaceContainer = FP.Surface,
    surfaceContainerHigh = FP.Surface2,
    surfaceContainerHighest = FP.Surface3,
    surfaceContainerLow = FP.Surface,
    surfaceContainerLowest = FP.Bg,
    outline = FP.Outline,
    outlineVariant = FP.Outline,
    error = FP.Danger,
)

/** App theme. The whole UI is Hebrew, so layout is always right-to-left regardless of device locale. */
@Composable
fun FitPlanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = FPTypography) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
