package com.kotoba.jlpt.feature.progress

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.WritingProgressEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.StatMetricTile
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.UserPreferences
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

@Composable
fun ProgressScreen(
    prefs: UserPreferences,
    dailyHistory: List<DailyProgressEntity>,
    reviewStates: List<ReviewStateEntity>,
    writingProgress: List<WritingProgressEntity>,
    allKanji: List<KanjiEntity>,
    levelCounts: Map<String, Pair<Int, Int>>,
    onUpdateTargetLevel: (JlptLevel) -> Unit,
    onSetExamWindowDays: (Int) -> Unit,
    onOpenKanji: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember { System.currentTimeMillis() }
    val (currentStreak, longestStreak) = remember(dailyHistory, now) {
        Sm2Scheduler.calculateStreaks(dailyHistory, now)
    }
    val totalDays = dailyHistory.count { it.reviewsCompleted + it.newCardsStudied + it.writingExercisesCompleted > 0 }
    val totalCorrect = dailyHistory.sumOf { it.correctAnswers }
    val totalWrong = dailyHistory.sumOf { it.incorrectAnswers }
    val recallAcc = if (totalCorrect + totalWrong > 0) (totalCorrect * 100 / (totalCorrect + totalWrong)) else 0

    val wEval = writingProgress.sumOf { it.totalStrokesEvaluated }
    val wAcc = writingProgress.sumOf { it.totalStrokesAccepted }
    val writingAcc = if (wEval > 0) (wAcc * 100 / wEval) else 0

    val learnedKanjiIds = reviewStates.filter { it.cardType == "KANJI" && it.masteryStatus != MasteryStatus.NEW.name }.map { it.cardId }.toSet()
    val masteredKanjiIds = reviewStates.filter { it.cardType == "KANJI" && it.masteryStatus == MasteryStatus.MASTERED.name }.map { it.cardId }.toSet()
    val learnedVocabCount = reviewStates.filter { it.cardType == "VOCAB" && it.masteryStatus != MasteryStatus.NEW.name }.map { it.cardId }.distinct().size
    val dueCount = reviewStates.count { it.masteryStatus != MasteryStatus.NEW.name && it.nextDueAt <= now }

    val weakStates = reviewStates.filter { it.lapseCount > 0 }.sortedByDescending { it.lapseCount }.take(8)
    val kanjiById = remember(allKanji) { allKanji.associateBy { it.id } }

    val dailyByKey = remember(dailyHistory) { dailyHistory.associateBy { it.localDate } }
    val last28Keys = remember(now) { (27 downTo 0).map { DateUtils.dayKeyOffset(now, -it) } }
    val last7Keys = remember(now) { (6 downTo 0).map { DateUtils.dayKeyOffset(now, -it) } }
    val max7 = remember(dailyByKey, last7Keys) {
        last7Keys.maxOfOrNull { (dailyByKey[it]?.reviewsCompleted ?: 0) + (dailyByKey[it]?.writingExercisesCompleted ?: 0) }?.coerceAtLeast(1) ?: 1
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text("Progress", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Active review metrics only. Passive widget views never inflate mastery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile("STREAK", "$currentStreak", subtext = "best $longestStreak", accent = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    StatMetricTile("STUDY DAYS", "$totalDays", subtext = "$dueCount due", modifier = Modifier.weight(1f))
                    StatMetricTile("ACCURACY", "$recallAcc%", subtext = "writing $writingAcc%", accent = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile("LEARNED KANJI", "${learnedKanjiIds.size}", subtext = "${masteredKanjiIds.size} mastered", modifier = Modifier.weight(1f))
                    StatMetricTile("LEARNED VOCAB", "$learnedVocabCount", subtext = "active recall", modifier = Modifier.weight(1f))
                }
            }

            // Weekly bar chart
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Last 7 Days")
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(92.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        last7Keys.forEach { key ->
                            val row = dailyByKey[key]
                            val count = (row?.reviewsCompleted ?: 0) + (row?.writingExercisesCompleted ?: 0)
                            val frac = (count.toFloat() / max7).coerceIn(0.06f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((60 * frac).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(key.takeLast(2), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 28-day study heatmap
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("28-Day Study Heatmap")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        last28Keys.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { day ->
                                    val count = (dailyByKey[day]?.reviewsCompleted ?: 0) + (dailyByKey[day]?.writingExercisesCompleted ?: 0)
                                    val color = when {
                                        count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                        count < 5 -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                        count < 15 -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(color)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // JLPT level completion
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("JLPT Level Completion", subtitle = "Commonly accepted study classifications")
                    Spacer(Modifier.height(12.dp))
                    JlptLevel.coreLevels.forEach { lvl ->
                        val (kTotal, vTotal) = levelCounts[lvl.label] ?: (0 to 0)
                        val kDone = allKanji.count { it.jlpt == lvl.label && it.id in learnedKanjiIds }
                        val ratio = if (kTotal > 0) kDone.toFloat() / kTotal else 0f
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("JLPT ${lvl.label}", style = MaterialTheme.typography.labelLarge)
                                Text("$kDone / $kTotal kanji · $vTotal words", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }

            // JLPT Study Plan estimator
            item {
                val (kTotal, _) = levelCounts[prefs.targetLevel.label] ?: (79 to 718)
                val kDone = allKanji.count { it.jlpt == prefs.targetLevel.label && it.id in learnedKanjiIds }
                val remaining = (kTotal - kDone).coerceAtLeast(0)
                val daysLeft = if (prefs.examTargetDateMillis > now) DateUtils.daysUntil(now, prefs.examTargetDateMillis) else 90
                val dailyNeeded = Sm2Scheduler.estimateDailyNeeded(remaining, daysLeft)

                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("JLPT Study Plan", subtitle = "Target exam date planner")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JlptLevel.coreLevels.forEach { lvl ->
                            FilterChip(
                                selected = prefs.targetLevel == lvl,
                                onClick = { onUpdateTargetLevel(lvl) },
                                label = { Text(lvl.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "1 mo", 90 to "3 mo", 180 to "6 mo").forEach { (days, lbl) ->
                            FilterChip(
                                selected = daysLeft in (days - 5)..(days + 5),
                                onClick = { onSetExamWindowDays(days) },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$remaining ${prefs.targetLevel.label} kanji remaining · ~$dailyNeeded new kanji/day over $daysLeft days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Weak characters
            if (weakStates.isNotEmpty()) {
                item {
                    WashiCard(contentPadding = 16.dp) {
                        SectionHeader("Needs Extra Review", subtitle = "Cards with recent lapses")
                        Spacer(Modifier.height(8.dp))
                        weakStates.forEach { st ->
                            val kanji = kanjiById[st.cardId]
                            if (kanji != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenKanji(kanji.id) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(kanji.character, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.headlineSmall)
                                        Text(kanji.primaryMeaning, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    JlptBadge("${st.lapseCount} lapse(s)", highlight = true)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Definitions: 'Learned' = reviewed actively at least once. 'Mastered' = SM-2 interval ≥ 21 days with ≥ 3 consecutive successful recalls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
