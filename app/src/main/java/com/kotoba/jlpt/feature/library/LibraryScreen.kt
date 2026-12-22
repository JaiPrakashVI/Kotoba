package com.kotoba.jlpt.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.EmptyStateView
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.MasteryDot
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

enum class LibraryFilter(val label: String) {
    ALL("All"),
    NEW("New"),
    LEARNING("Learning"),
    DUE("Due"),
    MASTERED("Mastered"),
    FAVORITES("Favorites"),
    DIFFICULT("Hard"),
}

@Composable
fun LibraryScreen(
    allKanji: List<KanjiEntity>,
    n5Vocab: List<VocabularyEntity>,
    n4Vocab: List<VocabularyEntity>,
    n3Vocab: List<VocabularyEntity>,
    decks: List<DeckEntity>,
    reviewStates: Map<String, ReviewStateEntity>,
    favoriteIds: Set<String>,
    showRomaji: Boolean,
    targetLevel: JlptLevel = JlptLevel.N5,
    onOpenKanji: (String) -> Unit,
    onOpenVocab: (String) -> Unit,
    onOpenCustomDecks: () -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sectionTab by remember { mutableIntStateOf(0) } // 0=Kanji, 1=Vocab, 2=Decks
    var selectedLevel by remember(targetLevel) { mutableStateOf(targetLevel) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var maxStrokesFilter by remember { mutableStateOf<Int?>(null) }

    val now = remember { System.currentTimeMillis() }
    val normalizedQuery = remember(searchQuery) { JapaneseTextUtils.normalizeForSearch(searchQuery) }

    val filteredKanji by remember(allKanji, selectedLevel, normalizedQuery, selectedFilter, maxStrokesFilter, reviewStates, favoriteIds) {
        derivedStateOf {
            allKanji.filter { k ->
                if (normalizedQuery.isEmpty() && k.jlpt != selectedLevel.label) return@filter false
                if (normalizedQuery.isNotEmpty() && !k.searchText.contains(normalizedQuery) && !k.character.contains(normalizedQuery)) return@filter false
                if (maxStrokesFilter != null && k.strokes > maxStrokesFilter!!) return@filter false
                val st = reviewStates[k.id]
                val mastery = MasteryStatus.fromString(st?.masteryStatus ?: "NEW")
                when (selectedFilter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.NEW -> mastery == MasteryStatus.NEW
                    LibraryFilter.LEARNING -> mastery == MasteryStatus.LEARNING || mastery == MasteryStatus.RELEARNING || mastery == MasteryStatus.REVIEWING
                    LibraryFilter.DUE -> st != null && mastery != MasteryStatus.NEW && st.nextDueAt <= now
                    LibraryFilter.MASTERED -> mastery == MasteryStatus.MASTERED
                    LibraryFilter.FAVORITES -> k.id in favoriteIds
                    LibraryFilter.DIFFICULT -> (st?.lapseCount ?: 0) > 0
                }
            }
        }
    }

    val currentVocabSource = when (selectedLevel) {
        JlptLevel.N5 -> n5Vocab
        JlptLevel.N4 -> n4Vocab
        else -> n3Vocab
    }
    val allVocab = remember(n5Vocab, n4Vocab, n3Vocab) { n5Vocab + n4Vocab + n3Vocab }

    val filteredVocab by remember(currentVocabSource, allVocab, normalizedQuery, selectedFilter, reviewStates, favoriteIds) {
        derivedStateOf {
            val base = if (normalizedQuery.isNotEmpty()) allVocab else currentVocabSource
            base.filter { v ->
                if (normalizedQuery.isNotEmpty() && !v.searchText.contains(normalizedQuery) && !v.word.contains(normalizedQuery)) return@filter false
                val st = reviewStates[v.id]
                val mastery = MasteryStatus.fromString(st?.masteryStatus ?: "NEW")
                when (selectedFilter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.NEW -> mastery == MasteryStatus.NEW
                    LibraryFilter.LEARNING -> mastery == MasteryStatus.LEARNING || mastery == MasteryStatus.RELEARNING || mastery == MasteryStatus.REVIEWING
                    LibraryFilter.DUE -> st != null && mastery != MasteryStatus.NEW && st.nextDueAt <= now
                    LibraryFilter.MASTERED -> mastery == MasteryStatus.MASTERED
                    LibraryFilter.FAVORITES -> v.id in favoriteIds
                    LibraryFilter.DIFFICULT -> (st?.lapseCount ?: 0) > 0
                }
            }.take(300)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(top = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Library", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "612 kanji · 3,526 words offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenCustomDecks, modifier = Modifier.testTag("library_decks_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Manage custom decks")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Kanji, kana, romaji, or meaning…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("library_search_input"),
            )

            Spacer(Modifier.height(10.dp))

            PrimaryTabRow(
                selectedTabIndex = sectionTab,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(selected = sectionTab == 0, onClick = { sectionTab = 0 }, text = { Text("Kanji (${allKanji.size})") })
                Tab(selected = sectionTab == 1, onClick = { sectionTab = 1 }, text = { Text("Vocab (${allVocab.size})") })
                Tab(selected = sectionTab == 2, onClick = { sectionTab = 2 }, text = { Text("Decks (${decks.size})") })
            }

            if (sectionTab < 2) {
                // JLPT level selector + status filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JlptLevel.coreLevels.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl && normalizedQuery.isEmpty(),
                            onClick = { selectedLevel = lvl; searchQuery = "" },
                            label = { Text(lvl.label) },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    LibraryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f.label) },
                        )
                    }
                    if (sectionTab == 0) {
                        FilterChip(
                            selected = maxStrokesFilter == 6,
                            onClick = { maxStrokesFilter = if (maxStrokesFilter == 6) null else 6 },
                            label = { Text("≤6 strokes") },
                        )
                    }
                }
            }

            when (sectionTab) {
                0 -> {
                    if (filteredKanji.isEmpty()) {
                        EmptyStateView(
                            title = "No matching kanji",
                            message = "Try clearing your search or changing the JLPT level and status filters.",
                            icon = Icons.Rounded.Search,
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 72.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(filteredKanji, key = { it.id }) { kanji ->
                                val st = reviewStates[kanji.id]
                                val status = MasteryStatus.fromString(st?.masteryStatus ?: "NEW")
                                Surface(
                                    onClick = { onOpenKanji(kanji.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .aspectRatio(0.92f)
                                        .testTag("kanji_tile_${kanji.character}"),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                        MasteryDot(
                                            status = status,
                                            size = 7.dp,
                                            modifier = Modifier.align(Alignment.TopEnd),
                                        )
                                        Column(
                                            modifier = Modifier.align(Alignment.Center),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = kanji.character,
                                                fontFamily = NotoSansJpFontFamily,
                                                fontSize = 30.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = kanji.primaryMeaning,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (filteredVocab.isEmpty()) {
                        EmptyStateView(
                            title = "No matching vocabulary",
                            message = "Try searching in kanji, hiragana, romaji, or English.",
                            icon = Icons.Rounded.Search,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(filteredVocab, key = { it.id }) { vocab ->
                                WashiCard(
                                    onClick = { onOpenVocab(vocab.id) },
                                    contentPadding = 14.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = vocab.word,
                                                    fontFamily = NotoSansJpFontFamily,
                                                    style = MaterialTheme.typography.titleLarge,
                                                )
                                                JlptBadge(vocab.jlpt)
                                            }
                                            Text(
                                                text = if (showRomaji) "${vocab.reading} · ${vocab.romaji}" else vocab.reading,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = vocab.meanings.take(3).joinToString(", "),
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { onSpeak(vocab.word) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        item {
                            WashiCard(
                                onClick = onOpenCustomDecks,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                contentPadding = 16.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Manage Custom Decks & CSV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Create decks, add personal cards, import/export CSV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        items(decks, key = { it.id }) { deck ->
                            WashiCard(
                                onClick = {
                                    if (deck.isBuiltIn) {
                                        selectedLevel = JlptLevel.fromString(deck.jlpt)
                                        sectionTab = if (deck.deckType == "VOCAB") 1 else 0
                                    } else {
                                        onOpenCustomDecks()
                                    }
                                },
                                contentPadding = 16.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deck.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(deck.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    JlptBadge(if (deck.isBuiltIn) deck.jlpt else "Custom", highlight = !deck.isBuiltIn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
