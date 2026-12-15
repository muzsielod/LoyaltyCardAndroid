// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

data class BrandStyle(val name: String, val colorArgb: Long)

object BrandCatalog {
    const val DEFAULT_COLOR: Long = 0xFF365F91L

    private val styles = listOf(
        BrandStyle("Lidl", 0xFF0050AAL),
        BrandStyle("Tesco", 0xFF00539FL),
        BrandStyle("Carrefour", 0xFF004E9BL),
        BrandStyle("Auchan", 0xFFD71920L),
        BrandStyle("Kaufland", 0xFFE10915L),
        BrandStyle("Penny", 0xFFCD1719L),
        BrandStyle("Spar", 0xFF00833EL),
        BrandStyle("Rossmann", 0xFFD71920L),
        BrandStyle("dm", 0xFFCC003DL),
        BrandStyle("Decathlon", 0xFF0072CEL),
        BrandStyle("IKEA", 0xFF0051BAL),
        BrandStyle("H&M", 0xFFE50010L),
        BrandStyle("Starbucks", 0xFF006241L),
        BrandStyle("MOL", 0xFF007A53L),
        BrandStyle("OMV", 0xFF005CA9L),
        BrandStyle("Shell", 0xFFE30613L),
        BrandStyle("eMAG", 0xFF005EB8L),
        BrandStyle("Altex", 0xFFED1C24L)
    )

    fun detect(text: String): BrandStyle? {
        val normalized = text.lowercase()
        return styles.firstOrNull { style -> normalized.contains(style.name.lowercase()) }
    }

    fun forName(name: String): BrandStyle? = detect(name)

    fun colors(): List<Long> = listOf(
        0xFF365F91L, 0xFF0050AAL, 0xFF00845AL, 0xFFB63D45L,
        0xFF7A4E9BL, 0xFFD17A22L, 0xFF333B49L, 0xFF007B83L,
        0xFFB14D80L, 0xFF6B7651L
    )
}
