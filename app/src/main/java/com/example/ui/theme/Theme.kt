package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EchoBeatColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = AmoledBlack,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = NeonMagenta,
    onSecondary = AmoledBlack,
    secondaryContainer = NeonMagentaDim,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = NeonPurpleDeep,
    onTertiaryContainer = TextPrimary,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = ConsoleNavyDark,
    onSurface = TextPrimary,
    surfaceVariant = ConsoleNavySurface,
    onSurfaceVariant = TextSecondary,
    outline = ConsoleBorderSubtle,
    error = RecRed,
    onError = TextPrimary
)

private val EchoBeatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EchoBeatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EchoBeatColorScheme,
        typography = EchoBeatTypography,
        shapes = EchoBeatShapes,
        content = content
    )
}
