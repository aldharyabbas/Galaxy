package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DeepSpaceColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = SpaceVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = NebulaViolet,
    onSecondary = TextPrimary,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = SolarGold,
    onTertiary = SpaceVoid,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = SolarGold,
    background = SpaceVoid,
    onBackground = TextPrimary,
    surface = SpaceSurface,
    onSurface = TextPrimary,
    surfaceVariant = SpaceSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SpaceOutline,
    error = AlertRed,
    onError = Color.White
)

@Composable
fun GalaxyGuardianTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeepSpaceColorScheme,
        typography = Typography,
        content = content
    )
}
