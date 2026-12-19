package com.dronerange.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TacticalColors = darkColorScheme(
    primary = Color(0xFF19B9D2),
    onPrimary = Color(0xFF001F25),
    primaryContainer = Color(0xFF123647),
    onPrimaryContainer = Color(0xFFD8F6FC),
    secondary = Color(0xFF70D8E8),
    onSecondary = Color(0xFF06252C),
    tertiary = Color(0xFF9C89C9),
    onTertiary = Color(0xFF1D1530),
    background = Color(0xFF08121B),
    surface = Color(0xFF101E2A),
    surfaceVariant = Color(0xFF1A2B39),
    onSurface = Color(0xFFE7F1F7),
    onSurfaceVariant = Color(0xFF9FB4C4),
    onBackground = Color(0xFFE7F1F7),
    outline = Color(0xFF365163)
)

@Composable
fun DroneRangeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TacticalColors, content = content)
}