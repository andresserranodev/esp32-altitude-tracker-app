package com.puzzlebench.ai.altitudtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.puzzlebench.ai.altitudtracker.data.AlertLevel

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F5F7A),
    onPrimary = Color.White,
    background = Color(0xFFF6F8F9),
    surface = Color(0xFFF6F8F9),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE6ECEF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CCFEC),
    onPrimary = Color(0xFF003546),
    background = Color(0xFF101416),
    surface = Color(0xFF101416),
    surfaceContainer = Color(0xFF1C2225),
    surfaceContainerHigh = Color(0xFF262D31),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}

data class LevelColors(val container: Color, val content: Color)

/** Colors of the requirement: green, blue, yellow, orange and red. */
fun levelColors(level: AlertLevel?): LevelColors = when (level) {
    AlertLevel.OK -> LevelColors(Color(0xFF2E7D32), Color.White)
    AlertLevel.INFO -> LevelColors(Color(0xFF1565C0), Color.White)
    AlertLevel.CAUTION -> LevelColors(Color(0xFFFBC02D), Color(0xFF211A00))
    AlertLevel.HIGH_RISK -> LevelColors(Color(0xFFF57C00), Color(0xFF1F0E00))
    AlertLevel.CRITICAL -> LevelColors(Color(0xFFB71C1C), Color.White)
    null -> LevelColors(Color(0xFF546E7A), Color.White)
}
