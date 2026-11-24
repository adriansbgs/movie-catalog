package com.moviecatalog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Dark only, no dynamic color: amber is the app identity (DESIGN.md section 1).
private val MovieColorScheme = darkColorScheme(
    primary = Marquee,
    onPrimary = MarqueeInk,
    secondary = Marquee,
    onSecondary = MarqueeInk,
    tertiary = Marquee,
    onTertiary = MarqueeInk,
    background = Ink,
    onBackground = Paper,
    surface = Ink,
    onSurface = Paper,
    surfaceVariant = Velvet,
    onSurfaceVariant = Dust,
    surfaceBright = Velvet,
    surfaceDim = Ink,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Lobby,
    surfaceContainer = Lobby,
    surfaceContainerHigh = Velvet,
    surfaceContainerHighest = Velvet,
    inverseSurface = Paper,
    inverseOnSurface = Ink,
    inversePrimary = Marquee,
    scrim = Ink,
    outline = Seam,
    outlineVariant = Seam,
    error = Ember,
)

@Composable
fun MovieCatalogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MovieColorScheme,
        typography = Typography,
        shapes = MovieShapes,
        content = content,
    )
}
