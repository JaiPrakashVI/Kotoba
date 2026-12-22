package com.kotoba.jlpt.feature.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.KanaItem
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

data class QuizQuestion(
    val prompt: String,
    val subtitle: String,
    val audioText: String?,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

@Composable
fun MultipleChoiceQuizScreen(
    title: String,
    questions: List<QuizQuestion>,
    isListening: Boolean = false,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var index by remember { mutableIntStateOf(0) }
    var selected by remember(index) { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (index < questions.size) {
                        Text("Question ${index + 1} of ${questions.size} · Practice exercise", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (questions.isEmpty() || index >= questions.size) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.height(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Quiz complete", style = MaterialTheme.typography.headlineMedium)
                    val total = questions.size
                    val pct = if (total > 0) score * 100 / total else 0
                    Text("$score / $total correct ($pct%)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("This is an offline practice exercise derived from the dictionary, not an official JLPT score.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    KotobaPrimaryButton(text = "Done", onClick = onBack, modifier = Modifier.fillMaxWidth())
                }
                return@Column
            }

            val q = questions[index]
            WashiCard(contentPadding = 24.dp, modifier = Modifier.fillMaxWidth()) {
                if (isListening && q.audioText != null) {
                    KotobaPrimaryButton(
                        text = "Play Japanese Audio",
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        onClick = { onSpeak(q.audioText) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Listen closely and select the matching meaning.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        text = q.prompt,
                        fontFamily = NotoSansJpFontFamily,
                        fontSize = if (q.prompt.length <= 2) 72.sp else 34.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (q.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(q.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    if (q.audioText != null) {
                        Spacer(Modifier.height(8.dp))
                        IconButton(onClick = { onSpeak(q.audioText) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                q.options.forEachIndexed { optIdx, text ->
                    val answered = selected != null
                    val isCorrect = optIdx == q.correctIndex
                    val isChosen = optIdx == selected
                    val bg = when {
                        answered && isCorrect -> MaterialTheme.colorScheme.secondaryContainer
                        answered && isChosen && !isCorrect -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val border = when {
                        answered && isCorrect -> MaterialTheme.colorScheme.secondary
                        answered && isChosen && !isCorrect -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Surface(
                        onClick = {
                            if (selected == null) {
                                selected = optIdx
                                if (optIdx == q.correctIndex) score++
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = text,
                            fontFamily = NotoSansJpFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }

                if (selected != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (selected != null) {
                KotobaPrimaryButton(
                    text = if (index < questions.lastIndex) "Next Question" else "See Results",
                    onClick = { index++ },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun SimilarKanjiDrillScreen(
    allKanji: List<KanjiEntity>,
    onOpenKanji: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val byChar = remember(allKanji) { allKanji.associateBy { it.character } }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Similar Kanji Pairs", style = MaterialTheme.typography.titleLarge)
            }
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(CuratedContent.similarKanjiPairs, key = { it.id }) { pair ->
                    val lk = byChar[pair.left]
                    val rk = byChar[pair.right]
                    WashiCard(contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            JlptBadge(pair.level, highlight = true)
                            Text("Side-by-side comparison", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                onClick = { lk?.let { onOpenKanji(it.id) } },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(pair.left, fontFamily = NotoSansJpFontFamily, fontSize = 48.sp)
                                    Text(lk?.primaryMeaning ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                            }
                            Surface(
                                onClick = { rk?.let { onOpenKanji(it.id) } },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(pair.right, fontFamily = NotoSansJpFontFamily, fontSize = 48.sp)
                                    Text(rk?.primaryMeaning ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(pair.tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun KanaPracticeScreen(
    onSpeak: (String) -> Unit,
    onPracticeWrite: (KanaItem) -> Unit,
    onStartKanaFlashcards: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val items = if (tab == 0) CuratedContent.hiragana else CuratedContent.katakana

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Hiragana & Katakana", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Hiragana (46)") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Katakana (46)") })
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KotobaSecondaryButton(text = "Kana Flashcards", onClick = onStartKanaFlashcards, modifier = Modifier.weight(1f))
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(items, key = { it.id }) { kana ->
                    Surface(
                        onClick = { onSpeak(kana.character) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.aspectRatio(0.88f),
                    ) {
                        Box(Modifier.fillMaxSize().padding(4.dp)) {
                            IconButton(
                                onClick = { onPracticeWrite(kana) },
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Icon(Icons.Rounded.Draw, contentDescription = "Trace ${kana.character}", modifier = Modifier.height(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(kana.character, fontFamily = NotoSansJpFontFamily, fontSize = 24.sp)
                                Text(kana.romaji, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

object QuizBuilders {
    fun buildVocabQuiz(pool: List<VocabularyEntity>, count: Int): List<QuizQuestion> {
        if (pool.size < 4) return emptyList()
        val picked = pool.shuffled().take(count.coerceAtMost(pool.size))
        return picked.map { target ->
            val distractors = pool.filter { it.id != target.id }.shuffled().take(3)
            val options = (listOf(target) + distractors).shuffled()
            QuizQuestion(
                prompt = target.word,
                subtitle = target.reading,
                audioText = target.word,
                options = options.map { it.primaryMeaning },
                correctIndex = options.indexOfFirst { it.id == target.id },
                explanation = "${target.word} (${target.reading}) means: ${target.meanings.joinToString(", ")}",
            )
        }
    }

    fun buildRadicalQuiz(allKanji: List<KanjiEntity>, count: Int = 10): List<QuizQuestion> {
        val withParts = allKanji.filter { it.components.size >= 2 }
        if (withParts.size < 4) return emptyList()
        return withParts.shuffled().take(count).map { target ->
            val distractors = withParts.filter { it.id != target.id }.shuffled().take(3)
            val options = (listOf(target) + distractors).shuffled()
            QuizQuestion(
                prompt = target.components.take(3).joinToString("  +  "),
                subtitle = "Which kanji uses these components?",
                audioText = null,
                options = options.map { "${it.character}  (${it.primaryMeaning})" },
                correctIndex = options.indexOfFirst { it.id == target.id },
                explanation = "${target.character} (${target.primaryMeaning}) contains: ${target.components.joinToString(", ")}",
            )
        }
    }

    fun buildContextQuiz(): List<QuizQuestion> {
        val sentences = CuratedContent.contextSentences.shuffled()
        return sentences.map { s ->
            val distractors = sentences.filter { it.id != s.id }.shuffled().take(3).map { it.targetMeaning }
            val opts = (listOf(s.targetMeaning) + distractors).shuffled()
            QuizQuestion(
                prompt = s.sentence,
                subtitle = "What does '${s.targetKanji}' mean in this sentence?",
                audioText = s.sentence,
                options = opts,
                correctIndex = opts.indexOf(s.targetMeaning),
                explanation = "${s.targetKanji} (${s.targetReading}) = ${s.targetMeaning}. Full sentence: ${s.english}",
            )
        }
    }
}
