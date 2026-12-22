package com.kotoba.jlpt.feature.practice

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.ValidationStrictness
import com.kotoba.jlpt.domain.handwriting.StrokeGeometry
import com.kotoba.jlpt.domain.handwriting.StrokePoint

enum class WritingMode(val label: String) {
    GUIDED("Guided"),
    STROKE_ORDER("Stroke Order"),
    MEMORY("Memory"),
}

@Composable
fun HandwritingPracticeScreen(
    charId: String,
    character: String,
    meaning: String,
    reading: String,
    strokes: List<StrokeEntity>,
    initialStrictness: ValidationStrictness,
    onStrictnessChanged: (ValidationStrictness) -> Unit,
    onSpeak: (String) -> Unit,
    onCompleted: (evaluated: Int, accepted: Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var mode by remember { mutableStateOf(WritingMode.GUIDED) }
    var strictness by remember { mutableStateOf(initialStrictness) }
    var currentStrokeIdx by remember(charId) { mutableIntStateOf(0) }
    var evaluatedCount by remember(charId) { mutableIntStateOf(0) }
    var acceptedCount by remember(charId) { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("Draw stroke 1 to begin.") }
    var feedbackPositive by remember { mutableStateOf<Boolean?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var completedReported by remember(charId) { mutableStateOf(false) }

    val refStrokes = remember(strokes) { strokes.map { StrokeGeometry.sampleSvgPath(it.pathData) } }
    val acceptedUserStrokes = remember(charId) { mutableStateListOf<List<StrokePoint>>() }
    var activeStroke by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var replayKey by remember { mutableIntStateOf(0) }
    val replayAnim = remember { Animatable(0f) }

    val isDone = refStrokes.isNotEmpty() && currentStrokeIdx >= refStrokes.size

    LaunchedEffect(isDone) {
        if (isDone && !completedReported) {
            completedReported = true
            onCompleted(evaluatedCount.coerceAtLeast(1), acceptedCount.coerceAtLeast(1))
        }
    }

    LaunchedEffect(replayKey) {
        if (replayKey > 0 && refStrokes.isNotEmpty()) {
            replayAnim.snapTo(0f)
            replayAnim.animateTo(
                targetValue = refStrokes.size.toFloat(),
                animationSpec = tween(refStrokes.size * 450, easing = LinearEasing),
            )
            replayAnim.snapTo(0f)
        }
    }

    val gridColor = MaterialTheme.colorScheme.outline
    val guideColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val nextGuideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    val acceptedColor = MaterialTheme.colorScheme.onSurface
    val drawingColor = MaterialTheme.colorScheme.primary
    val replayColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Handwriting Practice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (mode == WritingMode.MEMORY) meaning else "$meaning · $reading",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onSpeak(reading.ifBlank { character }) }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce")
                }
            }

            // Mode selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WritingMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = {
                            mode = m
                            showHint = false
                        },
                        label = { Text(m.label) },
                    )
                }
            }

            // Progress & strictness row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JlptBadge("Stroke ${(currentStrokeIdx + 1).coerceAtMost(refStrokes.size)} / ${refStrokes.size}", highlight = isDone)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ValidationStrictness.entries.forEach { s ->
                        FilterChip(
                            selected = strictness == s,
                            onClick = {
                                strictness = s
                                onStrictnessChanged(s)
                            },
                            label = { Text(s.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            // Square Japanese genkouyoushi writing canvas
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, gridColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onSizeChanged { canvasSize = it }
                    .testTag("handwriting_canvas"),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .pointerInput(currentStrokeIdx, refStrokes.size, strictness) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (!isDone) activeStroke = listOf(StrokePoint(offset.x, offset.y))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (!isDone) {
                                        activeStroke = activeStroke + StrokePoint(change.position.x, change.position.y)
                                    }
                                },
                                onDragEnd = {
                                    if (!isDone && activeStroke.size >= 2 && refStrokes.isNotEmpty()) {
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val norm = StrokeGeometry.normalizeUserStroke(activeStroke, w, h)
                                        val target = refStrokes[currentStrokeIdx]
                                        val result = StrokeGeometry.validateStroke(norm, target, strictness)
                                        evaluatedCount++
                                        feedback = result.feedback
                                        feedbackPositive = result.accepted
                                        if (result.accepted) {
                                            acceptedCount++
                                            acceptedUserStrokes.add(norm)
                                            currentStrokeIdx++
                                            showHint = false
                                            if (currentStrokeIdx >= refStrokes.size) {
                                                val acc = if (evaluatedCount > 0) (acceptedCount * 100 / evaluatedCount) else 100
                                                feedback = "Complete! $acc% first-try geometric stroke accuracy."
                                            }
                                        }
                                    }
                                    activeStroke = emptyList()
                                },
                                onDragCancel = { activeStroke = emptyList() },
                            )
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val sx = w / StrokeGeometry.REF_SIZE
                    val sy = h / StrokeGeometry.REF_SIZE

                    // Subtle Japanese writing grid crosshairs
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    drawLine(gridColor, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 2f, pathEffect = dash)
                    drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2f, pathEffect = dash)

                    // Reference strokes
                    refStrokes.forEachIndexed { idx, pts ->
                        val showBase = when (mode) {
                            WritingMode.GUIDED -> true
                            WritingMode.STROKE_ORDER -> idx < currentStrokeIdx || showHint
                            WritingMode.MEMORY -> isDone || showHint
                        }
                        if (showBase && pts.size > 1) {
                            val p = Path().apply {
                                moveTo(pts.first().x * sx, pts.first().y * sy)
                                pts.drop(1).forEach { lineTo(it.x * sx, it.y * sy) }
                            }
                            val isNext = idx == currentStrokeIdx && (mode == WritingMode.GUIDED || showHint)
                            val col = when {
                                isNext -> nextGuideColor
                                else -> guideColor
                            }
                            drawPath(p, col, style = Stroke(width = if (isNext) 18f else 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            if (isNext) {
                                drawCircle(nextGuideColor.copy(alpha = 0.9f), radius = 10f, center = Offset(pts.first().x * sx, pts.first().y * sy))
                            }
                        }
                    }

                    // Accepted user strokes
                    acceptedUserStrokes.forEach { pts ->
                        if (pts.size > 1) {
                            val p = Path().apply {
                                moveTo(pts.first().x * sx, pts.first().y * sy)
                                pts.drop(1).forEach { lineTo(it.x * sx, it.y * sy) }
                            }
                            drawPath(p, acceptedColor, style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }

                    // Replay overlay
                    if (replayAnim.value > 0.01f) {
                        refStrokes.forEachIndexed { idx, pts ->
                            val local = (replayAnim.value - idx).coerceIn(0f, 1f)
                            if (local > 0.02f && pts.size > 1) {
                                val slice = StrokeGeometry.partialPath(pts, local)
                                val p = Path().apply {
                                    moveTo(slice.first().x * sx, slice.first().y * sy)
                                    slice.drop(1).forEach { lineTo(it.x * sx, it.y * sy) }
                                }
                                drawPath(p, replayColor, style = Stroke(width = 15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }

                    // Live user drawing stroke
                    if (activeStroke.size > 1) {
                        val p = Path().apply {
                            moveTo(activeStroke.first().x, activeStroke.first().y)
                            activeStroke.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, drawingColor, style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }

            // Feedback bar
            WashiCard(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isDone) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when (feedbackPositive) {
                            true -> MaterialTheme.colorScheme.secondary
                            false -> MaterialTheme.colorScheme.primary
                            null -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }

            // Action controls
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = {
                    if (acceptedUserStrokes.isNotEmpty()) {
                        acceptedUserStrokes.removeAt(acceptedUserStrokes.lastIndex)
                        currentStrokeIdx = (currentStrokeIdx - 1).coerceAtLeast(0)
                        completedReported = false
                        feedback = "Last stroke undone."
                        feedbackPositive = null
                    }
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                }
                IconButton(onClick = {
                    acceptedUserStrokes.clear()
                    currentStrokeIdx = 0
                    evaluatedCount = 0
                    acceptedCount = 0
                    completedReported = false
                    feedback = "Canvas cleared. Draw stroke 1."
                    feedbackPositive = null
                }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear canvas")
                }
                IconButton(onClick = { showHint = !showHint }) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Show hint", tint = if (showHint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { replayKey++ }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Replay animation")
                }
            }

            if (isDone) {
                KotobaPrimaryButton(
                    text = "Practice Again",
                    onClick = {
                        acceptedUserStrokes.clear()
                        currentStrokeIdx = 0
                        evaluatedCount = 0
                        acceptedCount = 0
                        completedReported = false
                        feedback = "Draw stroke 1 to begin."
                        feedbackPositive = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(
                text = "Note: Stroke checking uses geometric order, position, and direction tolerances against KanjiVG paths — it is a learning guide, not a certified handwriting recognition model.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
