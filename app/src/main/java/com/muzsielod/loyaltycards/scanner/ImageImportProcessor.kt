// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.scanner

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImageScanResult(
    val barcodeValue: String?,
    val barcodeFormat: String,
    val recognizedText: String,
    val numberCandidate: String?
)

object ImageImportProcessor {
    suspend fun analyze(context: Context, uri: Uri): ImageScanResult = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        val barcodeScanner = BarcodeScanning.getClient()
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            val barcode = runCatching {
                Tasks.await(barcodeScanner.process(image))
                    .firstOrNull { !it.rawValue.isNullOrBlank() }
            }.getOrNull()

            val text = runCatching { Tasks.await(recognizer.process(image)).text }.getOrDefault("")
            val rawCode = barcode?.rawValue
            val code = rawCode ?: findNumberCandidate(text)

            ImageScanResult(
                barcodeValue = rawCode,
                barcodeFormat = barcode?.format?.toStoredFormat() ?: if (code != null) "CODE_128" else "",
                recognizedText = text,
                numberCandidate = if (rawCode == null) code else null
            )
        } finally {
            barcodeScanner.close()
            recognizer.close()
        }
    }

    private fun findNumberCandidate(text: String): String? {
        val flattened = text.replace('\n', ' ').replace('\r', ' ')
        val alphanumeric = Regex("(?<![A-Z0-9])[A-Z0-9][A-Z0-9 -]{5,28}[A-Z0-9](?![A-Z0-9])", RegexOption.IGNORE_CASE)
            .findAll(flattened)
            .map { it.value.replace(Regex("[^A-Za-z0-9]"), "") }
            .firstOrNull { candidate -> candidate.length in 8..30 && candidate.count(Char::isDigit) >= 6 }
        if (alphanumeric != null) return alphanumeric

        return Regex("\\d{8,20}")
            .findAll(flattened)
            .map { it.value }
            .maxByOrNull { it.length }
    }

    fun formatName(format: Int): String = when (format) {
        Barcode.FORMAT_CODE_128 -> "CODE_128"
        Barcode.FORMAT_CODE_39 -> "CODE_39"
        Barcode.FORMAT_CODE_93 -> "CODE_93"
        Barcode.FORMAT_CODABAR -> "CODABAR"
        Barcode.FORMAT_EAN_13 -> "EAN_13"
        Barcode.FORMAT_EAN_8 -> "EAN_8"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_UPC_A -> "UPC_A"
        Barcode.FORMAT_UPC_E -> "UPC_E"
        Barcode.FORMAT_QR_CODE -> "QR_CODE"
        Barcode.FORMAT_PDF417 -> "PDF_417"
        Barcode.FORMAT_AZTEC -> "AZTEC"
        Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
        else -> "CODE_128"
    }

    private fun Int.toStoredFormat(): String = formatName(this)
}
