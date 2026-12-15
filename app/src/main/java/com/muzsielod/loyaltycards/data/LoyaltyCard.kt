// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

import org.json.JSONObject
import java.util.UUID

data class LoyaltyCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brand: String = "",
    val barcodeValue: String = "",
    val barcodeFormat: String = "CODE_128",
    val colorArgb: Long = 0xFF365F91L,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L,
    val imageFile: String? = null
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("brand", brand)
        .put("barcodeValue", barcodeValue)
        .put("barcodeFormat", barcodeFormat)
        .put("colorArgb", colorArgb)
        .put("usageCount", usageCount)
        .put("createdAt", createdAt)
        .put("lastOpenedAt", lastOpenedAt)
        .put("imageFile", imageFile)

    companion object {
        fun fromJson(json: JSONObject): LoyaltyCard = LoyaltyCard(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name", "Loyalty card"),
            brand = json.optString("brand", ""),
            barcodeValue = json.optString("barcodeValue", ""),
            barcodeFormat = json.optString("barcodeFormat", "CODE_128"),
            colorArgb = json.optLong("colorArgb", 0xFF365F91L),
            usageCount = json.optInt("usageCount", 0).coerceAtLeast(0),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            lastOpenedAt = json.optLong("lastOpenedAt", 0L),
            imageFile = json.optString("imageFile").takeIf { it.isNotBlank() && it != "null" }
        )
    }
}
