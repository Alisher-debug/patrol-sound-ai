package uz.patrol.soundai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import uz.patrol.soundai.domain.model.NoiseStatus
import uz.patrol.soundai.domain.model.ThemeMode

object PatrolColors {
    val Navy = Color(0xFF050D1A)
    val NavyAlt = Color(0xFF0B1728)
    val Card = Color(0xFF10243B)
    val Cyan = Color(0xFF20D9F2)
    val Blue = Color(0xFF388BFF)
    val Green = Color(0xFF4BE0B0)
    val Amber = Color(0xFFFFB84D)
    val Red = Color(0xFFFF5368)
    val TextPrimary = Color(0xFFF2F7FF)
    val TextSecondary = Color(0xFF91A8C2)
}

@Immutable
data class PatrolPalette(
    val background: Color,
    val backgroundAlt: Color,
    val card: Color,
)

val LocalPatrolPalette = staticCompositionLocalOf {
    PatrolPalette(PatrolColors.Navy, PatrolColors.NavyAlt, PatrolColors.Card)
}

fun NoiseStatus.accent(): Color = when (this) {
    NoiseStatus.NORMAL -> PatrolColors.Green
    NoiseStatus.WARNING -> PatrolColors.Amber
    NoiseStatus.CRITICAL -> PatrolColors.Red
}

private val Mono = FontFamily.SansSerif

val PatrolTypography = Typography(
    displayLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 56.sp, letterSpacing = (-1).sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = 1.5.sp),
    titleLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = 1.sp),
    titleMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.6.sp),
    titleSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.5.sp),
    bodyLarge = TextStyle(fontFamily = Mono, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Mono, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Mono, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.2.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.2.sp),
    labelSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.4.sp),
)

@Composable
fun PatrolTheme(themeMode: ThemeMode = ThemeMode.NAVY, content: @Composable () -> Unit) {
    val palette = when (themeMode) {
        ThemeMode.NAVY -> PatrolPalette(PatrolColors.Navy, PatrolColors.NavyAlt, PatrolColors.Card)
        ThemeMode.AMOLED -> PatrolPalette(Color.Black, Color(0xFF05090F), Color(0xFF0B1A2B))
    }
    val scheme = darkColorScheme(
        primary = PatrolColors.Cyan,
        onPrimary = PatrolColors.Navy,
        secondary = PatrolColors.Blue,
        onSecondary = PatrolColors.TextPrimary,
        tertiary = PatrolColors.Green,
        error = PatrolColors.Red,
        onError = PatrolColors.TextPrimary,
        background = palette.background,
        onBackground = PatrolColors.TextPrimary,
        surface = palette.backgroundAlt,
        onSurface = PatrolColors.TextPrimary,
        surfaceVariant = palette.card,
        onSurfaceVariant = PatrolColors.TextSecondary,
        surfaceContainerHigh = palette.card,
        surfaceContainer = palette.backgroundAlt,
        outline = PatrolColors.TextSecondary.copy(alpha = 0.4f),
    )
    CompositionLocalProvider(LocalPatrolPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = PatrolTypography, content = content)
    }
}
