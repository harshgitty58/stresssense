package com.stresssense.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

// ── Material3 Dark Color Scheme ───────────────────────────────────────────────
private val DarkColorScheme = darkColorScheme(
    primary          = TealPrimary,
    secondary        = BluePrimary,
    tertiary         = StressLow,
    background       = Background,
    surface          = Surface,
    surfaceVariant   = Surface2,
    onBackground     = TextPrimary,
    onSurface        = TextPrimary,
    onPrimary        = Background,
    outline          = BorderColor,
)

@Composable
fun StressSenseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = AppTypography,
        content     = content,
    )
}
