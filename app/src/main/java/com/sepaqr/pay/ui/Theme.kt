package com.sepaqr.pay.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF13408B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE4F7),
    onPrimaryContainer = Color(0xFF0A2550),
    secondary = Color(0xFF3F5C8A),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF1B1F27),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1F27),
    surfaceVariant = Color(0xFFE6EAF2),
    onSurfaceVariant = Color(0xFF444B58),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAEC6FF),
    onPrimary = Color(0xFF0A2550),
    primaryContainer = Color(0xFF1B3A6B),
    onPrimaryContainer = Color(0xFFDCE4F7),
    secondary = Color(0xFFB8C7E6),
    onSecondary = Color(0xFF1B1F27),
    background = Color(0xFF11141A),
    onBackground = Color(0xFFE3E6ED),
    surface = Color(0xFF181C23),
    onSurface = Color(0xFFE3E6ED),
    surfaceVariant = Color(0xFF2A303A),
    onSurfaceVariant = Color(0xFFC2C8D4),
    error = Color(0xFFF2B8B5),
)

@Composable
fun SepaQrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
