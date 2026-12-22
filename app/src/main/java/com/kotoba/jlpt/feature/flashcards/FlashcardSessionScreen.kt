package com.kotoba.jlpt.feature.flashcards

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.CardType
import com.kotoba.jlpt.core.model.KanaItem
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.SessionOrder
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.ui.theme.LocalKotobaExtraColors
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

sealed interface FlashcardItem {
    val cardId: String
    val cardType: CardType
    val jlpt: String

    data class Kanji(val entity: KanjiEntity) : FlashcardItem {
        override val cardId: String = entity.id
        override val cardType: CardType = CardType.KANJI
        override val jlpt: String = entity.jlpt
    }

    data class Vocab(val entity: VocabularyEntity) : FlashcardItem {
        override val cardId: String = entity.id
        override val cardType: CardType = CardType.VOCAB
        override val jlpt: String = entity.jlpt
    }

    data class Kana(val entity: KanaItem) : FlashcardItem {
        override val cardId: String = entity.id
        override val cardType: CardType = CardType.KANA
        override val jlpt: String = "Kana"
    }
}

data class FlashcardSessionUiState(
    val mode: LearningMode,
    val order: SessionOrder,
    val queue: List<FlashcardItem>,
    val currentIndex: Int,
    val isRevealed: Boolean,
    val isPaused: Boolean,
    val completedCount: Int,
    val correctCount: Int,
    val canUndo: Boolean,
    val favoriteIds: Set<String>,
    val statesByCardId: Map<String, ReviewStateEntity>,
    val showRomaji: Boolean,
    val showPronunciationHints: Boolean,
    val hapticsEnabled: Boolean,
) {
    val currentCard: FlashcardItem? get() = queue.getOrNull(currentIndex)
    val isFinished: Boolean get() = queue.isEmpty() || currentIndex >= queue.size
}

