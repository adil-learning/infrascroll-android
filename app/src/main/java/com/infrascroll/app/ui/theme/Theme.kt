package com.infrascroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val InfraColorScheme = darkColorScheme(
    primary = Brand,
    onPrimary = OnBrand,
    secondaryContainer = SurfaceRaised,
    onSecondaryContainer = TextPrimary,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceContainer = Surface,
    surfaceVariant = SurfaceRaised,
    onSurfaceVariant = TextSecondary,
    error = Wrong
)

/** Always dark, so the feed looks the same on every phone. */
@Composable
fun InfraScrollTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = InfraColorScheme, typography = Typography, content = content)
}
