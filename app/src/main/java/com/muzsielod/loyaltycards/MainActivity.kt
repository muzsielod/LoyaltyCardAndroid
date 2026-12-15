// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.muzsielod.loyaltycards.ui.WalletApp
import com.muzsielod.loyaltycards.ui.theme.LoyaltyWalletTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LoyaltyWalletTheme {
                WalletApp()
            }
        }
    }
}
