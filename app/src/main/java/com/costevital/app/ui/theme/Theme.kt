package com.costevital.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E6B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2F1CF),
    onPrimaryContainer = Color(0xFF002113),
    secondary = Color(0xFF4F6355),
    secondaryContainer = Color(0xFFD2E8D7),
    onSecondaryContainer = Color(0xFF0C1F14),
    background = Color(0xFFF7FBF6),
    surface = Color(0xFFF7FBF6),
    surfaceContainer = Color(0xFFEBEFEA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF97D7B4),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF145137),
    onPrimaryContainer = Color(0xFFB2F1CF),
    secondary = Color(0xFFB6CCBA),
    secondaryContainer = Color(0xFF374B3E),
    onSecondaryContainer = Color(0xFFD2E8D7),
)

@Composable
fun CosteVitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
