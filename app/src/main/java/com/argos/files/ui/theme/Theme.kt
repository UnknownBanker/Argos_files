package com.argos.files.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val ArgosLightColors = lightColorScheme(
    primary = Color(0xFF315CDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EDFF),
    onPrimaryContainer = Color(0xFF142B70),
    secondary = Color(0xFF52627D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EDF7),
    onSecondaryContainer = Color(0xFF202D43),
    tertiary = Color(0xFF087E78),
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFF0F3F8),
    onSurfaceVariant = Color(0xFF66738A),
    surfaceContainer = Color(0xFFFAFBFF),
    surfaceContainerHigh = Color(0xFFEEF2F8),
    outline = Color(0xFFD8DFEA),
    outlineVariant = Color(0xFFE4E9F1),
    error = Color(0xFFBA1A1A)
)

private val ArgosDarkColors = darkColorScheme(
    primary = Color(0xFFA9BAFF),
    onPrimary = Color(0xFF172D78),
    primaryContainer = Color(0xFF293F83),
    onPrimaryContainer = Color(0xFFE6EAFF),
    secondary = Color(0xFFBBC7DF),
    onSecondary = Color(0xFF293548),
    secondaryContainer = Color(0xFF344157),
    onSecondaryContainer = Color(0xFFE1E8F6),
    tertiary = Color(0xFF72D4C9),
    onTertiary = Color(0xFF003733),
    background = Color(0xFF0D121B),
    onBackground = Color(0xFFE8ECF4),
    surface = Color(0xFF151C28),
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF252E3C),
    onSurfaceVariant = Color(0xFFABB6C8),
    surfaceContainer = Color(0xFF1A2330),
    surfaceContainerHigh = Color(0xFF222D3B),
    outline = Color(0xFF465367),
    outlineVariant = Color(0xFF344052),
    error = Color(0xFFFFB4AB)
)

private val ArgosTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
)

@Composable
fun ArgosFilesTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ArgosDarkColors else ArgosLightColors,
        typography = ArgosTypography,
        shapes = Shapes(),
        content = content
    )
}
