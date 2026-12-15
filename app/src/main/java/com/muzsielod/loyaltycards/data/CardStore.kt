// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class CardStore(private val context: Context) {
    private val cardsFile = File(context.filesDir, "loyalty-cards.json")
    private val imagesDir = File(context.filesDir, "card-images").apply { mkdirs() }
    private val logosDir = File(context.filesDir, "card-logos").apply { mkdirs() }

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

    /** Legacy image-copy helper retained for old 0.1 imports and backup compatibility. */
    fun copyImage(uri: Uri, cardId: String): String? = runCatching {
        val target = File(imagesDir, "$cardId.img")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.name
    }.getOrNull()

    fun copyLogo(uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 8 * 1024 * 1024) { "Logo image is too large (maximum 8 MB)." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: return null

        require(BitmapFactory.decodeByteArray(bytes, 0, bytes.size) != null) {
            "Please choose a PNG, JPEG, or WebP logo image."
        }
        val name = "logo-" + UUID.randomUUID().toString() + ".img"
        File(logosDir, name).writeBytes(bytes)
        name
    }.getOrNull()

    fun deleteImage(imageFile: String?) {
        val safeName = imageFile?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,120}")) } ?: return
        File(imagesDir, safeName).delete()
    }

    fun deleteLogo(logoFile: String?) {
        val safeName = logoFile?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,120}")) } ?: return
        File(logosDir, safeName).delete()
    }

    fun exportBackup(destination: Uri, cards: List<LoyaltyCard>) {
        val output = context.contentResolver.openOutputStream(destination, "wt")
            ?: error("Cannot open the selected backup destination.")
        writeBackup(output, cards)
    }

    fun exportBackupFile(destination: File, cards: List<LoyaltyCard>) {
        destination.parentFile?.mkdirs()
        FileOutputStream(destination).use { output -> writeBackup(output, cards) }
    }

    private fun writeBackup(output: OutputStream, cards: List<LoyaltyCard>) {
        ZipOutputStream(BufferedOutputStream(output)).use { zip ->
            val json = JSONArray()
            cards.forEach { json.put(it.toJson()) }
            zip.putNextEntry(ZipEntry("cards.json"))
            zip.write(json.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            cards.mapNotNull { it.imageFile }.distinct().forEach { imageName ->
                if (!isSafeName(imageName)) return@forEach
                val image = File(imagesDir, imageName)
                if (image.isFile) {
                    zip.putNextEntry(ZipEntry("images/$imageName"))
                    image.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }

            cards.mapNotNull { it.logoFile }.distinct().forEach { logoName ->
                if (!isSafeName(logoName)) return@forEach
                val logo = File(logosDir, logoName)
                if (logo.isFile) {
                    zip.putNextEntry(ZipEntry("logos/$logoName"))
                    logo.inputStream().use { it.copyTo(zip) }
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
        val restoredLogos = mutableSetOf<String>()

        ZipInputStream(BufferedInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                when {
                    entry.name == "cards.json" -> {
                        val bytes = zip.readBoundedBytes(5 * 1024 * 1024)
                        cardsJson = bytes.toString(Charsets.UTF_8)
                    }
                    entry.name.startsWith("images/") -> {
                        val name = entry.name.removePrefix("images/")
                        if (isSafeName(name)) {
                            val bytes = zip.readBoundedBytes(20 * 1024 * 1024)
                            File(imagesDir, name).writeBytes(bytes)
                            restoredImages += name
                        }
                    }
                    entry.name.startsWith("logos/") -> {
                        val name = entry.name.removePrefix("logos/")
                        if (isSafeName(name)) {
                            val bytes = zip.readBoundedBytes(8 * 1024 * 1024)
                            File(logosDir, name).writeBytes(bytes)
                            restoredLogos += name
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
                add(
                    card.copy(
                        imageFile = card.imageFile?.takeIf {
                            it in restoredImages || (isSafeName(it) && File(imagesDir, it).exists())
                        },
                        logoFile = card.logoFile?.takeIf {
                            it in restoredLogos || (isSafeName(it) && File(logosDir, it).exists())
                        }
                    )
                )
            }
        }
    }

    private fun isSafeName(name: String): Boolean =
        name.matches(Regex("[A-Za-z0-9._-]{1,120}"))

    private fun ZipInputStream.readBoundedBytes(maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Backup entry is too large." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}
