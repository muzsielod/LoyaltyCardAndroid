// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

data class BrandStyle(
    val name: String,
    val colorArgb: Long,
    val logoAsset: String? = null,
    val aliases: List<String> = emptyList()
)

object BrandCatalog {
    const val DEFAULT_COLOR: Long = 0xFF365F91L

    val romanianBrands: List<BrandStyle> = listOf(
        BrandStyle("Lidl", 0xFF0050AAL, "lidl", listOf("Lidl Plus")),
        BrandStyle("Kaufland", 0xFFE10915L, "kaufland", listOf("Kaufland Card XTRA", "Kaufland Card")),
        BrandStyle("Carrefour", 0xFF004E9BL, "carrefour", listOf("Carrefour Act for Good")),
        BrandStyle("Auchan", 0xFFD71920L, "auchan", listOf("My Auchan", "Auchan MyCLUB")),
        BrandStyle("PENNY", 0xFFCD1719L, "penny", listOf("Penny Card")),
        BrandStyle("Mega Image", 0xFFDC1E35L, null, listOf("Connect")),
        BrandStyle("Profi", 0xFFCE2028L),
        BrandStyle("METRO", 0xFF005CA9L, "metro", listOf("Metro Chef")),
        BrandStyle("Selgros", 0xFF008A4B),
        BrandStyle("Shop&Go", 0xFF007A53L),
        BrandStyle("La Doi Pași", 0xFF126A45L, null, listOf("LaDoiPasi")),
        BrandStyle("Froo", 0xFF29235C),
        BrandStyle("Rompetrol", 0xFFE30613L),
        BrandStyle("Petrom", 0xFF008A5B),
        BrandStyle("OMV", 0xFF005CA9L),
        BrandStyle("MOL", 0xFF007A53L, null, listOf("MOL Move")),
        BrandStyle("Lukoil", 0xFFDA251D),
        BrandStyle("SOCAR", 0xFF0067A5),
        BrandStyle("Dr. Max", 0xFFDF0031L, null, listOf("Dr Max")),
        BrandStyle("Catena", 0xFF00844A),
        BrandStyle("Help Net", 0xFF0095D9),
        BrandStyle("Farmacia Tei", 0xFF6E3A8A),
        BrandStyle("dm", 0xFFCC003DL, "dm"),
        BrandStyle("Rossmann", 0xFFD71920L),
        BrandStyle("Dedeman", 0xFF008B45),
        BrandStyle("Leroy Merlin", 0xFF78BE20),
        BrandStyle("IKEA", 0xFF0051BAL, "ikea", listOf("IKEA Family")),
        BrandStyle("eMAG", 0xFF005EB8L),
        BrandStyle("Altex", 0xFFED1C24L),
        BrandStyle("Flanco", 0xFFEF7D00),
        BrandStyle("Decathlon", 0xFF0072CEL),
        BrandStyle("Pepco", 0xFFE6007E),
        BrandStyle("Sinsay", 0xFF1E1E1E),
        BrandStyle("Deichmann", 0xFFDA291C),
        BrandStyle("CCC", 0xFF111111L, "ccc"),
        BrandStyle("H&M", 0xFFE50010L, null, listOf("Hennes & Mauritz")),
        BrandStyle("Starbucks", 0xFF006241L, "starbucks"),
        BrandStyle("5 to go", 0xFF8A6500L),
        BrandStyle("McDonald's", 0xFFDA291CL, "mcdonalds", listOf("McDonalds", "McDonald's App")),
        BrandStyle("KFC", 0xFFC8102E, "kfc")
    )

    private fun normalized(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }

    fun forName(name: String): BrandStyle? {
        val candidate = normalized(name)
        if (candidate.isBlank()) return null
        return romanianBrands.firstOrNull { brand ->
            val names = listOf(brand.name) + brand.aliases
            names.any { alias ->
                val key = normalized(alias)
                candidate == key || candidate.startsWith(key) || key.startsWith(candidate)
            }
        }
    }

    fun colors(): List<Long> = listOf(
        0xFF365F91L, 0xFF0050AAL, 0xFF00539FL, 0xFF00845AL,
        0xFFB63D45L, 0xFF7A4E9BL, 0xFFD17A22L, 0xFF333B49L,
        0xFF007B83L, 0xFFB14D80L, 0xFF6B7651L, 0xFFDA291CL,
        0xFF007A53L, 0xFF004E9BL, 0xFFE10915L, 0xFFDC1E35L,
        0xFF008B45L, 0xFF0067A5L, 0xFF005CA9L, 0xFF78BE20L,
        0xFFE6007EL, 0xFF1E1E1EL, 0xFFEF7D00L, 0xFF6E3A8AL,
        0xFF0095D9L, 0xFF8A6500L, 0xFFDA251DL, 0xFFCC003DL,
        0xFF006241L, 0xFFC8102EL, 0xFF009B77L, 0xFF6842A6L
    )
}
