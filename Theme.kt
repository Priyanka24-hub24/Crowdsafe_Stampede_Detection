package com.example.crowdsafepro.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 🎨 Custom Color Palette
val SageGreen = Color(0xFF96A78D)  // #96A78D
val LightSage = Color(0xFFB6CEB4)  // #B6CEB4
val PaleGreen = Color(0xFFD9E9CF)  // #D9E9CF
val LightGray = Color(0xFFF0F0F0)  // #F0F0F0

// ✅ Light theme color scheme
private val LightColors = lightColorScheme(
    primary = SageGreen,
    secondary = LightSage,
    tertiary = PaleGreen,
    background = LightGray,
    surface = LightGray,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = Color.Black,
    onSurface = Color.Black
)

@Composable
fun CrowdSafeProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        content = content
    )
}
