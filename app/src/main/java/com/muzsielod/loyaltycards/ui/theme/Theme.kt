// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WalletColors = lightColorScheme(
    primary = Color(0xFF315D85),
    onPrimary = Color.White,
    secondary = Color(0xFF526477),
    background = Color(0xFFF6F7F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EDF2),
    error = Color(0xFFBA1A1A)
)

@Composable
fun LoyaltyWalletTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WalletColors,
        content = content
    )
}
