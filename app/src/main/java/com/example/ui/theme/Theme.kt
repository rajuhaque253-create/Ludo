package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LudoRoyaleColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = RoyalNavyDark,
    primaryContainer = RoyalPlum,
    onPrimaryContainer = RoyalCream,
    secondary = LudoBlue,
    onSecondary = Color.White,
    secondaryContainer = RoyalCardElevated,
    onSecondaryContainer = RoyalCream,
    tertiary = LudoGreen,
    onTertiary = Color.White,
    background = RoyalNavyDark,
    onBackground = RoyalCream,
    surface = RoyalCardSurface,
    onSurface = RoyalCream,
    surfaceVariant = RoyalCardElevated,
    onSurfaceVariant = RoyalTextMuted,
    error = LudoRed,
    onError = Color.White,
    outline = Color(0xFF493D94)
)

@Composable
fun LudoRoyaleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LudoRoyaleColorScheme,
        typography = AppTypography,
        content = content
    )
}
