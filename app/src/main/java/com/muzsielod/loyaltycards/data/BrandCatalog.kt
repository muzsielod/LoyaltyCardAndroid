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
        BrandStyle("C&A", 0xFF003B71L, aliases = listOf("C & A")),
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

        // Logo and automatic brand styling must only use an exact brand or alias match.
        // Partial matches belong in the editor autocomplete, not in card rendering.
        return romanianBrands.firstOrNull { brand ->
            (listOf(brand.name) + brand.aliases).any { alias ->
                normalized(alias) == candidate
            }
        }
    }

    // 32 general-purpose colours, sorted by relative luminance from darkest to lightest.
    fun colors(): List<Long> = listOf(
        0xFF000000L, // Black
        0xFF212121L,
        0xFF3E2723L,
        0xFF263238L,
        0xFF4A148CL,
        0xFF7F0000L,
        0xFF283593L,
        0xFF424242L,
        0xFF004D40L,
        0xFF880E4FL,
        0xFF5D4037L,
        0xFF0D47A1L,
        0xFF5E35B1L,
        0xFF1B5E20L,
        0xFF006064L,
        0xFF8E24AAL,
        0xFFB71C1CL,
        0xFFC2185BL,
        0xFFBF360CL,
        0xFF7E57C2L,
        0xFFD32F2FL,
        0xFF827717L,
        0xFF00897BL,
        0xFF558B2FL,
        0xFFE65100L,
        0xFF1E88E5L,
        0xFFF06292L,
        0xFF00ACC1L,
        0xFFF57F17L,
        0xFF90CAF9L,
        0xFFFDD835L, // Yellow
        0xFFFFFFFFL  // White
    )
}
