package com.campusstays.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF3B3433)
val Tan = Color(0xFFD9A46C)
val Danger = Color(0xFFD9534F)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    secondary = Tan,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFF1E6DA),
    onSecondaryContainer = Ink,
    background = Color(0xFFF5F5F8),
    onBackground = Color(0xFF1D1B1C),
    surface = Color.White,
    onSurface = Color(0xFF1D1B1C),
    surfaceVariant = Color(0xFFEDEDF1),
    onSurfaceVariant = Color(0xFF6F6A69),
    outline = Color(0xFFE3E3E8),
    error = Danger,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFEDE5E0),
    onPrimary = Ink,
    secondary = Tan,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF4A3D33),
    onSecondaryContainer = Color(0xFFF1E6DA),
    background = Color(0xFF141213),
    onBackground = Color(0xFFEDE7E3),
    surface = Color(0xFF211E1F),
    onSurface = Color(0xFFEDE7E3),
    surfaceVariant = Color(0xFF2D292A),
    onSurfaceVariant = Color(0xFFB4ACA8),
    outline = Color(0xFF3A3536),
    error = Danger,
)

private val AppTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
    )
}

@Composable
fun CampusStaysTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
