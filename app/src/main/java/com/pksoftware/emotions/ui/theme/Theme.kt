package com.pksoftware.emotions.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// sert aussi pour le PDF, toujours en clair
internal val LightColorScheme = lightColorScheme(
    primary = Slate,
    onPrimary = Color.White,
    primaryContainer = SlateLight,
    onPrimaryContainer = Ink,
    secondary = Stone,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EAEE),
    onSecondaryContainer = Ink,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9EDF1),
    onSurfaceVariant = Stone,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFF0F3F6),
    surfaceContainerHighest = Color(0xFFE9EDF1),
    outline = Color(0xFFB7C1CB),
    outlineVariant = Line,
)

private val DarkColorScheme = darkColorScheme(
    primary = SlateDark,
    onPrimary = Night,
    primaryContainer = SlateDarkContainer,
    onPrimaryContainer = Fog,
    secondary = FogMuted,
    onSecondary = Night,
    secondaryContainer = NightVariant,
    onSecondaryContainer = Fog,
    background = Night,
    onBackground = Fog,
    surface = NightSurface,
    onSurface = Fog,
    surfaceVariant = NightVariant,
    onSurfaceVariant = FogMuted,
    surfaceContainer = NightSurface,
    surfaceContainerLow = NightSurface,
    surfaceContainerHigh = NightVariant,
    surfaceContainerHighest = Color(0xFF2B333B),
    outline = Color(0xFF4A5560),
    outlineVariant = Color(0xFF2E363E),
)

// medium : cartes, champs, boutons ; large : gros boutons Oui / Non
private val AppShapes = Shapes(
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun EvaluationDesEmotionsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
