package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DesiDarkColorScheme = darkColorScheme(
    primary = SaffronFlame,
    onPrimary = Color(0xFF1A0D00),
    primaryContainer = Color(0xFF5C2B00),
    onPrimaryContainer = CreamPaper,
    secondary = MarigoldGold,
    onSecondary = Color(0xFF221600),
    secondaryContainer = Color(0xFF4F3800),
    onSecondaryContainer = CreamPaper,
    tertiary = AutoEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF0D442B),
    onTertiaryContainer = Color(0xFFB5F5D5),
    background = DeepDusk,
    onBackground = CreamPaper,
    surface = WarmCharcoal,
    onSurface = CreamPaper,
    surfaceVariant = ElevatedCardDark,
    onSurfaceVariant = WarmSand,
    outline = Color(0xFF6B5A4E),
    error = FuelDanger,
    onError = Color.White
)

@Composable
fun DesiClimbTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DesiDarkColorScheme,
        typography = DesiTypography,
        content = content
    )
}
