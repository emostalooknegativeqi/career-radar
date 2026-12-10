package com.careeradar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF10233F),
    secondary = Color(0xFFC0C8D6),
    onSecondary = Color(0xFF2A3040),
    tertiary = Color(0xFF6DD7B0),
    background = Color(0xFF0F1319),
    onBackground = Color(0xFFE3E8F0),
    surface = Color(0xFF171D26),
    onSurface = Color(0xFFE3E8F0),
    surfaceVariant = Color(0xFF212936),
    error = Color(0xFFFFB4AB)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2B5CAD),
    onPrimary = Color.White,
    secondary = Color(0xFF5B6B84),
    onSecondary = Color.White,
    tertiary = Color(0xFF147A5C),
    background = Color(0xFFF6F8FB),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE8EDF4)
)

@Composable
fun CareerRadarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
