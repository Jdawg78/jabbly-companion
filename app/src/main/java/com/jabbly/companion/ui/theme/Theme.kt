package com.jabbly.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JabblyColorScheme = darkColorScheme(
    primary = JabblyPrimary,
    onPrimary = JabblyOnPrimary,
    primaryContainer = JabblyPrimaryContainer,
    onPrimaryContainer = JabblyOnPrimaryContainer,
    secondary = JabblySecondary,
    onSecondary = JabblyOnSecondary,
    secondaryContainer = JabblySecondaryContainer,
    onSecondaryContainer = JabblyOnSecondaryContainer,
    background = JabblyBackground,
    onBackground = JabblyOnSurface,
    surface = JabblySurface,
    onSurface = JabblyOnSurface,
    surfaceVariant = JabblySurfaceHigh,
    onSurfaceVariant = JabblyOnSurfaceVariant,
    outline = JabblyOutline,
    outlineVariant = JabblyOutlineVariant,
    error = JabblyError,
    onError = JabblyOnError,
)

@Composable
fun JabblyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JabblyColorScheme,
        typography = JabblyTypography,
        content = content,
    )
}
