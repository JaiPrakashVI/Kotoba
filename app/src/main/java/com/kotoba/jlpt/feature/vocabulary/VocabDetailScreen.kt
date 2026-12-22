package com.kotoba.jlpt.feature.vocabulary

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

@Composable
fun VocabDetailScreen(
    vocab: VocabularyEntity?,
    isFavorite: Boolean,
    showRomaji: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenKanjiChar: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Vocabulary Detail", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (vocab != null) {
                    IconButton(onClick = { onSpeak(vocab.word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce word")
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (vocab == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Vocabulary item not found.")
                }
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    WashiCard(contentPadding = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JlptBadge(vocab.jlpt, highlight = true)
                            if (vocab.partOfSpeech.isNotBlank()) JlptBadge(vocab.partOfSpeech)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(vocab.word, fontFamily = NotoSansJpFontFamily, fontSize = 48.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (showRomaji) "${vocab.reading} · ${vocab.romaji}" else vocab.reading,
                            fontFamily = NotoSansJpFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = vocab.meanings.joinToString(", "),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(16.dp))
                        KotobaPrimaryButton(
                            text = "Listen Pronunciation",
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            onClick = { onSpeak(vocab.word) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (vocab.relatedKanji.isNotEmpty()) {
                    item {
                        SectionHeader("Kanji in this Word")
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            vocab.relatedKanji.forEach { ch ->
                                Surface(
                                    onClick = { onOpenKanjiChar(ch) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Text(
                                        text = ch,
                                        fontFamily = NotoSansJpFontFamily,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Text("Source: ${vocab.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
