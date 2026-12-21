package com.kotoba.jlpt.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.jlpt.R
import com.kotoba.jlpt.core.designsystem.JlptBadge
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.LearningGoalFocus
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily
import com.kotoba.jlpt.widget.KotobaWidgetUpdater

@Composable
fun OnboardingScreen(
    onComplete: (JlptLevel, LearningGoalFocus, Int) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedLevel by remember { mutableStateOf(JlptLevel.N5) }
    var selectedFocus by remember { mutableStateOf(LearningGoalFocus.BOTH) }
    var dailyGoal by remember { mutableIntStateOf(5) }
    var pinFeedback by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
        ) {
            // Top bar with Back & Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (step > 0) {
                    IconButton(onClick = { step-- }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(5) { idx ->
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (idx == step) 22.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx <= step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
                TextButton(
                    onClick = { onComplete(selectedLevel, selectedFocus, dailyGoal) },
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboarding_step",
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (currentStep) {
                        0 -> WelcomeStep()
                        1 -> LevelStep(selectedLevel) { selectedLevel = it }
                        2 -> FocusStep(selectedFocus) { selectedFocus = it }
                        3 -> DailyGoalStep(dailyGoal) { dailyGoal = it }
                        4 -> WidgetSetupStep(
                            level = selectedLevel,
                            feedback = pinFeedback,
                            onPin = {
                                val ok = KotobaWidgetUpdater.requestPinWidget(context, WidgetType.KANJI_MOMENT)
                                pinFeedback = if (ok) {
                                    "Launcher pin prompt opened. You can add more widgets anytime in Widget Studio."
                                } else {
                                    "Automatic pinning isn't supported on this launcher. Long-press your home screen → Widgets → Kotoba."
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            KotobaPrimaryButton(
                text = if (step < 4) "Continue" else "Start Learning",
                icon = if (step < 4) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check,
                onClick = {
                    if (step < 4) step++ else onComplete(selectedLevel, selectedFocus, dailyGoal)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_continue_button"),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WashiCard(contentPadding = 28.dp) {
            Image(
                painter = painterResource(R.drawable.kotoba_logo_mark),
                contentDescription = "Kotoba logo",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Kotoba",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "言葉 · ことば",
                fontFamily = NotoSansJpFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Japanese, in quiet daily moments.",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Learn JLPT N5, N4, and N3 kanji, vocabulary, and stroke order offline — paired with native home-screen widgets that keep words in view all day. Permanently free, no account needed.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LevelStep(selected: JlptLevel, onSelect: (JlptLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Where are you starting?", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Level tags follow commonly accepted JLPT study classifications, not official exam lists.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        listOf(
            Triple(JlptLevel.N5, "Complete Beginner / N5", "79 core kanji · 718 words · daily essentials"),
            Triple(JlptLevel.N4, "Elementary / N4", "166 kanji · 668 words · everyday conversations"),
            Triple(JlptLevel.N3, "Intermediate / N3", "367 kanji · 2,140 words · reading bridge"),
        ).forEach { (lvl, title, desc) ->
            OptionCard(title, desc, selected == lvl, badge = lvl.label) { onSelect(lvl) }
        }
    }
}

@Composable
private fun FocusStep(selected: LearningGoalFocus, onSelect: (LearningGoalFocus) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Choose your learning focus", style = MaterialTheme.typography.headlineMedium)
        Text(
            "You can switch modes anytime from the Practice or Library tabs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        listOf(
            Triple(LearningGoalFocus.BOTH, "Kanji & Vocabulary", "Balanced daily kanji cards, readings, and words"),
            Triple(LearningGoalFocus.KANJI, "Kanji Mastery", "Meanings, on/kun readings, and stroke-order writing"),
            Triple(LearningGoalFocus.VOCAB, "Vocabulary Builder", "High-frequency words with kana and audio"),
            Triple(LearningGoalFocus.KANA, "Hiragana & Katakana", "Build script fluency before jumping into kanji"),
        ).forEach { (focus, title, desc) ->
            OptionCard(title, desc, selected == focus) { onSelect(focus) }
        }
    }
}

@Composable
private fun DailyGoalStep(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Daily new card pace", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Consistent small sessions beat burnout. Default is 5 new cards per day.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        listOf(
            3 to "Gentle · ~3 minutes/day",
            5 to "Recommended · ~5 minutes/day",
            10 to "Steady · ~10 minutes/day",
            15 to "Focused · ~15 minutes/day",
        ).forEach { (count, desc) ->
            OptionCard("$count new cards / day", desc, selected == count) { onSelect(count) }
        }
    }
}

@Composable
private fun WidgetSetupStep(
    level: JlptLevel,
    feedback: String?,
    onPin: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Add a home-screen widget", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Passive exposure strengthens memory between active review sessions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Realistic native widget preview
        WashiCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    JlptBadge(level.label, highlight = true)
                    Text("Kanji", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Next ↻", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("日", fontFamily = NotoSansJpFontFamily, fontSize = 54.sp, color = MaterialTheme.colorScheme.onSurface)
                Column {
                    Text("sun, day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("ひ · ニチ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("hi / nichi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        KotobaSecondaryButton(
            text = "Add to Home Screen",
            icon = Icons.Rounded.Widgets,
            onClick = onPin,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_pin_widget_button"),
        )
        if (feedback != null) {
            Text(feedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
        Text(
            "Lock-screen widgets depend on your Android version and launcher. Kotoba includes native lock-screen widget metadata where supported, plus an optional notification alternative in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (badge != null) JlptBadge(badge, highlight = selected)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
