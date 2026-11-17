package com.dextral.toolkit.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFFFB300)

private val Light = lightColorScheme(
    primary = Color(0xFF12303F), onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE6F2), onPrimaryContainer = Color(0xFF001E2C),
    secondary = Color(0xFFB27D00),
    background = Color(0xFFF6F9FB), surface = Color(0xFFF6F9FB),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FCDEA), onPrimary = Color(0xFF00344A),
    primaryContainer = Color(0xFF184B63), onPrimaryContainer = Color(0xFFCFE6F2),
    secondary = Amber,
    background = Color(0xFF0E1417), surface = Color(0xFF0E1417),
)

@Composable
fun ToolkitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
