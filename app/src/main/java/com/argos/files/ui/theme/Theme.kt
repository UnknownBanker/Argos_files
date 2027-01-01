package com.argos.files.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ArgosLightColors = lightColorScheme(
    primary = Color(0xFF2457D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EEFF),
    onPrimaryContainer = Color(0xFF102B69),
    secondary = Color(0xFF53627A),
    onSecondary = Color.White,
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFF0F3F8),
    onSurfaceVariant = Color(0xFF667085),
    outline = Color(0xFFDCE2EC)
)

@Composable
fun ArgosFilesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArgosLightColors,
        content = content
    )
}
