// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

@Composable
fun BarcodeGraphic(value: String, format: String) {
    val bitmap = remember(value, format) {
        runCatching {
            val zxingFormat = runCatching { BarcodeFormat.valueOf(format) }
                .getOrDefault(BarcodeFormat.CODE_128)
            val square = zxingFormat == BarcodeFormat.QR_CODE ||
                zxingFormat == BarcodeFormat.AZTEC ||
                zxingFormat == BarcodeFormat.DATA_MATRIX
            val width = if (square) 300 else 720
            val height = if (square) 300 else 190
            val matrix = MultiFormatWriter().encode(
                value,
                zxingFormat,
                width,
                height,
                mapOf(EncodeHintType.MARGIN to 12)
            )
            val pixels = IntArray(matrix.width * matrix.height) { index ->
                val x = index % matrix.width
                val y = index / matrix.width
                if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
            } to square
        }.getOrNull()
    }

    if (bitmap != null) {
        val image = bitmap.first.asImageBitmap()
        if (bitmap.second) {
            Image(
                bitmap = image,
                contentDescription = "Card barcode",
                modifier = Modifier.size(240.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Image(
                bitmap = image,
                contentDescription = "Card barcode",
                modifier = Modifier.fillMaxWidth().height(116.dp),
                contentScale = ContentScale.FillBounds
            )
        }
    }
}
