package com.moviecatalog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Dark only, no dynamic color: amber is the app identity (DESIGN.md section 1).
private val MovieColorScheme = darkColorScheme(
    primary = Marquee,
    onPrimary = MarqueeInk,
    primaryContainer = Velvet,
    onPrimaryContainer = Paper,
    secondary = Marquee,
    onSecondary = MarqueeInk,
    secondaryContainer = Velvet,
    onSecondaryContainer = Paper,
    tertiary = Marquee,
    onTertiary = MarqueeInk,
    tertiaryContainer = Velvet,
    onTertiaryContainer = Paper,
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
    // Snackbars use the inverse roles: Velvet keeps the amber action readable (Marquee on Paper is not).
    inverseSurface = Velvet,
    inverseOnSurface = Paper,
    inversePrimary = Marquee,
    scrim = Ink,
    outline = Seam,
    outlineVariant = Seam,
    error = Ember,
    onError = Ink,
    errorContainer = Velvet,
    onErrorContainer = Ember,
    // Tonal elevation tints toward Ink, so surfaces never pick up the default purple.
    surfaceTint = Ink,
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
