package com.example.todayvoiceplan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF41624A),
    onPrimary = Color.White,
    secondary = Color(0xFF64755B),
    background = Color(0xFFF7F5EE),
    surface = Color(0xFFFFFDF7),
    surfaceVariant = Color(0xFFECE9DF),
    onSurface = Color(0xFF23271F),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7D1AD),
    secondary = Color(0xFFC4CCA9),
    surface = Color(0xFF1E211C),
    background = Color(0xFF171A16),
)

@Composable
fun TodayPlanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}

