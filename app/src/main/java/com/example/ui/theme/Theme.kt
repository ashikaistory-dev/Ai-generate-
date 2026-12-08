package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

private val StudyFlowDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextWhite,
    primaryContainer = DeepViolet,
    onPrimaryContainer = TextWhite,
    secondary = SkyCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = TextWhite,
    tertiary = LuminousViolet,
    onTertiary = TextWhite,
    background = MidnightNavy,
    onBackground = TextWhite,
    surface = DeepNavy,
    onSurface = TextWhite,
    surfaceVariant = CardNavy,
    onSurfaceVariant = TextMutedSlate,
    surfaceContainer = CardNavy,
    surfaceContainerHigh = ElevatedNavy,
    outline = OutlineNavy,
    error = ErrorRose,
    onError = MidnightNavy
)

private val StudyFlowLightColorScheme = lightColorScheme(
    primary = LightPrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = LightSecondaryCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = LuminousViolet,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    error = PriorityHigh,
    onError = Color.White
)

private val StudyFlowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyFlowTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) StudyFlowDarkColorScheme else StudyFlowLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyFlowTypography,
        shapes = StudyFlowShapes,
        content = content
    )
}
