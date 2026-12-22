package com.kotoba.jlpt.feature.kanjidetail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewHistoryEntity
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.domain.handwriting.StrokeGeometry
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily

@Composable
fun KanjiDetailScreen(
    kanji: KanjiEntity?,
    strokes: List<StrokeEntity>,
    relatedVocab: List<VocabularyEntity>,
    history: List<ReviewHistoryEntity>,
    isFavorite: Boolean,
    showRomaji: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeak: (String) -> Unit,
    onPracticeWrite: (String) -> Unit,
    onPinToWidget: (String) -> Unit,
    onOpenVocab: (String) -> Unit,
    onOpenSimilarKanji: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var replaySeed by remember { mutableIntStateOf(0) }
    val animProgress = remember { Animatable(1f) }
    val sampledStrokes = remember(strokes) {
        strokes.map { StrokeGeometry.sampleSvgPath(it.pathData) }
    }

    LaunchedEffect(replaySeed, sampledStrokes.size) {
        if (sampledStrokes.isNotEmpty() && replaySeed > 0) {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = sampledStrokes.size.toFloat(),
                animationSpec = tween(durationMillis = (sampledStrokes.size * 520).coerceAtLeast(800), easing = LinearEasing),
            )
        } else if (sampledStrokes.isNotEmpty()) {
            animProgress.snapTo(sampledStrokes.size.toFloat())
        }
    }

    val outlineColor = MaterialTheme.colorScheme.outline
    val guideColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val inkColor = MaterialTheme.colorScheme.onSurface
    val activeStrokeColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Kanji Detail", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (kanji != null) {
                    IconButton(onClick = { onPinToWidget(kanji.id) }, modifier = Modifier.testTag("kanji_pin_widget_btn")) {
                        Icon(Icons.Rounded.Widgets, contentDescription = "Display on widget")
                    }
                    IconButton(onClick = { onSpeak(kanji.primaryReading.ifBlank { kanji.character }) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce")
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("kanji_favorite_btn")) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (kanji == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Kanji not found.")
                }
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero card with animated stroke-order box
                item {
                    WashiCard(contentPadding = 20.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(132.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .clickable { replaySeed++ },
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    drawLine(outlineColor, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1.5f, pathEffect = dash)
                                    drawLine(outlineColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1.5f, pathEffect = dash)

                                    val scaleX = w / StrokeGeometry.REF_SIZE
                                    val scaleY = h / StrokeGeometry.REF_SIZE
                                    sampledStrokes.forEach { pts ->
                                        if (pts.size > 1) {
                                            val p = Path().apply {
                                                moveTo(pts.first().x * scaleX, pts.first().y * scaleY)
                                                pts.drop(1).forEach { lineTo(it.x * scaleX, it.y * scaleY) }
                                            }
                                            drawPath(p, guideColor, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        }
                                    }

                                    val prog = animProgress.value
                                    sampledStrokes.forEachIndexed { idx, pts ->
                                        val local = (prog - idx).coerceIn(0f, 1f)
                                        if (local > 0.02f && pts.size > 1) {
                                            val slice = StrokeGeometry.partialPath(pts, local)
                                            val p = Path().apply {
                                                moveTo(slice.first().x * scaleX, slice.first().y * scaleY)
                                                slice.drop(1).forEach { lineTo(it.x * scaleX, it.y * scaleY) }
                                            }
                                            val col = if (local < 1f) activeStrokeColor else inkColor
                                            drawPath(p, col, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        }
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    JlptBadge(kanji.jlpt, highlight = true)
                                    JlptBadge("${kanji.strokes} strokes")
                                }
                                Text(
                                    text = kanji.meanings.joinToString(", "),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (kanji.radical.isNotBlank()) {
                                    Text(
                                        text = "Radical: ${kanji.radical}" + if (kanji.grade != null) " · Grade ${kanji.grade}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (kanji.components.isNotEmpty()) {
                                    Text(
                                        text = "Parts: ${kanji.components.joinToString(" · ")}",
                                        fontFamily = NotoSansJpFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { replaySeed++ }, contentPadding = PaddingValues(0.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Replay stroke order")
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KotobaPrimaryButton(
                                text = "Practice Writing",
                                icon = Icons.Rounded.Draw,
                                onClick = { onPracticeWrite(kanji.id) },
                                modifier = Modifier.weight(1f).testTag("kanji_practice_write_btn"),
                            )
                            KotobaSecondaryButton(
                                text = "Pin Widget",
                                icon = Icons.Rounded.Widgets,
                                onClick = { onPinToWidget(kanji.id) },
                            )
                        }
                    }
                }

                // Readings
                item {
                    WashiCard(contentPadding = 18.dp) {
                        SectionHeader("Readings")
                        Spacer(Modifier.height(10.dp))
                        ReadingRow("On'yomi", kanji.onyomi, showRomaji)
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.height(8.dp))
                        ReadingRow("Kun'yomi", kanji.kunyomi, showRomaji)
                    }
                }

                // Context sentences if available
                val examples = CuratedContent.examplesForKanji(kanji.character)
                if (examples.isNotEmpty()) {
                    item {
                        SectionHeader("Example Sentences")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            examples.forEach { ex ->
                                WashiCard(contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                                    Text(ex.sentence, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.titleMedium)
                                    Text(ex.reading, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text(ex.english, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Similar kanji comparisons
                val similar = CuratedContent.similarKanjiPairs.filter { it.left == kanji.character || it.right == kanji.character }
                if (similar.isNotEmpty()) {
                    item {
                        SectionHeader("Similar Characters")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            similar.forEach { pair ->
                                val other = if (pair.left == kanji.character) pair.right else pair.left
                                WashiCard(onClick = { onOpenSimilarKanji(other) }, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("${pair.left} / ${pair.right}", fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(pair.tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Related vocabulary
                if (relatedVocab.isNotEmpty()) {
                    item { SectionHeader("Related Vocabulary", subtitle = "${relatedVocab.size} words containing ${kanji.character}") }
                    items(relatedVocab, key = { it.id }) { v ->
                        WashiCard(onClick = { onOpenVocab(v.id) }, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(v.word, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        JlptBadge(v.jlpt)
                                    }
                                    Text(v.reading, fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v.meanings.take(2).joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { onSpeak(v.word) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce word")
                                }
                            }
                        }
                    }
                }

                // Learning history
                if (history.isNotEmpty()) {
                    item {
                        WashiCard(contentPadding = 16.dp) {
                            SectionHeader("Review History")
                            Spacer(Modifier.height(8.dp))
                            history.take(5).forEach { h ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${DateUtils.formatShortDate(h.reviewedAt)} · ${h.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    JlptBadge(h.rating, highlight = h.rating == "AGAIN")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Source: ${kanji.source}. Stroke paths: KanjiVG (CC BY-SA 3.0).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ReadingRow(title: String, readings: List<String>, showRomaji: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (readings.isEmpty()) {
            Text("—", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                text = readings.joinToString("  ·  "),
                fontFamily = NotoSansJpFontFamily,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (showRomaji) {
                Text(
                    text = readings.joinToString(" · ") { JapaneseTextUtils.kanaToRomaji(it) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
