// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.muzsielod.loyaltycards.ui.WalletApp
import com.muzsielod.loyaltycards.ui.theme.LoyaltyWalletTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferences = getSharedPreferences("wallet-settings", MODE_PRIVATE)
        var darkTheme by mutableStateOf(preferences.getBoolean("dark-mode", false))

        setContent {
            LoyaltyWalletTheme(darkTheme = darkTheme) {
                WalletApp(
                    darkMode = darkTheme,
                    onDarkModeChange = { enabled ->
                        darkTheme = enabled
                        preferences.edit().putBoolean("dark-mode", enabled).apply()
                    },
                    onExit = { finish() }
                )
            }
        }
    }
}