@Composable
fun FlashcardSessionScreen(
    state: FlashcardSessionUiState,
    onReveal: () -> Unit,
    onRate: (ReviewRating, Long) -> Unit,
    onUndo: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleFavorite: (String, CardType) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenKanjiDetail: (String) -> Unit,
    onOpenWriting: (String) -> Unit,
    onExit: () -> Unit,
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    var cardShownAt by remember(state.currentIndex) { mutableLongStateOf(System.currentTimeMillis()) }
    val haptics = LocalHapticFeedback.current
    val extras = LocalKotobaExtraColors.current

    BackHandler {
        if (!state.isFinished && state.completedCount > 0) showExitConfirm = true else onExit()
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Pause and leave session?") },
            text = { Text("Your ${state.completedCount} completed rating(s) are already saved to your review schedule.") },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onExit() }) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep studying") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (!state.isFinished && state.completedCount > 0) showExitConfirm = true else onExit()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.mode.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${(state.currentIndex + 1).coerceAtMost(state.queue.size)} / ${state.queue.size} · ${state.order.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.canUndo) {
                    IconButton(onClick = onUndo, modifier = Modifier.testTag("flashcard_undo_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last rating")
                    }
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.testTag("flashcard_pause_button")) {
                    Icon(
                        if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (state.isPaused) "Resume" else "Pause",
                    )
                }
            }

            LinearProgressIndicator(
                progress = {
                    if (state.queue.isEmpty()) 1f else (state.currentIndex.toFloat() / state.queue.size).coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            when {
                state.isFinished -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(64.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Session complete", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        val pct = if (state.completedCount > 0) (state.correctCount * 100 / state.completedCount) else 0
                        Text(
                            "${state.completedCount} cards rated · $pct% recall accuracy",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(24.dp))
                        KotobaPrimaryButton(text = "Return Home", onClick = onExit, modifier = Modifier.fillMaxWidth())
                    }
                }

                state.isPaused -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Session paused", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${state.completedCount} done · ${state.queue.size - state.currentIndex} remaining",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(20.dp))
                        KotobaPrimaryButton(text = "Resume", icon = Icons.Rounded.PlayArrow, onClick = onTogglePause)
                    }
                }

                else -> {
                    val card = state.currentCard!!
                    val rotation by animateFloatAsState(
                        targetValue = if (state.isRevealed) 180f else 0f,
                        animationSpec = tween(260),
                        label = "card_flip",
                    )
                    val isBackVisible = rotation >= 90f

                    WashiCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = rotation
                                cameraDistance = 12f * density
                            }
                            .clickable(enabled = !state.isRevealed) { onReveal() }
                            .testTag("flashcard_surface"),
                        contentPadding = 24.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = if (isBackVisible) 180f else 0f },
                        ) {
                            if (!isBackVisible) {
                                FlashcardFront(card, state.mode, state.showPronunciationHints)
                            } else {
                                FlashcardBack(
                                    card = card,
                                    isFavorite = card.cardId in state.favoriteIds,
                                    showRomaji = state.showRomaji,
                                    onSpeak = onSpeak,
                                    onToggleFavorite = { onToggleFavorite(card.cardId, card.cardType) },
                                    onOpenDetail = onOpenKanjiDetail,
                                    onOpenWriting = onOpenWriting,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (!state.isRevealed) {
                        KotobaPrimaryButton(
                            text = "Reveal Answer",
                            onClick = onReveal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("flashcard_reveal_button"),
                        )
                    } else {
                        val previews = remember(card.cardId, state.mode, state.statesByCardId[card.cardId]) {
                            Sm2Scheduler.previewLabels(
                                current = state.statesByCardId[card.cardId],
                                cardId = card.cardId,
                                learningMode = state.mode.name,
                                cardType = card.cardType.name,
                                nowMillis = System.currentTimeMillis(),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RatingButton("Again", previews[ReviewRating.AGAIN].orEmpty(), extras.ratingAgain, Modifier.weight(1f).testTag("rate_again")) {
                                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRate(ReviewRating.AGAIN, System.currentTimeMillis() - cardShownAt)
                            }
                            RatingButton("Hard", previews[ReviewRating.HARD].orEmpty(), extras.ratingHard, Modifier.weight(1f).testTag("rate_hard")) {
                                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRate(ReviewRating.HARD, System.currentTimeMillis() - cardShownAt)
                            }
                            RatingButton("Good", previews[ReviewRating.GOOD].orEmpty(), extras.ratingGood, Modifier.weight(1f).testTag("rate_good")) {
                                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRate(ReviewRating.GOOD, System.currentTimeMillis() - cardShownAt)
                            }
                            RatingButton("Easy", previews[ReviewRating.EASY].orEmpty(), extras.ratingEasy, Modifier.weight(1f).testTag("rate_easy")) {
                                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRate(ReviewRating.EASY, System.currentTimeMillis() - cardShownAt)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun FlashcardFront(
    card: FlashcardItem,
    mode: LearningMode,
    showHints: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JlptBadge(card.jlpt, highlight = true)
            Text(mode.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when (card) {
                is FlashcardItem.Kanji -> {
                    when (mode) {
                        LearningMode.MEANING_TO_KANJI -> {
                            Text(
                                text = card.entity.meanings.take(3).joinToString(", "),
                                style = MaterialTheme.typography.displaySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        LearningMode.READING_TO_KANJI -> {
                            Text(
                                text = (card.entity.kunyomi + card.entity.onyomi).take(2).joinToString(" · "),
                                fontFamily = NotoSansJpFontFamily,
                                style = MaterialTheme.typography.displayMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        else -> {
                            Text(
                                text = card.entity.character,
                                fontFamily = NotoSansJpFontFamily,
                                fontSize = 112.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (showHints && card.entity.primaryReading.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = card.entity.primaryReading,
                                    fontFamily = NotoSansJpFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                is FlashcardItem.Vocab -> {
                    if (mode == LearningMode.MEANING_TO_VOCAB) {
                        Text(
                            text = card.entity.meanings.take(3).joinToString(", "),
                            style = MaterialTheme.typography.displaySmall,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = card.entity.word,
                            fontFamily = NotoSansJpFontFamily,
                            fontSize = 48.sp,
                            textAlign = TextAlign.Center,
                        )
                        if (showHints) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = card.entity.reading,
                                fontFamily = NotoSansJpFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                is FlashcardItem.Kana -> {
                    Text(
                        text = card.entity.character,
                        fontFamily = NotoSansJpFontFamily,
                        fontSize = 104.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(card.entity.script.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Text(
            text = "Tap card or Reveal below",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FlashcardBack(
    card: FlashcardItem,
    isFavorite: Boolean,
    showRomaji: Boolean,
    onSpeak: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenWriting: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JlptBadge(card.jlpt, highlight = true)
            Row {
                IconButton(onClick = {
                    val text = when (card) {
                        is FlashcardItem.Kanji -> card.entity.primaryReading.ifBlank { card.entity.character }
                        is FlashcardItem.Vocab -> card.entity.word
                        is FlashcardItem.Kana -> card.entity.character
                    }
                    onSpeak(text)
                }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce")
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

        when (card) {
            is FlashcardItem.Kanji -> {
                val k = card.entity
                Text(
                    text = k.character,
                    fontFamily = NotoSansJpFontFamily,
                    fontSize = 64.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    text = k.meanings.joinToString(", "),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                if (k.onyomi.isNotEmpty()) {
                    LabeledRow(
                        label = "On'yomi",
                        value = k.onyomi.joinToString(" · ") + if (showRomaji) "  (${k.onyomi.take(2).joinToString(", ") { JapaneseTextUtils.kanaToRomaji(it) }})" else "",
                    )
                }
                if (k.kunyomi.isNotEmpty()) {
                    LabeledRow(
                        label = "Kun'yomi",
                        value = k.kunyomi.joinToString(" · ") + if (showRomaji) "  (${k.kunyomi.take(2).joinToString(", ") { JapaneseTextUtils.kanaToRomaji(it) }})" else "",
                    )
                }
                LabeledRow("Strokes", "${k.strokes}" + if (k.radical.isNotBlank()) " · Radical ${k.radical}" else "")
                val examples = remember(k.character) { CuratedContent.examplesForKanji(k.character) }
                if (examples.isNotEmpty()) {
                    val ex = examples.first()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(ex.sentence, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.bodyMedium)
                            Text(ex.english, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onOpenDetail(k.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Details")
                    }
                    TextButton(onClick = { onOpenWriting(k.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Write")
                    }
                }
            }
            is FlashcardItem.Vocab -> {
                val v = card.entity
                Text(v.word, fontFamily = NotoSansJpFontFamily, fontSize = 44.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    text = if (showRomaji) "${v.reading} · ${v.romaji}" else v.reading,
                    fontFamily = NotoSansJpFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(v.meanings.joinToString(", "), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (v.partOfSpeech.isNotBlank()) {
                    LabeledRow("Type", v.partOfSpeech)
                }
            }
            is FlashcardItem.Kana -> {
                Text(card.entity.character, fontFamily = NotoSansJpFontFamily, fontSize = 72.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(card.entity.romaji.uppercase(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("${card.entity.script.lowercase().replaceFirstChar { it.uppercase() }} · ${card.entity.rowGroup}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LabeledRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontFamily = NotoSansJpFontFamily,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
    }
}

@Composable
private fun RatingButton(
    label: String,
    intervalLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
            Text(intervalLabel, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.85f))
        }
    }
}
