package com.argos.files.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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

private val ArgosDarkColors = darkColorScheme(
    primary = Color(0xFF9DB5FF),
    onPrimary = Color(0xFF102B69),
    primaryContainer = Color(0xFF263D75),
    onPrimaryContainer = Color(0xFFE4EAFF),
    secondary = Color(0xFFB8C5DD),
    onSecondary = Color(0xFF293548),
    background = Color(0xFF10141D),
    onBackground = Color(0xFFE8ECF4),
    surface = Color(0xFF171D28),
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF252D3A),
    onSurfaceVariant = Color(0xFFAAB4C5),
    outline = Color(0xFF3B4657)
)

@Composable
fun ArgosFilesTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ArgosDarkColors else ArgosLightColors,
        content = content
    )
}
