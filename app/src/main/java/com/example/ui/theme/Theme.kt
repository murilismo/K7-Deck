package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CrimsonDarkColorScheme = darkColorScheme(
    primary = CrimsonGlow,
    onPrimary = Color.White,
    secondary = CrimsonCore,
    onSecondary = Color.White,
    tertiary = VuWarmPeak,
    background = DeckPitchBlack,
    onBackground = DeckTextPrimary,
    surface = DeckChassisDark,
    onSurface = DeckTextPrimary,
    surfaceVariant = DeckPanelSurface,
    onSurfaceVariant = DeckTextSecondary,
    outline = DeckBorderSubtle,
)

@Composable
fun K7DeckTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CrimsonDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
