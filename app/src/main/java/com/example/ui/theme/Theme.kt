package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme =
    lightColorScheme(
        primary = TerbYellow,
        onPrimary = Color(0xFF0F172A),
        primaryContainer = TerbYellowContainer,
        onPrimaryContainer = Color(0xFF78350F),
        secondary = TerbEmerald,
        onSecondary = Color.White,
        secondaryContainer = TerbEmeraldContainer,
        onSecondaryContainer = Color(0xFF065F46),
        background = TerbWhiteBg,
        surface = TerbWhiteSurface,
        surfaceVariant = TerbWhiteSurfaceAlt,
        onBackground = TerbWhiteTextPrimary,
        onSurface = TerbWhiteTextPrimary,
        onSurfaceVariant = TerbWhiteTextSecondary,
        outline = TerbWhiteBorder,
        outlineVariant = Color(0xFFF1F5F9),
        tertiary = TerbEmerald,
        onTertiary = Color.White,
        tertiaryContainer = TerbEmeraldContainer,
        onTertiaryContainer = Color(0xFF065F46),
        error = TerbRed,
        onError = Color.White
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = TerbYellow,
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF332600),
        onPrimaryContainer = TerbYellow,
        secondary = TerbEmerald,
        onSecondary = Color.Black,
        background = TerbDarkBg,
        surface = TerbDarkSurface,
        surfaceVariant = TerbDarkCard,
        onBackground = TerbDarkTextPrimary,
        onSurface = TerbDarkTextPrimary,
        onSurfaceVariant = TerbDarkTextSecondary,
        outline = TerbDarkBorder,
        outlineVariant = Color(0xFF262630),
        tertiary = TerbEmerald,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFF064E3B),
        onTertiaryContainer = Color(0xFFA7F3D0),
        error = TerbRed,
        onError = Color.White
    )

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
