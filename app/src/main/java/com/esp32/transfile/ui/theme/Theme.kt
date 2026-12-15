package com.esp32.transfile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0B1220)
val Surface1 = Color(0xFF141C2B)
val Surface2 = Color(0xFF1C2740)
val PrimaryColor = Color(0xFF4FC3F7)
val AccentColor = Color(0xFF81C784)
val DangerColor = Color(0xFFEF5350)
val WarnColor = Color(0xFFFFB74D)
val TextMain = Color(0xFFE6EDF7)
val TextDim = Color(0xFF93A4BF)
val OutlineColor = Color(0xFF2A3A57)

private val DarkScheme = darkColorScheme(
    primary = PrimaryColor,
    onPrimary = Color(0xFF04202E),
    secondary = AccentColor,
    onSecondary = Color(0xFF06210C),
    background = Bg,
    onBackground = TextMain,
    surface = Surface1,
    onSurface = TextMain,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextDim,
    error = DangerColor,
    onError = Color(0xFF2A0606),
    outline = OutlineColor
)

@Composable
fun TransFileTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
