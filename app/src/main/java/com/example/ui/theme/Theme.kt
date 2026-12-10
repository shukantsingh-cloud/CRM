package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val InfinityLightColorScheme = lightColorScheme(
    primary = Azure700,
    onPrimary = Color.White,
    primaryContainer = Azure50,
    onPrimaryContainer = Azure950,
    secondary = SolarRed,
    onSecondary = Color.White,
    secondaryContainer = SolarRedSoft,
    onSecondaryContainer = SolarRedDark,
    tertiary = Obsidian900,
    onTertiary = Color.White,
    tertiaryContainer = Slate100,
    onTertiaryContainer = Obsidian950,
    background = WashTopAzure,
    onBackground = Obsidian900,
    surface = Color.White,
    onSurface = Obsidian900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate300,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = SolarRedDark
)

val InfinityShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun InfinityHvacTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = InfinityLightColorScheme,
        typography = InfinityTypography,
        shapes = InfinityShapes,
        content = content
    )
}
