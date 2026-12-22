package com.kotoba.jlpt.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewHistoryEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.StatMetricTile
import com.kotoba.jlpt.core.designsystem.SupportKotobaCard
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.UserPreferences
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily
import java.util.Calendar

data class TodayUiState(
    val prefs: UserPreferences,
    val todayKanji: KanjiEntity?,
    val todayVocab: VocabularyEntity?,
    val streak: Int,
    val dueCount: Int,
    val newRemaining: Int,
    val todayProgress: DailyProgressEntity?,
    val recentHistory: List<ReviewHistoryEntity>,
    val learnedCount: Int,
    val activeWidgetCount: Int,
)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onStartReview: (LearningMode) -> Unit,
    onOpenKanji: (String) -> Unit,
    onOpenVocab: (String) -> Unit,
    onOpenWriting: (String) -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenKana: () -> Unit,
    onOpenQuizzes: () -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = JapaneseTextUtils.greetingForHour(hour)
    val greetingJp = JapaneseTextUtils.greetingJpForHour(hour)
    val quote = remember { CuratedContent.quoteForDay(DateUtils.formatLocalDay(System.currentTimeMillis())) }
    val reviewsDone = state.todayProgress?.reviewsCompleted ?: 0
    val goalRatio = if (state.prefs.dailyReviewGoal > 0) {
        (reviewsDone.toFloat() / state.prefs.dailyReviewGoal).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Editorial header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greetingJp,
                            fontFamily = NotoSansJpFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    JlptBadge(
                        level = "JLPT ${state.prefs.targetLevel.label}",
                        highlight = true,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            // Hero Kanji of the Day card
            item {
                val kanji = state.todayKanji
                WashiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_kanji_card"),
                    onClick = if (kanji != null) ({ onOpenKanji(kanji.id) }) else null,
                    contentPadding = 22.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "TODAY'S KANJI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (kanji != null) JlptBadge(kanji.jlpt)
                        }
                        if (kanji != null) {
                            IconButton(
                                onClick = { onSpeak(kanji.primaryReading.ifBlank { kanji.character }) },
                                modifier = Modifier.testTag("today_kanji_speak"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Pronounce kanji",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (kanji != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            Text(
                                text = kanji.character,
                                fontFamily = NotoSansJpFontFamily,
                                fontSize = 84.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = kanji.meanings.take(3).joinToString(", "),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (kanji.kunyomi.isNotEmpty()) {
                                    Text(
                                        text = "Kun: ${kanji.kunyomi.take(2).joinToString(", ")}",
                                        fontFamily = NotoSansJpFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (kanji.onyomi.isNotEmpty()) {
                                    Text(
                                        text = "On: ${kanji.onyomi.take(2).joinToString(", ")}",
                                        fontFamily = NotoSansJpFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${kanji.strokes} strokes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KotobaPrimaryButton(
                                text = if (state.dueCount > 0) "Start Daily Review (${state.dueCount})" else "Start Daily Review",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onStartReview(LearningMode.KANJI_TO_MEANING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_daily_review_button"),
                            )
                            KotobaSecondaryButton(
                                text = "Write",
                                icon = Icons.Rounded.Draw,
                                onClick = { onOpenWriting(kanji.id) },
                                modifier = Modifier.testTag("today_quick_write_button"),
                            )
                        }
                    } else {
                        Text("Loading offline Japanese curriculum…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Live metrics strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMetricTile(
                        label = "STREAK",
                        value = "${state.streak}",
                        subtext = if (state.streak == 1) "day" else "days",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricTile(
                        label = "DUE",
                        value = "${state.dueCount}",
                        subtext = "reviews",
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricTile(
                        label = "NEW LEFT",
                        value = "${state.newRemaining}",
                        subtext = "today",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Quick Explore shortcuts for effortless discovery
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickExploreTile(
                        label = "Library",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f),
                    )
                    QuickExploreTile(
                        label = "Kana",
                        icon = Icons.Rounded.Translate,
                        onClick = onOpenKana,
                        modifier = Modifier.weight(1f),
                    )
                    QuickExploreTile(
                        label = "Write",
                        icon = Icons.Rounded.Draw,
                        onClick = {
                            val id = state.todayKanji?.id
                            if (id != null) onOpenWriting(id) else onOpenLibrary()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickExploreTile(
                        label = "Quiz",
                        icon = Icons.Rounded.Quiz,
                        onClick = onOpenQuizzes,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Daily Goal card (with completed state)
            item {
                WashiCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (goalRatio >= 1f && state.dueCount == 0) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = if (goalRatio >= 1f && state.dueCount == 0) "All caught up for today" else "Daily review goal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "$reviewsDone / ${state.prefs.dailyReviewGoal}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { goalRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (goalRatio >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${state.learnedCount} unique cards actively studied (widget views are tracked separately).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Today's Vocabulary card
            if (state.todayVocab != null) {
                val vocab = state.todayVocab
                item {
                    SectionHeader(title = "Today's Vocabulary")
                    Spacer(Modifier.height(8.dp))
                    WashiCard(
                        onClick = { onOpenVocab(vocab.id) },
                        modifier = Modifier.fillMaxWidth().testTag("today_vocab_card"),
                        contentPadding = 16.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = vocab.word,
                                        fontFamily = NotoSansJpFontFamily,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    JlptBadge(vocab.jlpt)
                                }
                                Text(
                                    text = if (state.prefs.showRomaji) "${vocab.reading} · ${vocab.romaji}" else vocab.reading,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = vocab.meanings.take(3).joinToString(", "),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = { onSpeak(vocab.word) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce word")
                            }
                        }
                    }
                }
            }

            // Widget Studio shortcut card
            item {
                WashiCard(
                    onClick = onOpenWidgetStudio,
                    modifier = Modifier.fillMaxWidth().testTag("today_widget_studio_card"),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    contentPadding = 16.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Widget Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (state.activeWidgetCount > 0) "${state.activeWidgetCount} active widget(s) on your device" else "Pin rotating kanji, vocab, and flashcard widgets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Daily Japanese Quote
            item {
                WashiCard(contentPadding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("DAILY JAPANESE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = quote.japanese,
                        fontFamily = NotoSansJpFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = quote.reading,
                        fontFamily = NotoSansJpFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = quote.english,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Recent activity
            if (state.recentHistory.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recent Activity")
                    Spacer(Modifier.height(8.dp))
                    WashiCard(contentPadding = 14.dp) {
                        state.recentHistory.take(4).forEachIndexed { idx, h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (h.cardId.startsWith("k_")) onOpenKanji(h.cardId)
                                        else if (h.cardId.startsWith("v_")) onOpenVocab(h.cardId)
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${h.learningMode.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }} · ${h.source}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                JlptBadge(h.rating, highlight = h.rating == "AGAIN")
                            }
                        }
                    }
                }
            }

            item {
                SupportKotobaCard()
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun QuickExploreTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WashiCard(
        onClick = onClick,
        contentPadding = 12.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
