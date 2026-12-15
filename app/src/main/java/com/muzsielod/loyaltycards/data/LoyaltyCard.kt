// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

import org.json.JSONObject
import java.util.UUID

/**
 * Card data remains compatible with the original 0.1 JSON format.
 * The old "brand" JSON member is intentionally ignored; the card name is now the sole label.
 */
data class LoyaltyCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val barcodeValue: String = "",
    val barcodeFormat: String = "CODE_128",
    val colorArgb: Long = 0xFF365F91L,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L,
    val logoFile: String? = null,
    // Retained only to read and preserve legacy 0.1 imports; new UI no longer imports screenshots.
    val imageFile: String? = null
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("barcodeValue", barcodeValue)
        .put("barcodeFormat", barcodeFormat)
        .put("colorArgb", colorArgb)
        .put("usageCount", usageCount)
        .put("createdAt", createdAt)
        .put("lastOpenedAt", lastOpenedAt)
        .put("logoFile", logoFile)
        .put("imageFile", imageFile)

    companion object {
        fun fromJson(json: JSONObject): LoyaltyCard = LoyaltyCard(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name", "Loyalty card"),
            barcodeValue = json.optString("barcodeValue", ""),
            barcodeFormat = json.optString("barcodeFormat", "CODE_128"),
            colorArgb = json.optLong("colorArgb", 0xFF365F91L),
            usageCount = json.optInt("usageCount", 0).coerceAtLeast(0),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            lastOpenedAt = json.optLong("lastOpenedAt", 0L),
            logoFile = json.optString("logoFile").takeIf { it.isNotBlank() && it != "null" },
            imageFile = json.optString("imageFile").takeIf { it.isNotBlank() && it != "null" }
        )
    }
}
