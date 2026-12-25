package com.training.trackplanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF1854D2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDEEAFF),
    onPrimaryContainer = Color(0xFF0E3988),
    secondary = Color(0xFF006C59),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7F5EB),
    onSecondaryContainer = Color(0xFF005344),
    tertiary = Color(0xFF895000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFECCF),
    onTertiaryContainer = Color(0xFF663900),
    background = Color(0xFFF3F6FA),
    onBackground = Color(0xFF142139),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF142139),
    surfaceVariant = Color(0xFFECF1F7),
    onSurfaceVariant = Color(0xFF50617A),
    outline = Color(0xFF687990),
    outlineVariant = Color(0xFFD9E2EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF9FBFE),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF132341),
    inverseOnSurface = Color(0xFFF0F5FF),
    inversePrimary = Color(0xFFA8C8FF),
    surfaceTint = Color(0xFF1854D2)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DC1FF),
    onPrimary = Color(0xFF062B68),
    primaryContainer = Color(0xFF1C3C72),
    onPrimaryContainer = Color(0xFFDCEAFF),
    secondary = Color(0xFF62DEC0),
    onSecondary = Color(0xFF00382D),
    secondaryContainer = Color(0xFF123F39),
    onSecondaryContainer = Color(0xFFA6F6DD),
    tertiary = Color(0xFFFFB963),
    onTertiary = Color(0xFF462A00),
    tertiaryContainer = Color(0xFF503714),
    onTertiaryContainer = Color(0xFFFFE2B1),
    background = Color(0xFF0C121D),
    onBackground = Color(0xFFF0F5FF),
    surface = Color(0xFF161E2E),
    onSurface = Color(0xFFF0F5FF),
    surfaceVariant = Color(0xFF222F45),
    onSurfaceVariant = Color(0xFFB5C3DB),
    outline = Color(0xFF8E9DB7),
    outlineVariant = Color(0xFF33435C),
    surfaceContainerLowest = Color(0xFF101725),
    surfaceContainerLow = Color(0xFF161E2E),
    surfaceContainer = Color(0xFF192335),
    surfaceContainerHigh = Color(0xFF1B273B),
    surfaceContainerHighest = Color(0xFF1E2A40),
    inverseSurface = Color(0xFFE5EDFF),
    inverseOnSurface = Color(0xFF152139),
    inversePrimary = Color(0xFF1854D2),
    surfaceTint = Color(0xFF9DC1FF)
)

private val BaseTypography = Typography()

private val AppTypography = BaseTypography.copy(
    headlineMedium = BaseTypography.headlineMedium.copy(
        fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, lineHeight = 35.sp
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(
        fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum"
    ),
    titleLarge = BaseTypography.titleLarge.copy(
        fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, fontSize = 21.sp, lineHeight = 28.sp
    ),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleSmall = BaseTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(letterSpacing = 0.sp, lineHeight = 21.sp),
    bodySmall = BaseTypography.bodySmall.copy(letterSpacing = 0.sp, lineHeight = 18.sp)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun TrainingTrackPlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors: ColorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
