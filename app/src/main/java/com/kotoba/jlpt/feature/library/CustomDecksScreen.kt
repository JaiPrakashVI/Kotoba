package com.kotoba.jlpt.feature.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.designsystem.EmptyStateView
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.WashiCard
import kotlinx.coroutines.launch

@Composable
fun CustomDecksScreen(
    customDecks: List<DeckEntity>,
    onCreateDeck: (String, String) -> Unit,
    onRenameDeck: (String, String, String) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onAddCustomCard: (String, String, String, String) -> Unit,
    onImportCsv: suspend (String, String) -> String,
    onExportCsv: suspend (String) -> String,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreate by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<DeckEntity?>(null) }
    var addCardDeck by remember { mutableStateOf<DeckEntity?>(null) }
    var targetCsvDeckId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val deckId = targetCsvDeckId ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrElse {
                    statusMessage = "Could not read selected file."
                    return@launch
                }
                statusMessage = onImportCsv(deckId, text)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val deckId = targetCsvDeckId ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val csv = onExportCsv(deckId)
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                    statusMessage = "Deck exported as CSV."
                }.onFailure {
                    statusMessage = "Failed to export CSV."
                }
            }
        }
    }

    if (showCreate) {
        DeckNameDialog(
            title = "Create Custom Deck",
            initialName = "",
            initialDesc = "",
            onDismiss = { showCreate = false },
            onConfirm = { name, desc ->
                onCreateDeck(name, desc)
                showCreate = false
            },
        )
    }

    editingDeck?.let { dk ->
        DeckNameDialog(
            title = "Rename Deck",
            initialName = dk.name,
            initialDesc = dk.description,
            onDismiss = { editingDeck = null },
            onConfirm = { name, desc ->
                onRenameDeck(dk.id, name, desc)
                editingDeck = null
            },
        )
    }

    addCardDeck?.let { dk ->
        AddCardDialog(
            deckName = dk.name,
            onDismiss = { addCardDeck = null },
            onConfirm = { front, back, tags ->
                onAddCustomCard(dk.id, front, back, tags)
                addCardDeck = null
                statusMessage = "Card added to ${dk.name}."
            },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Custom Decks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.Add, contentDescription = "Create deck") }
            }

            if (statusMessage != null) {
                WashiCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(statusMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(8.dp))
            }

            if (customDecks.isEmpty()) {
                EmptyStateView(
                    title = "No custom decks yet",
                    message = "Create your own deck for travel phrases, textbook words, or CSV flashcards.",
                    icon = Icons.Rounded.FolderOpen,
                    actionLabel = "Create Deck",
                    onAction = { showCreate = true },
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(customDecks, key = { it.id }) { deck ->
                        WashiCard(contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(deck.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (deck.description.isNotBlank()) {
                                        Text(deck.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { editingDeck = deck }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename deck") }
                                IconButton(onClick = { onDeleteDeck(deck.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete deck") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { addCardDeck = deck }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Text("Add card")
                                }
                                TextButton(onClick = {
                                    targetCsvDeckId = deck.id
                                    importLauncher.launch(arrayOf("text/*", "application/octet-stream"))
                                }) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null)
                                    Text("Import CSV")
                                }
                                TextButton(onClick = {
                                    targetCsvDeckId = deck.id
                                    exportLauncher.launch("${deck.name.replace(' ', '_')}.csv")
                                }) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Text("Export")
                                }
                            }
                        }
                    }
                    item {
                        KotobaPrimaryButton(text = "New Custom Deck", icon = Icons.Rounded.Add, onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckNameDialog(
    title: String,
    initialName: String,
    initialDesc: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDesc) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Deck name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") })
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name, desc) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddCardDialog(
    deckName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add card to $deckName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Front (Japanese)") })
                OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Back (Meaning / reading)") })
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (optional)") })
            }
        },
        confirmButton = {
            TextButton(onClick = { if (front.isNotBlank() && back.isNotBlank()) onConfirm(front, back, tags) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
