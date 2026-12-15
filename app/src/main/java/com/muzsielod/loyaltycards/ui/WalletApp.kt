// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.muzsielod.loyaltycards.R
import androidx.core.content.FileProvider
import com.caverock.androidsvg.SVG
import com.muzsielod.loyaltycards.data.BrandCatalog
import com.muzsielod.loyaltycards.data.CardStore
import com.muzsielod.loyaltycards.data.LoyaltyCard
import com.muzsielod.loyaltycards.scanner.BarcodeScannerScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private enum class WalletPage { HOME, SETTINGS, DETAIL, SCANNER }

private val barcodeFormatOptions = listOf(
    "QR_CODE" to "QR Code",
    "CODE_128" to "Code 128",
    "CODE_39" to "Code 39",
    "CODE_93" to "Code 93",
    "CODABAR" to "Codabar",
    "EAN_13" to "EAN-13",
    "EAN_8" to "EAN-8",
    "ITF" to "ITF",
    "UPC_A" to "UPC-A",
    "UPC_E" to "UPC-E",
    "PDF_417" to "PDF417",
    "AZTEC" to "Aztec",
    "DATA_MATRIX" to "Data Matrix"
)

private fun barcodeFormatLabel(format: String): String =
    barcodeFormatOptions.firstOrNull { it.first == format }?.second ?: "Code 128"

