package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = EmeraldNeon,
    onPrimary = TextOnEmerald,
    primaryContainer = EmeraldGlow,
    onPrimaryContainer = EmeraldBright,
    secondary = VioletIris,
    onSecondary = TextOnViolet,
    secondaryContainer = VioletDeep,
    onSecondaryContainer = VioletBright,
    tertiary = CyanPulse,
    onTertiary = TextOnEmerald,
    tertiaryContainer = CyanDeep,
    onTertiaryContainer = CyanPulse,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ObsidianStroke,
    outline = ObsidianStroke,
    outlineVariant = ObsidianStrokeBright,
    error = CoralAlert,
    onError = ObsidianVoid,
    errorContainer = CoralDeep,
    onErrorContainer = CoralAlert
)

val NovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}
