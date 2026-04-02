package com.example.emojidodge

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SkyBlue = Color(0xFFE3F2FD)
private val DeepBlue = Color(0xFF1565C0)
private val OceanPrimary = Color(0xFF039BE5)
private val SunnyAccent = Color(0xFFFFB300)
private val Coral = Color(0xFFFF7043)

private val LightColors = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB3E5FC),
    onPrimaryContainer = Color(0xFF01579B),
    secondary = SunnyAccent,
    onSecondary = Color(0xFF3E2723),
    secondaryContainer = Color(0xFFFFECB3),
    onSecondaryContainer = Color(0xFF5D4037),
    tertiary = Coral,
    onTertiary = Color.White,
    background = SkyBlue,
    onBackground = DeepBlue,
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D47A1),
    surfaceVariant = Color(0xFFBBDEFB),
    onSurfaceVariant = Color(0xFF37474F),
    error = Color(0xFFD32F2F),
    onError = Color.White,
)

@Composable
fun App() {
    MaterialTheme(colorScheme = LightColors) {
        EmojiDodgeRoot()
    }
}
