package com.kotoba.jlpt.feature.widgets

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.designsystem.KotobaPrimaryButton
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.WidgetInterval
import com.kotoba.jlpt.core.model.WidgetRotationStrategy
import com.kotoba.jlpt.core.model.WidgetTheme
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.ui.theme.NotoSansJpFontFamily
import com.kotoba.jlpt.widget.KotobaWidgetUpdater

@Composable
fun WidgetStudioScreen(
    configs: List<WidgetConfigurationEntity>,
    decks: List<DeckEntity>,
    defaultTheme: WidgetTheme,
    defaultInterval: WidgetInterval,
    onSaveDefaultsAndApply: (WidgetTheme, WidgetInterval, WidgetRotationStrategy, String, Boolean, Boolean, Boolean) -> Unit,
    onRotateAllNow: () -> Unit,
    onOpenLockScreenSetup: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(WidgetType.KANJI_MOMENT) }
    var selectedTheme by remember { mutableStateOf(defaultTheme) }
    var selectedInterval by remember { mutableStateOf(defaultInterval) }
    var selectedStrategy by remember { mutableStateOf(WidgetRotationStrategy.RANDOM) }
    var selectedLevels by remember { mutableStateOf(setOf(JlptLevel.N5.label)) }
    var showReading by remember { mutableStateOf(true) }
    var showMeaning by remember { mutableStateOf(true) }
    var showRomaji by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Widget Studio", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    onRotateAllNow()
                    statusMessage = "Rotated active widgets."
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rotate all widgets now")
                }
            }

            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Live preview card styled with chosen WidgetTheme
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(selectedTheme.bgColor),
                        border = BorderStroke(1.dp, Color(selectedTheme.borderColor)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${selectedLevels.joinToString("/")} · ${selectedType.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(selectedTheme.accent),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("Next ↻", style = MaterialTheme.typography.labelSmall, color = Color(selectedTheme.textSecondary))
                            }
                            Spacer(Modifier.height(10.dp))
                            when (selectedType) {
                                WidgetType.DAILY_QUOTE -> {
                                    Text("継続は力なり。", fontFamily = NotoSansJpFontFamily, fontSize = 22.sp, color = Color(selectedTheme.textPrimary))
                                    if (showReading) Text("けいぞくはちからなり。", fontFamily = NotoSansJpFontFamily, style = MaterialTheme.typography.bodySmall, color = Color(selectedTheme.textSecondary))
                                    if (showMeaning) Text("Continuity is strength.", style = MaterialTheme.typography.bodyMedium, color = Color(selectedTheme.textPrimary))
                                }
                                WidgetType.DAILY_PROGRESS -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("5", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(selectedTheme.accent))
                                            Text("streak", style = MaterialTheme.typography.labelSmall, color = Color(selectedTheme.textSecondary))
                                        }
                                        Column {
                                            Text("12", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(selectedTheme.textPrimary))
                                            Text("due", style = MaterialTheme.typography.labelSmall, color = Color(selectedTheme.textSecondary))
                                        }
                                        Column {
                                            Text("42", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(selectedTheme.textPrimary))
                                            Text("learned", style = MaterialTheme.typography.labelSmall, color = Color(selectedTheme.textSecondary))
                                        }
                                    }
                                }
                                else -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                        Text(
                                            text = if (selectedType == WidgetType.VOCAB_MOMENT) "言葉" else "日",
                                            fontFamily = NotoSansJpFontFamily,
                                            fontSize = if (selectedType == WidgetType.VOCAB_MOMENT) 36.sp else 54.sp,
                                            color = Color(selectedTheme.textPrimary),
                                        )
                                        Column {
                                            if (showMeaning) Text(
                                                if (selectedType == WidgetType.VOCAB_MOMENT) "word, language" else "sun, day",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(selectedTheme.textPrimary),
                                            )
                                            if (showReading) Text(
                                                if (selectedType == WidgetType.VOCAB_MOMENT) "ことば" else "ひ · ニチ",
                                                fontFamily = NotoSansJpFontFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(selectedTheme.textSecondary),
                                            )
                                            if (showRomaji) Text(
                                                if (selectedType == WidgetType.VOCAB_MOMENT) "kotoba" else "hi / nichi",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(selectedTheme.textSecondary),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Widget type selector
                item {
                    SectionHeader("Widget Type", subtitle = "${configs.size} active instance(s) configured")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetType.entries.forEach { t ->
                            FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.shortLabel) })
                        }
                    }
                }

                // Theme selector (all 7 themes)
                item {
                    SectionHeader("Theme")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetTheme.entries.forEach { th ->
                            FilterChip(selected = selectedTheme == th, onClick = { selectedTheme = th }, label = { Text(th.label) })
                        }
                    }
                }

                // JLPT Levels
                item {
                    SectionHeader("JLPT Levels")
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JlptLevel.coreLevels.forEach { lvl ->
                            val isOn = lvl.label in selectedLevels
                            FilterChip(
                                selected = isOn,
                                onClick = {
                                    selectedLevels = if (isOn && selectedLevels.size > 1) selectedLevels - lvl.label else selectedLevels + lvl.label
                                },
                                label = { Text(lvl.label) },
                            )
                        }
                    }
                }

                // Rotation interval
                item {
                    SectionHeader("Rotation Interval", subtitle = "Best-effort via WorkManager (system Doze may delay)")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetInterval.entries.forEach { interval ->
                            FilterChip(selected = selectedInterval == interval, onClick = { selectedInterval = interval }, label = { Text(interval.label) })
                        }
                    }
                }

                // Rotation strategy
                item {
                    SectionHeader("Rotation Strategy")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetRotationStrategy.entries.forEach { strat ->
                            FilterChip(selected = selectedStrategy == strat, onClick = { selectedStrategy = strat }, label = { Text(strat.label) })
                        }
                    }
                }

                // Display toggles
                item {
                    WashiCard(contentPadding = 16.dp) {
                        ToggleRow("Show kana reading", showReading) { showReading = it }
                        ToggleRow("Show English meaning", showMeaning) { showMeaning = it }
                        ToggleRow("Show romaji", showRomaji) { showRomaji = it }
                    }
                }

                // Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KotobaPrimaryButton(
                            text = "Add ${selectedType.shortLabel} Widget to Home Screen",
                            icon = Icons.Rounded.Widgets,
                            onClick = {
                                onSaveDefaultsAndApply(
                                    selectedTheme, selectedInterval, selectedStrategy,
                                    selectedLevels.joinToString(","), showReading, showMeaning, showRomaji,
                                )
                                val ok = KotobaWidgetUpdater.requestPinWidget(context, selectedType)
                                statusMessage = if (ok) {
                                    "Pin prompt opened for ${selectedType.label}."
                                } else {
                                    "Settings saved! Long-press your home screen → Widgets → Kotoba to place it."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("studio_pin_widget_btn"),
                        )
                        KotobaSecondaryButton(
                            text = "Save & Apply to Active Widgets",
                            onClick = {
                                onSaveDefaultsAndApply(
                                    selectedTheme, selectedInterval, selectedStrategy,
                                    selectedLevels.joinToString(","), showReading, showMeaning, showRomaji,
                                )
                                statusMessage = "Applied theme, interval, and display preferences to active widgets."
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        KotobaSecondaryButton(
                            text = "Lock Screen Setup Guide",
                            icon = Icons.Rounded.Lock,
                            onClick = onOpenLockScreenSetup,
                            modifier = Modifier.fillMaxWidth().testTag("studio_lockscreen_btn"),
                        )
                        if (statusMessage != null) {
                            Text(statusMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun LockScreenSetupScreen(
    notificationAlternativeEnabled: Boolean,
    onToggleNotificationAlternative: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var permNote by remember { mutableStateOf<String?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onToggleNotificationAlternative(true)
            permNote = "Optional lock-screen learning notification enabled."
        } else {
            onToggleNotificationAlternative(false)
            permNote = "Notification permission denied. Native widgets still work independently."
        }
    }

    val compatibilityNote = when {
        Build.VERSION.SDK_INT >= 35 -> "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}): Native lock-screen widget hosting depends on your device maker and launcher. Kotoba declares keyguard widget support."
        else -> "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}): Native lock-screen widget support varies by manufacturer on this OS version."
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Lock Screen Setup", style = MaterialTheme.typography.titleLarge)
            }
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    WashiCard(contentPadding = 18.dp) {
                        SectionHeader("Native Widget Compatibility", subtitle = "Device-dependent status")
                        Spacer(Modifier.height(8.dp))
                        Text(compatibilityNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    WashiCard(contentPadding = 18.dp) {
                        SectionHeader("How to Add on Supported Devices")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "1. Open device Settings → Lock screen → Widgets (or long-press your lock screen if supported).\n" +
                                "2. Choose Kotoba.\n" +
                                "3. Recommended read-only widgets for lock screens: Kanji of the Moment, Vocabulary of the Moment, or Daily Japanese Quote.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                item {
                    WashiCard(contentPadding = 18.dp) {
                        SectionHeader("Notification Alternative", subtitle = "Not a lock-screen widget")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "If your device doesn't support native lock-screen widgets, you can optionally show a quiet ordinary notification with a daily kanji. You can dismiss or disable it anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        ToggleRow("Enable lock-screen notification", notificationAlternativeEnabled) { enable ->
                            if (!enable) {
                                onToggleNotificationAlternative(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleNotificationAlternative(true)
                            }
                        }
                        if (permNote != null) {
                            Text(permNote!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
