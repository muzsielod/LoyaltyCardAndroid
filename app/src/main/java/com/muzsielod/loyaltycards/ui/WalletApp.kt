// SPDX-License-Identifier: GPL-2.0-or-later
package com.muzsielod.loyaltycards.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.muzsielod.loyaltycards.data.BrandCatalog
import com.muzsielod.loyaltycards.data.CardStore
import com.muzsielod.loyaltycards.data.LoyaltyCard
import com.muzsielod.loyaltycards.scanner.BarcodeScannerScreen
import com.muzsielod.loyaltycards.scanner.ImageImportProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import java.io.File
import java.util.UUID

private enum class WalletPage { HOME, SETTINGS, DETAIL, SCANNER }

@Composable
fun WalletApp() {
    val context = LocalContext.current
    val store = remember { CardStore(context.applicationContext) }
    val preferences = remember { context.getSharedPreferences("wallet-settings", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var language by remember { mutableStateOf(preferences.getString("language", "en") ?: "en") }
    var languageChosen by remember { mutableStateOf(preferences.getBoolean("language-chosen", false)) }
    var cards by remember { mutableStateOf<List<LoyaltyCard>>(emptyList()) }
    var page by remember { mutableStateOf(WalletPage.HOME) }
    var sortByUsage by remember { mutableStateOf(false) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var showAddOptions by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editorCard by remember { mutableStateOf<LoyaltyCard?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val t: (String) -> String = { key -> AppStrings.text(language, key) }

    LaunchedEffect(Unit) {
        cards = withContext(Dispatchers.IO) { store.load() }
    }

    fun persist(updated: List<LoyaltyCard>) {
        cards = updated
        scope.launch { withContext(Dispatchers.IO) { store.save(updated) } }
    }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        val id = UUID.randomUUID().toString()
                        val scan = runCatching { ImageImportProcessor.analyze(context, uri) }.getOrNull()
                        val recognizedText = scan?.recognizedText.orEmpty()
                        val suggestedBrand = BrandCatalog.detect(recognizedText)
                        val firstUsefulLine = recognizedText.lineSequence()
                            .map { it.trim() }
                            .firstOrNull { it.length in 3..30 && it.count(Char::isDigit) < 3 }
                        val suggestedName = suggestedBrand?.name ?: firstUsefulLine ?: t("imported_card")
                        val code = scan?.barcodeValue ?: scan?.numberCandidate.orEmpty()
                        LoyaltyCard(
                            id = id,
                            name = suggestedName,
                            brand = suggestedBrand?.name.orEmpty(),
                            barcodeValue = code,
                            barcodeFormat = scan?.barcodeFormat?.ifBlank { "CODE_128" } ?: "CODE_128",
                            colorArgb = suggestedBrand?.colorArgb ?: BrandCatalog.DEFAULT_COLOR,
                            imageFile = store.copyImage(uri, id)
                        )
                    }
                }

                val merged = cards.toMutableList()
                var added = 0
                imported.forEach { incoming ->
                    val duplicate = incoming.barcodeValue.isNotBlank() &&
                        merged.any { it.barcodeValue == incoming.barcodeValue }
                    if (!duplicate) {
                        merged.add(incoming)
                        added++
                    } else {
                        store.deleteImage(incoming.imageFile)
                    }
                }
                persist(merged)
                Toast.makeText(context, t("import_done").format(added), Toast.LENGTH_LONG).show()
                imported.firstOrNull { it.barcodeValue.isBlank() }?.let {
                    selectedCardId = it.id
                    page = WalletPage.DETAIL
                }
            }
        }
    }

    val backupCreator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { store.exportBackup(uri, cards) }
                }.onSuccess {
                    Toast.makeText(context, t("backup_done"), Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Backup failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { store.importBackup(uri) }
                }.onSuccess { imported ->
                    val merged = cards.toMutableList()
                    imported.forEach { candidate ->
                        val duplicate = candidate.barcodeValue.isNotBlank() &&
                            merged.any { it.barcodeValue == candidate.barcodeValue }
                        if (!duplicate && merged.none { it.id == candidate.id }) merged.add(candidate)
                    }
                    persist(merged)
                    Toast.makeText(context, t("restore_done"), Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Restore failed", Toast.LENGTH_LONG).show()
                }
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
                t = t,
                onSettings = { page = WalletPage.SETTINGS },
                onAdd = { showAddOptions = true },
                onCardClick = { card ->
                    val updated = cards.map {
                        if (it.id == card.id) it.copy(
                            usageCount = it.usageCount + 1,
                            lastOpenedAt = System.currentTimeMillis()
                        ) else it
                    }
                    persist(updated)
                    selectedCardId = card.id
                    page = WalletPage.DETAIL
                },
                onSortChanged = { sortByUsage = it }
            )
        }

        WalletPage.SETTINGS -> SettingsScreen(
            t = t,
            language = language,
            onLanguageChange = {
                language = it
                preferences.edit().putString("language", it).apply()
            },
            onBack = { page = WalletPage.HOME },
            onBackup = { backupCreator.launch(t("backup_name")) },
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
                val base = editorCard ?: LoyaltyCard(name = "", brand = "")
                editorCard = base.copy(barcodeValue = value, barcodeFormat = format)
                showEditor = true
                page = WalletPage.HOME
            },
            onClose = { page = WalletPage.HOME }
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
                            page = WalletPage.SCANNER
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("scan_card")) }
                    OutlinedButton(
                        onClick = {
                            showAddOptions = false
                            screenshotPicker.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("import_screenshots")) }
                    OutlinedButton(
                        onClick = {
                            showAddOptions = false
                            editorCard = null
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("enter_manually")) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddOptions = false }) { Text(t("cancel")) }
            }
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
            onSave = { updated ->
                val next = if (cards.any { it.id == updated.id }) {
                    cards.map { if (it.id == updated.id) updated else it }
                } else {
                    cards + updated
                }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    cards: List<LoyaltyCard>,
    sortByUsage: Boolean,
    t: (String) -> String,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    onCardClick: (LoyaltyCard) -> Unit,
    onSortChanged: (Boolean) -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(t("sort_by"), style = MaterialTheme.typography.labelLarge)
                FilterChip(
                    selected = !sortByUsage,
                    onClick = { onSortChanged(false) },
                    label = { Text(t("name")) }
                )
                FilterChip(
                    selected = sortByUsage,
                    onClick = { onSortChanged(true) },
                    label = { Text(t("most_used")) }
                )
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
                    Text(t("empty_hint"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onAdd) { Text(t("add_card")) }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 155.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(cards, key = { it.id }) { card ->
                        LoyaltyCardTile(card = card, onClick = { onCardClick(card) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LoyaltyCardTile(card: LoyaltyCard, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1.55f).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(card.colorArgb.toInt())),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    card.brand.ifBlank { card.name },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.brand.isNotBlank() && card.name != card.brand) {
                    Text(card.name, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    card.barcodeValue.takeLast(4).padStart(if (card.barcodeValue.isBlank()) 0 else 4, '•'),
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(card.usageCount.toString(), color = Color.White.copy(alpha = 0.86f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    t: (String) -> String,
    language: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("settings")) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = t("cancel")) }
                }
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
            Text(t("privacy_note"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text(t("backup")) }
            OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) { Text(t("restore")) }
            Spacer(Modifier.height(8.dp))
            Text(t("about"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Loyalty Cards · 0.1.0", style = MaterialTheme.typography.bodyMedium)
            Text(t("license_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardDetailScreen(
    card: LoyaltyCard,
    t: (String) -> String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val importedImage by produceState<Bitmap?>(initialValue = null, card.imageFile) {
        value = withContext(Dispatchers.IO) {
            val name = card.imageFile?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,120}")) }
            val image = name?.let { File(context.filesDir, "card-images/$it") }
            if (image?.isFile == true) runCatching { BitmapFactory.decodeFile(image.absolutePath) }.getOrNull()
            else null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(card.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = t("cancel")) }
                },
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
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(card.brand.ifBlank { card.name }, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (card.brand.isNotBlank() && card.name != card.brand) {
                        Text(card.name, color = Color.White.copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.height(36.dp))
                    Text(card.barcodeValue.takeLast(4), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelLarge)
                }
            }
            importedImage?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = card.name,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentScale = ContentScale.Fit
                )
            }
            if (card.barcodeValue.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BarcodeGraphic(card.barcodeValue, card.barcodeFormat)
                        Spacer(Modifier.height(12.dp))
                        Text(card.barcodeValue, style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                Text(t("code_not_found"), color = MaterialTheme.colorScheme.error)
            }
            Text(t("opened_times").format(card.usageCount), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(t("edit"))
            }
        }
    }
}

@Composable
private fun LanguageWelcome(
    language: String,
    onLanguageSelected: (String) -> Unit,
    onContinue: () -> Unit
) {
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
            FilterChip(
                selected = language == code,
                onClick = { onLanguageSelected(code) },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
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
    onSave: (LoyaltyCard) -> Unit,
    onScan: (LoyaltyCard) -> Unit
) {
    var name by remember(card?.id) { mutableStateOf(card?.name.orEmpty()) }
    var brand by remember(card?.id) { mutableStateOf(card?.brand.orEmpty()) }
    var barcode by remember(card?.id) { mutableStateOf(card?.barcodeValue.orEmpty()) }
    var format by remember(card?.id) { mutableStateOf(card?.barcodeFormat ?: "CODE_128") }
    var colorArgb by remember(card?.id) { mutableStateOf(card?.colorArgb ?: BrandCatalog.DEFAULT_COLOR) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (card == null) t("add_card") else t("edit")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t("card_name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = {
                        brand = it
                        BrandCatalog.forName(it)?.let { style -> colorArgb = style.colorArgb }
                    },
                    label = { Text(t("brand")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(t("barcode_number")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        onScan(
                            LoyaltyCard(
                                id = card?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                brand = brand.trim(),
                                barcodeValue = barcode.trim(),
                                barcodeFormat = format,
                                colorArgb = colorArgb,
                                usageCount = card?.usageCount ?: 0,
                                createdAt = card?.createdAt ?: System.currentTimeMillis(),
                                lastOpenedAt = card?.lastOpenedAt ?: 0L,
                                imageFile = card?.imageFile
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(t("scan_card")) }
                Text(t("color"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandCatalog.colors().forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(color.toInt()))
                                .clickable { colorArgb = color }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (barcode.isNotBlank() || card?.imageFile != null),
                onClick = {
                    onSave(
                        LoyaltyCard(
                            id = card?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            brand = brand.trim(),
                            barcodeValue = barcode.trim(),
                            barcodeFormat = format,
                            colorArgb = colorArgb,
                            usageCount = card?.usageCount ?: 0,
                            createdAt = card?.createdAt ?: System.currentTimeMillis(),
                            lastOpenedAt = card?.lastOpenedAt ?: 0L,
                            imageFile = card?.imageFile
                        )
                    )
                }
            ) { Text(t("save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("cancel")) }
        }
    )
}
