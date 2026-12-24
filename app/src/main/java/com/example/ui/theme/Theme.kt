package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonPopColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = NeonCyanDeep,
    onPrimaryContainer = TextPrimary,
    secondary = NeonPink,
    onSecondary = TextPrimary,
    secondaryContainer = NeonPinkDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonGold,
    onTertiary = ObsidianVoid,
    tertiaryContainer = NeonGoldDeep,
    onTertiaryContainer = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianElevated,
    outline = ObsidianStroke,
    outlineVariant = ObsidianStroke.copy(alpha = 0.6f),
    error = NeonCoral,
    onError = ObsidianVoid
)

val NeonPopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NeonPopTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonPopColorScheme,
        typography = AppTypography,
        shapes = NeonPopShapes,
        content = content
    )
}
