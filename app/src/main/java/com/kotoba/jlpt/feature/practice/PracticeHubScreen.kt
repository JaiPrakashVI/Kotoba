package com.kotoba.jlpt.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.SessionOrder

@Composable
fun PracticeHubScreen(
    targetLevel: JlptLevel,
    onStartFlashcards: (LearningMode, SessionOrder) -> Unit,
    onStartHandwriting: () -> Unit,
    onOpenKana: () -> Unit,
    onOpenRadicalBuilder: () -> Unit,
    onOpenSimilarKanji: () -> Unit,
    onOpenReadingContext: () -> Unit,
    onOpenVocabQuiz: (Int) -> Unit,
    onOpenListeningQuiz: () -> Unit,
    onOpenCustomDecks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedOrder by remember { mutableStateOf(SessionOrder.DUE_FIRST) }
    var testSize by remember { mutableStateOf(10) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Practice", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Active recall, handwriting, and focused drills for ${targetLevel.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SectionHeader("Flashcard Modes", subtitle = "Choose queue ordering below")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SessionOrder.entries.forEach { order ->
                        FilterChip(
                            selected = selectedOrder == order,
                            onClick = { selectedOrder = order },
                            label = { Text(order.label) },
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PracticeRowCard(
                        title = "Kanji → Meaning",
                        subtitle = "Classic recognition recall",
                        icon = Icons.Rounded.Style,
                        tag = "practice_kanji_meaning",
                    ) { onStartFlashcards(LearningMode.KANJI_TO_MEANING, selectedOrder) }
                    PracticeRowCard(
                        title = "Meaning → Kanji",
                        subtitle = "Recall the right character from English",
                        icon = Icons.Rounded.Style,
                    ) { onStartFlashcards(LearningMode.MEANING_TO_KANJI, selectedOrder) }
                    PracticeRowCard(
                        title = "Kanji → Reading",
                        subtitle = "Drill on'yomi and kun'yomi readings",
                        icon = Icons.Rounded.Translate,
                    ) { onStartFlashcards(LearningMode.KANJI_TO_READING, selectedOrder) }
                    PracticeRowCard(
                        title = "Reading → Kanji",
                        subtitle = "Match kana pronunciation to kanji",
                        icon = Icons.Rounded.Translate,
                    ) { onStartFlashcards(LearningMode.READING_TO_KANJI, selectedOrder) }
                    PracticeRowCard(
                        title = "Vocabulary Flashcards",
                        subtitle = "Words with kana readings and audio",
                        icon = Icons.Rounded.AutoStories,
                    ) { onStartFlashcards(LearningMode.VOCAB_TO_MEANING, selectedOrder) }
                    PracticeRowCard(
                        title = "Mixed Review",
                        subtitle = "Combined kanji and vocabulary session",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                    ) { onStartFlashcards(LearningMode.MIXED, selectedOrder) }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("Writing & Foundations")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PracticeRowCard(
                        title = "Handwriting Practice",
                        subtitle = "Guided tracing, stroke-order & memory with KanjiVG",
                        icon = Icons.Rounded.Draw,
                        tag = "practice_handwriting_card",
                    ) { onStartHandwriting() }
                    PracticeRowCard(
                        title = "Hiragana & Katakana",
                        subtitle = "Interactive charts, audio, flashcards & tracing",
                        icon = Icons.Rounded.Translate,
                        tag = "practice_kana_card",
                    ) { onOpenKana() }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("Drills & Practice Tests", subtitle = "Practice exercises — not official JLPT exams")
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10, 20, 50).forEach { count ->
                        FilterChip(
                            selected = testSize == count,
                            onClick = { testSize = count },
                            label = { Text("$count questions") },
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PracticeRowCard(
                        title = "Vocabulary Quiz ($testSize Q)",
                        subtitle = "Multiple-choice from ${targetLevel.label} dictionary",
                        icon = Icons.Rounded.Quiz,
                        tag = "practice_vocab_quiz",
                    ) { onOpenVocabQuiz(testSize) }
                    PracticeRowCard(
                        title = "Listening Quiz",
                        subtitle = "Identify spoken Japanese words via TTS",
                        icon = Icons.Rounded.Headphones,
                        tag = "practice_listening_quiz",
                    ) { onOpenListeningQuiz() }
                    PracticeRowCard(
                        title = "Radical Builder",
                        subtitle = "Identify kanji from constituent components",
                        icon = Icons.Rounded.Extension,
                        tag = "practice_radical_builder",
                    ) { onOpenRadicalBuilder() }
                    PracticeRowCard(
                        title = "Similar Kanji Drill",
                        subtitle = "Compare look-alike pairs like 日/目 and 土/士",
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        tag = "practice_similar_kanji",
                    ) { onOpenSimilarKanji() }
                    PracticeRowCard(
                        title = "Reading in Context",
                        subtitle = "Identify target kanji inside reviewed sentences",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        tag = "practice_reading_context",
                    ) { onOpenReadingContext() }
                    PracticeRowCard(
                        title = "Custom Decks & CSV",
                        subtitle = "Create personal decks, import & export CSV",
                        icon = Icons.Rounded.FolderOpen,
                    ) { onOpenCustomDecks() }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun PracticeRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String? = null,
    onClick: () -> Unit,
) {
    WashiCard(
        onClick = onClick,
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (tag != null) it.testTag(tag) else it },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
