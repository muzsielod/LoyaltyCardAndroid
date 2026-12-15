// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightWalletColors = lightColorScheme(
    primary = Color(0xFF315D85),
    onPrimary = Color.White,
    secondary = Color(0xFF526477),
    background = Color(0xFFF6F7F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EDF2),
    error = Color(0xFFBA1A1A)
)

private val DarkWalletColors = darkColorScheme(
    primary = Color(0xFF9CCBFA),
    onPrimary = Color(0xFF003354),
    secondary = Color(0xFFB7C9DA),
    background = Color(0xFF101418),
    surface = Color(0xFF171D22),
    surfaceVariant = Color(0xFF29343D),
    onSurface = Color(0xFFE3EAF0),
    onSurfaceVariant = Color(0xFFB9C5CF),
    error = Color(0xFFFFB4AB)
)

@Composable
fun LoyaltyWalletTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkWalletColors else LightWalletColors,
        content = content
    )
}
