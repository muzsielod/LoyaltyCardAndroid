// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class CardStore(private val context: Context) {
    private val cardsFile = File(context.filesDir, "loyalty-cards.json")
    private val imagesDir = File(context.filesDir, "card-images").apply { mkdirs() }

    fun load(): List<LoyaltyCard> = runCatching {
        if (!cardsFile.exists()) return emptyList()
        val array = JSONArray(cardsFile.readText(Charsets.UTF_8))
        buildList {
            for (index in 0 until array.length()) {
                runCatching { add(LoyaltyCard.fromJson(array.getJSONObject(index))) }
            }
        }
    }.getOrDefault(emptyList())

    fun save(cards: List<LoyaltyCard>) {
        val array = JSONArray()
        cards.forEach { array.put(it.toJson()) }
        val temporary = File(context.filesDir, "loyalty-cards.json.tmp")
        temporary.writeText(array.toString(2), Charsets.UTF_8)
        if (!temporary.renameTo(cardsFile)) {
            temporary.copyTo(cardsFile, overwrite = true)
            temporary.delete()
        }
    }

    fun copyImage(uri: Uri, cardId: String): String? = runCatching {
        val target = File(imagesDir, "$cardId.img")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.name
    }.getOrNull()

    fun deleteImage(imageFile: String?) {
        val safeName = imageFile?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,120}")) } ?: return
        File(imagesDir, safeName).delete()
    }

    fun exportBackup(destination: Uri, cards: List<LoyaltyCard>) {
        val output = context.contentResolver.openOutputStream(destination, "wt")
            ?: error("Cannot open the selected backup destination.")
        ZipOutputStream(BufferedOutputStream(output)).use { zip ->
            val json = JSONArray()
            cards.forEach { json.put(it.toJson()) }
            zip.putNextEntry(ZipEntry("cards.json"))
            zip.write(json.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            cards.mapNotNull { it.imageFile }.distinct().forEach { imageName ->
                if (!imageName.matches(Regex("[A-Za-z0-9._-]{1,120}"))) return@forEach
                val image = File(imagesDir, imageName)
                if (image.isFile) {
                    zip.putNextEntry(ZipEntry("images/$imageName"))
                    image.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    fun importBackup(source: Uri): List<LoyaltyCard> {
        val input = context.contentResolver.openInputStream(source)
            ?: error("Cannot open the selected backup.")
        var cardsJson: String? = null
        val restoredImages = mutableSetOf<String>()

        ZipInputStream(BufferedInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                when {
                    entry.name == "cards.json" -> {
                        val bytes = zip.readBytes()
                        require(bytes.size <= 5 * 1024 * 1024) { "Backup data is too large." }
                        cardsJson = bytes.toString(Charsets.UTF_8)
                    }
                    entry.name.startsWith("images/") -> {
                        val name = entry.name.removePrefix("images/")
                        if (name.matches(Regex("[A-Za-z0-9._-]{1,120}"))) {
                            val bytes = ByteArrayOutputStream().also { zip.copyTo(it) }.toByteArray()
                            if (bytes.size <= 20 * 1024 * 1024) {
                                File(imagesDir, name).writeBytes(bytes)
                                restoredImages += name
                            }
                        }
                    }
                }
                zip.closeEntry()
            }
        }

        val sourceJson = cardsJson ?: error("This ZIP does not contain a loyalty-card backup.")
        val array = JSONArray(sourceJson)
        return buildList {
            for (index in 0 until array.length()) {
                val card = LoyaltyCard.fromJson(array.getJSONObject(index))
                add(card.copy(imageFile = card.imageFile?.takeIf { it in restoredImages || File(imagesDir, it).exists() }))
            }
        }
    }
}