@Composable
fun WalletApp(darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val store = remember { CardStore(context.applicationContext) }
    val preferences = remember { context.getSharedPreferences("wallet-settings", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf(preferences.getString("language", "en") ?: "en") }
    var languageChosen by remember { mutableStateOf(preferences.getBoolean("language-chosen", false)) }
    var cards by remember { mutableStateOf<List<LoyaltyCard>>(emptyList()) }
    var boostCardBrightness by remember { mutableStateOf(preferences.getBoolean("boost-card-brightness", false)) }
    var page by remember { mutableStateOf(WalletPage.HOME) }
    var sortByUsage by remember { mutableStateOf(preferences.getBoolean("sort-by-usage", false)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var showAddOptions by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editorCard by remember { mutableStateOf<LoyaltyCard?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    val t: (String) -> String = { key -> AppStrings.text(language, key) }

    DisposableEffect(page, boostCardBrightness) {
        val window = context.findActivity()?.window
        val originalBrightness = window?.attributes?.screenBrightness
        if (window != null && page == WalletPage.DETAIL && boostCardBrightness) {
            window.attributes = window.attributes.apply { screenBrightness = 1f }
        }
        onDispose {
            if (window != null && originalBrightness != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = originalBrightness
                }
            }
        }
    }

    BackHandler {
        when {
            showExitConfirmation -> showExitConfirmation = false
            showDeleteConfirmation -> showDeleteConfirmation = false
            showEditor -> {
                showEditor = false
                editorCard = null
            }
            showAddOptions -> showAddOptions = false
            page == WalletPage.SCANNER -> {
                page = WalletPage.HOME
                showEditor = false
                editorCard = null
            }
            page != WalletPage.HOME -> page = WalletPage.HOME
            else -> showExitConfirmation = true
        }
    }

    LaunchedEffect(Unit) {
        cards = withContext(Dispatchers.IO) { store.load() }
    }

    fun persist(updated: List<LoyaltyCard>) {
        cards = updated
        scope.launch { withContext(Dispatchers.IO) { store.save(updated) } }
    }

    fun shareBackup() {
        scope.launch {
            runCatching {
                val backupFile = withContext(Dispatchers.IO) {
                    val directory = File(context.cacheDir, "shared-backups").apply { mkdirs() }
                    File(directory, "loyalty-cards-${System.currentTimeMillis()}.zip").also {
                        store.exportBackupFile(it, cards)
                    }
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    backupFile
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    clipData = ClipData.newUri(context.contentResolver, "Loyalty card backup", contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, t("share_backup")))
            }.onFailure {
                Toast.makeText(context, it.message ?: "Could not share backup", Toast.LENGTH_LONG).show()
            }
        }
    }

    val backupCreator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { store.exportBackup(uri, cards) } }
                    .onSuccess { Toast.makeText(context, t("backup_done"), Toast.LENGTH_LONG).show() }
                    .onFailure { Toast.makeText(context, it.message ?: "Backup failed", Toast.LENGTH_LONG).show() }
            }
        }
    }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { store.importBackup(uri) } }
                    .onSuccess { imported ->
                        val merged = cards.toMutableList()
                        imported.forEach { candidate ->
                            val duplicate = candidate.barcodeValue.isNotBlank() &&
                                merged.any { it.barcodeValue == candidate.barcodeValue }
                            if (!duplicate && merged.none { it.id == candidate.id }) merged.add(candidate)
                        }
                        persist(merged)
                        Toast.makeText(context, t("restore_done"), Toast.LENGTH_LONG).show()
                    }
                    .onFailure { Toast.makeText(context, it.message ?: "Restore failed", Toast.LENGTH_LONG).show() }
            }
        }
    }

    if (!languageChosen) {
        LanguageWelcome(
            language = language,
            onLanguageSelected = { language = it },
            onContinue = {
                preferences.edit().putString("language", language).putBoolean("language-chosen", true).apply()
                languageChosen = true
            }
        )
        return
    }

    when (page) {
        WalletPage.HOME -> {
            val ordered = remember(cards, sortByUsage) {
                if (sortByUsage) cards.sortedWith(
                    compareByDescending<LoyaltyCard> { it.usageCount }.thenBy { it.name.lowercase() }
                ) else cards.sortedBy { it.name.lowercase() }
            }
            HomeScreen(
                cards = ordered,
                sortByUsage = sortByUsage,
                searchQuery = searchQuery,
                t = t,
                onSearchQueryChange = { searchQuery = it },
                onSettings = { page = WalletPage.SETTINGS },
                onAdd = { showAddOptions = true },
                onCardClick = { card ->
                    persist(cards.map {
                        if (it.id == card.id) it.copy(
                            usageCount = it.usageCount + 1,
                            lastOpenedAt = System.currentTimeMillis()
                        ) else it
                    })
                    selectedCardId = card.id
                    page = WalletPage.DETAIL
                },
                onSortChanged = { enabled ->
                    sortByUsage = enabled
                    preferences.edit().putBoolean("sort-by-usage", enabled).apply()
                }
            )
        }

        WalletPage.SETTINGS -> SettingsScreen(
            t = t,
            language = language,
            darkMode = darkMode,
            boostCardBrightness = boostCardBrightness,
            onLanguageChange = {
                language = it
                preferences.edit().putString("language", it).apply()
            },
            onDarkModeChange = onDarkModeChange,
            onBoostCardBrightnessChange = { enabled ->
                boostCardBrightness = enabled
                preferences.edit().putBoolean("boost-card-brightness", enabled).apply()
            },
            onBack = { page = WalletPage.HOME },
            onBackup = { backupCreator.launch(t("backup_name")) },
            onShareBackup = { shareBackup() },
            onRestore = { backupPicker.launch(arrayOf("application/zip", "application/octet-stream")) }
        )

        WalletPage.DETAIL -> {
            val selected = cards.firstOrNull { it.id == selectedCardId }
            if (selected == null) {
                page = WalletPage.HOME
            } else {
                CardDetailScreen(
                    card = selected,
                    t = t,
                    onBack = { page = WalletPage.HOME },
                    onEdit = {
                        editorCard = selected
                        showEditor = true
                        page = WalletPage.HOME
                    },
                    onDelete = { showDeleteConfirmation = true }
                )
            }
        }

        WalletPage.SCANNER -> BarcodeScannerScreen(
            title = t("scanner_title"),
            hint = t("scanner_hint"),
            permissionText = t("camera_permission"),
            allowText = t("allow_camera"),
            onResult = { value, format ->
                val base = editorCard ?: LoyaltyCard(name = "")
                editorCard = base.copy(barcodeValue = value, barcodeFormat = format)
                showEditor = true
                page = WalletPage.HOME
            },
            onClose = {
                page = WalletPage.HOME
                showEditor = false
                editorCard = null
            }
        )
    }

    if (showAddOptions) {
        AlertDialog(
            onDismissRequest = { showAddOptions = false },
            title = { Text(t("add_card")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showAddOptions = false
                            editorCard = LoyaltyCard(name = "")
                            page = WalletPage.SCANNER
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("scan_card")) }
                    OutlinedButton(
                        onClick = {
                            showAddOptions = false
                            editorCard = null
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("enter_card_code")) }
                }
            },
            confirmButton = { TextButton(onClick = { showAddOptions = false }) { Text(t("cancel")) } }
        )
    }

    if (showEditor) {
        AddEditCardDialog(
            card = editorCard,
            t = t,
            onDismiss = {
                showEditor = false
                editorCard = null
            },
            onPickLogo = { uri -> withContext(Dispatchers.IO) { store.copyLogo(uri) } },
            onDeleteLogo = { store.deleteLogo(it) },
            onSave = { updated ->
                val old = cards.firstOrNull { it.id == updated.id }
                val next = if (old != null) {
                    cards.map { if (it.id == updated.id) updated else it }
                } else {
                    cards + updated
                }
                if (old?.logoFile != null && old.logoFile != updated.logoFile) store.deleteLogo(old.logoFile)
                persist(next)
                showEditor = false
                editorCard = null
            },
            onScan = { draft ->
                editorCard = draft
                showEditor = false
                page = WalletPage.SCANNER
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(t("delete")) },
            text = { Text(t("delete_question")) },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = cards.firstOrNull { it.id == selectedCardId }
                    store.deleteImage(toDelete?.imageFile)
                    store.deleteLogo(toDelete?.logoFile)
                    persist(cards.filterNot { it.id == selectedCardId })
                    showDeleteConfirmation = false
                    page = WalletPage.HOME
                }) { Text(t("delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text(t("cancel")) }
            }
        )
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_exit_to_app),
                    contentDescription = null
                )
            },
            title = { Text(t("exit_question")) },
            confirmButton = {
                Button(onClick = {
                    showExitConfirmation = false
                    onExit()
                }) {
                    Text(t("yes"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) {
                    Text(t("no"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    cards: List<LoyaltyCard>,
    sortByUsage: Boolean,
    searchQuery: String,
    t: (String) -> String,
    onSearchQueryChange: (String) -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    onCardClick: (LoyaltyCard) -> Unit,
    onSortChanged: (Boolean) -> Unit
) {
    val normalizedQuery = searchQuery.trim()
    val filteredCards = remember(cards, normalizedQuery) {
        if (normalizedQuery.isBlank()) cards
        else cards.filter { card ->
            card.name.contains(normalizedQuery, ignoreCase = true) ||
                card.barcodeValue.contains(normalizedQuery, ignoreCase = true)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("cards")) },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = t("settings"))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = t("add_card"))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (cards.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(t("search_cards")) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = t("search_cards"))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = t("clear_search"))
                            }
                        }
                    },
                    singleLine = true
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(t("sort_by"), style = MaterialTheme.typography.labelLarge)
                FilterChip(selected = !sortByUsage, onClick = { onSortChanged(false) }, label = { Text(t("name")) })
                FilterChip(selected = sortByUsage, onClick = { onSortChanged(true) }, label = { Text(t("most_used")) })
            }

            if (cards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(14.dp))
                    Text(t("no_cards"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(t("empty_hint"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onAdd) { Text(t("add_card")) }
                }
            } else if (filteredCards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text(t("no_search_results"), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { onSearchQueryChange("") }) {
                        Text(t("clear_search"))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 155.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredCards, key = { it.id }) { card ->
                        LoyaltyCardTile(card = card, onClick = { onCardClick(card) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LoyaltyCardTile(card: LoyaltyCard, onClick: () -> Unit) {
    val textColor = cardTextColor(card)
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1.55f).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(card.colorArgb.toInt())),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            CardFace(card, Modifier.fillMaxSize(), compact = true)
        }
    }
}

private fun cardTextColor(card: LoyaltyCard): Color {
    val argb = card.colorArgb.toInt()

    fun linearChannel(shift: Int): Double {
        val channel = ((argb ushr shift) and 0xFF) / 255.0
        return if (channel <= 0.04045) channel / 12.92
        else Math.pow((channel + 0.055) / 1.055, 2.4)
    }

    val luminance = 0.2126 * linearChannel(16) +
        0.7152 * linearChannel(8) +
        0.0722 * linearChannel(0)

    // Dark text remains legible on white, yellow and other light card colours.
    return if (luminance > 0.21) Color(0xFF202124) else Color.White
}

@Composable
private fun CardFace(card: LoyaltyCard, modifier: Modifier = Modifier, compact: Boolean) {
    val textColor = cardTextColor(card)
    val context = LocalContext.current
    val logoBitmap by produceState<Bitmap?>(null, card.logoFile, card.name) {
        value = withContext(Dispatchers.IO) { runCatching { loadCardLogo(context, card) }.getOrNull() }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (logoBitmap == null) Arrangement.Center else Arrangement.SpaceEvenly
    ) {
        if (logoBitmap != null) {
            Text(
                card.name,
                color = textColor,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Image(
                bitmap = logoBitmap!!.asImageBitmap(),
                contentDescription = card.name + " logo",
                modifier = Modifier.fillMaxWidth(if (compact) 0.78f else 0.62f).height(if (compact) 62.dp else 118.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    card.name,
                    color = textColor,
                    style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge,
                    fontSize = if (compact) 25.sp else 34.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun loadCardLogo(context: Context, card: LoyaltyCard): Bitmap? {
    val customLogo = card.logoFile
        ?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,120}")) }
        ?.let { File(context.filesDir, "card-logos/$it") }
    if (customLogo?.isFile == true) decodeLogoBitmap(customLogo)?.let { return it }

    val asset = BrandCatalog.forName(card.name)?.logoAsset ?: return null
    val picture = SVG.getFromAsset(context.assets, "brands/$asset.svg").renderToPicture(512, 512)
    return Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).also { bitmap ->
        Canvas(bitmap).drawPicture(picture)
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val next = current.baseContext
        if (next === current) break
        current = next
    }
    return current as? Activity
}

private fun decodeLogoBitmap(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
    return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    t: (String) -> String,
    language: String,
    darkMode: Boolean,
    boostCardBrightness: Boolean,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onBoostCardBrightnessChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onShareBackup: () -> Unit,
    onRestore: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("settings")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = t("cancel")) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(t("language"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = language == "hu", onClick = { onLanguageChange("hu") }, label = { Text("Magyar") })
                FilterChip(selected = language == "ro", onClick = { onLanguageChange("ro") }, label = { Text("Română") })
                FilterChip(selected = language == "en", onClick = { onLanguageChange("en") }, label = { Text("English") })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(t("dark_mode"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        t("boost_card_brightness"),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = boostCardBrightness,
                        onCheckedChange = onBoostCardBrightnessChange
                    )
                }
                Text(
                    t("boost_card_brightness_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(t("privacy_note"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text(t("backup")) }
            OutlinedButton(onClick = onShareBackup, modifier = Modifier.fillMaxWidth()) { Text(t("share_backup")) }
            OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) { Text(t("restore")) }
            Spacer(Modifier.height(8.dp))
            Text(t("about"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Loyalty Cards · 0.3.4", style = MaterialTheme.typography.bodyMedium)
            Text(t("license_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardDetailScreen(card: LoyaltyCard, t: (String) -> String, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(card.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = t("cancel")) } },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = t("edit")) }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = t("delete")) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color(card.colorArgb.toInt())) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardFace(card, Modifier.fillMaxWidth().height(190.dp), compact = false)
                }
            }
            if (card.barcodeValue.isNotBlank()) {
                Surface(modifier = Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 1.dp) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BarcodeGraphic(card.barcodeValue, card.barcodeFormat)
                        Spacer(Modifier.height(12.dp))
                        Text(card.barcodeValue, style = MaterialTheme.typography.titleMedium, color = Color.Black)
                    }
                }
            } else {
                Text(t("code_not_found"), color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(t("edit"))
            }
        }
    }
}

@Composable
private fun LanguageWelcome(language: String, onLanguageSelected: (String) -> Unit, onContinue: () -> Unit) {
    val t: (String) -> String = { key -> AppStrings.text(language, key) }
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(t("welcome_title"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(t("welcome_subtitle"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(32.dp))
        Text(t("choose_language"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        listOf("hu" to "Magyar", "ro" to "Română", "en" to "English").forEach { (code, label) ->
            FilterChip(selected = language == code, onClick = { onLanguageSelected(code) }, label = { Text(label) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text(t("continue")) }
    }
}

@Composable
private fun AddEditCardDialog(
    card: LoyaltyCard?,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onPickLogo: suspend (Uri) -> String?,
    onDeleteLogo: (String?) -> Unit,
    onSave: (LoyaltyCard) -> Unit,
    onScan: (LoyaltyCard) -> Unit
) {
    var name by remember(card?.id) { mutableStateOf(card?.name.orEmpty()) }
    var barcode by remember(card?.id) { mutableStateOf(card?.barcodeValue.orEmpty()) }
    var format by remember(card?.id) { mutableStateOf(card?.barcodeFormat ?: "CODE_128") }
    var formatMenuExpanded by remember(card?.id) { mutableStateOf(false) }
    var colorArgb by remember(card?.id) { mutableStateOf(card?.colorArgb ?: BrandCatalog.DEFAULT_COLOR) }
    var logoFile by remember(card?.id) { mutableStateOf(card?.logoFile) }
    var logoError by remember(card?.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val imported = runCatching { onPickLogo(uri) }.getOrNull()
                if (imported != null) {
                    if (logoFile != card?.logoFile) onDeleteLogo(logoFile)
                    logoFile = imported
                    logoError = false
                } else {
                    logoError = true
                }
            }
        }
    }

    fun createDraft(): LoyaltyCard = LoyaltyCard(
        id = card?.id ?: UUID.randomUUID().toString(),
        name = name.trim(),
        barcodeValue = barcode.trim(),
        barcodeFormat = format,
        colorArgb = colorArgb,
        usageCount = card?.usageCount ?: 0,
        createdAt = card?.createdAt ?: System.currentTimeMillis(),
        lastOpenedAt = card?.lastOpenedAt ?: 0L,
        logoFile = logoFile,
        imageFile = card?.imageFile
    )

    AlertDialog(
        onDismissRequest = {
            if (logoFile != card?.logoFile) onDeleteLogo(logoFile)
            onDismiss()
        },
        title = { Text(if (card == null) t("enter_card_code") else t("edit")) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val matchingBrands = remember(name) {
                    if (name.isBlank()) emptyList()
                    else BrandCatalog.romanianBrands.filter { brand ->
                        brand.name.contains(name.trim(), ignoreCase = true) ||
                            brand.aliases.any { it.contains(name.trim(), ignoreCase = true) }
                    }.take(8)
                }
                var brandMenuExpanded by remember(card?.id) { mutableStateOf(false) }

                ExposedDropdownMenuBox(
                    expanded = brandMenuExpanded && matchingBrands.isNotEmpty(),
                    onExpandedChange = { brandMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { value ->
                            name = value
                            brandMenuExpanded = true
                            BrandCatalog.forName(value)?.let { style -> colorArgb = style.colorArgb }
                        },
                        label = { Text(t("card_name")) },
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = brandMenuExpanded && matchingBrands.isNotEmpty()
                            )
                        },
                        modifier = Modifier.fillMaxWidth().menuAnchor(
                            ExposedDropdownMenuAnchorType.PrimaryEditable
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = brandMenuExpanded && matchingBrands.isNotEmpty(),
                        onDismissRequest = { brandMenuExpanded = false }
                    ) {
                        matchingBrands.forEach { brand ->
                            DropdownMenuItem(
                                text = { Text(brand.name) },
                                onClick = {
                                    name = brand.name
                                    colorArgb = brand.colorArgb
                                    logoFile?.takeIf { it != card?.logoFile }?.let(onDeleteLogo)
                                    logoFile = null
                                    brandMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(t("card_code")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = formatMenuExpanded,
                    onExpandedChange = { formatMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = barcodeFormatLabel(format),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(t("code_format")) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = formatMenuExpanded)
                        },
                        modifier = Modifier.fillMaxWidth().menuAnchor(
                            ExposedDropdownMenuAnchorType.PrimaryNotEditable
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = formatMenuExpanded,
                        onDismissRequest = { formatMenuExpanded = false }
                    ) {
                        barcodeFormatOptions.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    format = value
                                    formatMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Text(
                    t("format_detected_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(onClick = { onScan(createDraft()) }, modifier = Modifier.fillMaxWidth()) {
                    Text(t("scan_card"))
                }

                Text(t("color"), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BrandCatalog.colors(), key = { it }) { color ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(color.toInt()))
                                .then(
                                    if (colorArgb == color) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorArgb = color }
                        )
                    }
                }

                Text(t("logo_auto_hint"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (logoFile == null) t("choose_logo") else t("change_logo"))
                }
                if (logoFile != null) {
                    TextButton(onClick = {
                        onDeleteLogo(logoFile)
                        logoFile = null
                    }) { Text(t("remove_logo")) }
                }
                if (logoError) {
                    Text(t("logo_error"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && barcode.isNotBlank(), onClick = { onSave(createDraft()) }) {
                Text(t("save"))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (logoFile != card?.logoFile) onDeleteLogo(logoFile)
                onDismiss()
            }) { Text(t("cancel")) }
        }
    )
}
