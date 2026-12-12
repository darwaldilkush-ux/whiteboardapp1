package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0B1F4D),
    primaryContainer = CobaltDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AmberAccent,
    onSecondary = Color(0xFF2E2200),
    tertiary = EmeraldChalk,
    onTertiary = Color.White,
    background = Color(0xFF11131A),
    onBackground = Color(0xFFF1F5F9),
    surface = SlateDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateCard,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF383E4E),
    error = CoralRecord,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltLight,
    onPrimaryContainer = CobaltDark,
    secondary = AmberDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = EmeraldChalk,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = SurfaceLight,
    onBackground = Color(0xFF0F172A),
    surface = SurfaceCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = SlateMuted,
    outline = OutlineSubtle,
    error = CoralRecord,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
