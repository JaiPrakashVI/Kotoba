package com.kotoba.jlpt.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kotoba.jlpt.R
import com.kotoba.jlpt.core.audio.TtsAvailability
import com.kotoba.jlpt.core.designsystem.KotobaSecondaryButton
import com.kotoba.jlpt.core.designsystem.SectionHeader
import com.kotoba.jlpt.core.designsystem.SupportKotobaCard
import com.kotoba.jlpt.core.designsystem.WashiCard
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.ThemeMode
import com.kotoba.jlpt.core.model.UserPreferences
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    ttsAvailability: TtsAvailability,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateLevel: (JlptLevel) -> Unit,
    onUpdateDailyGoals: (Int, Int) -> Unit,
    onUpdateRomaji: (Boolean) -> Unit,
    onUpdateHints: (Boolean) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onUpdateAudioSpeed: (Float) -> Unit,
    onTestAudio: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onRefreshTts: () -> Unit,
    onUpdateReminders: (Boolean, Int, Int) -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onOpenLockScreenSetup: () -> Unit,
    onExportBackup: suspend () -> String,
    onRestoreBackup: suspend (String) -> Result<Int>,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onUpdateReminders(true, prefs.reminderHour, prefs.reminderMinute)
        else statusMsg = "Notification permission denied. Reminders remain off."
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportBackup()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    statusMsg = "Backup exported locally."
                }.onFailure { statusMsg = "Failed to export backup." }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrElse {
                    statusMsg = "Could not read backup file."
                    return@launch
                }
                val res = onRestoreBackup(text)
                statusMsg = res.fold(
                    onSuccess = { "Restored $it record(s) successfully." },
                    onFailure = { "Invalid backup file: ${it.message}" },
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset learning progress?") },
            text = { Text("This clears review history, streaks, favorites, and writing stats. Built-in kanji, vocabulary, and custom decks are kept safe.") },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onResetProgress(); statusMsg = "Progress reset." }) {
                    Text("Reset", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } },
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Third-Party Data & Licenses") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• KANJIDIC2 (EDRDG) — CC BY-SA 4.0\nKanji meanings, readings, stroke counts & metadata.")
                    Text("• JMdict (EDRDG) via open-anki-jlpt-decks — CC BY-SA 4.0\nJapanese vocabulary, readings, and glosses.")
                    Text("• KanjiVG (Ulrich Apel, r20250816) — CC BY-SA 3.0\nAuthentic stroke-order vector paths and component metadata.")
                    Text("• kanji-data (davidluzgouveia) — MIT\nJLPT kanji classifications (WaniKani content excluded).")
                    Text("• Inter & Noto Sans JP — SIL Open Font License 1.1\nBundled offline fonts.")
                    Text("Disclaimer: JLPT no longer publishes official exhaustive lists. Levels are commonly accepted study classifications.")
                }
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text("Close") } },
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "Kotoba operates completely offline on your device.\n\n" +
                        "• No accounts, no sign-in, no ads, no subscriptions.\n" +
                        "• No internet permission, analytics, telemetry, or cloud uploads.\n" +
                        "• Optional POST_NOTIFICATIONS permission is only requested if you enable study reminders or the lock-screen notification alternative.\n" +
                        "• Backups and CSV imports/exports use Android's Storage Access Framework solely when you pick a file."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("Close") } },
        )
    }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.kotoba_logo_mark),
                        contentDescription = "Kotoba logo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineLarge)
                        Text("100% offline · Permanently free · No tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (statusMsg != null) {
                item {
                    WashiCard(contentPadding = 12.dp) {
                        Text(statusMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // Widgets
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Widgets & Lock Screen")
                    Spacer(Modifier.height(10.dp))
                    KotobaSecondaryButton("Open Widget Studio", onClick = onOpenWidgetStudio, icon = Icons.Rounded.Widgets, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    KotobaSecondaryButton("Lock Screen Setup", onClick = onOpenLockScreenSetup, icon = Icons.Rounded.Lock, modifier = Modifier.fillMaxWidth())
                }
            }

            // Support / Donate
            item {
                SupportKotobaCard()
            }

            // Appearance
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Appearance")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onUpdateTheme(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Study preferences
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Study Preferences")
                    Spacer(Modifier.height(8.dp))
                    Text("Target JLPT Level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        JlptLevel.coreLevels.forEach { lvl ->
                            FilterChip(selected = prefs.targetLevel == lvl, onClick = { onUpdateLevel(lvl) }, label = { Text(lvl.label) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Daily New Cards: ${prefs.dailyNewGoal}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        listOf(3, 5, 10, 15).forEach { goal ->
                            FilterChip(selected = prefs.dailyNewGoal == goal, onClick = { onUpdateDailyGoals(goal, prefs.dailyReviewGoal) }, label = { Text("$goal") })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SettingSwitch("Show romaji", prefs.showRomaji, onUpdateRomaji)
                    SettingSwitch("Show pronunciation hints on front", prefs.showPronunciationHints, onUpdateHints)
                    SettingSwitch("Gentle haptics", prefs.hapticsEnabled, onUpdateHaptics)
                }
            }

            // Audio
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Japanese Audio (TTS)")
                    Spacer(Modifier.height(6.dp))
                    val ttsLabel = when (ttsAvailability) {
                        TtsAvailability.Initializing -> "Checking device speech engine…"
                        TtsAvailability.Ready -> "Japanese voice ready"
                        TtsAvailability.MissingJapaneseVoice -> "Japanese voice data is missing on this device."
                        TtsAvailability.Unavailable -> "Text-to-speech engine unavailable. Check Android TTS settings."
                    }
                    val statusColor = when (ttsAvailability) {
                        TtsAvailability.Ready -> MaterialTheme.colorScheme.secondary
                        TtsAvailability.Initializing -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Text(ttsLabel, style = MaterialTheme.typography.bodySmall, color = statusColor)
                    Spacer(Modifier.height(6.dp))
                    Text("Speech speed: ${String.format("%.1fx", prefs.audioSpeed)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = prefs.audioSpeed, onValueChange = onUpdateAudioSpeed, valueRange = 0.6f..1.4f)
                    if (ttsAvailability == TtsAvailability.Ready) {
                        KotobaSecondaryButton(
                            "Test Audio (こんにちは)",
                            onClick = onTestAudio,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        KotobaSecondaryButton(
                            "Install Japanese Voice",
                            onClick = onInstallTtsVoice,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KotobaSecondaryButton("TTS Settings", onClick = onOpenTtsSettings, icon = Icons.Rounded.Settings, modifier = Modifier.weight(1f))
                            KotobaSecondaryButton("Check Again", onClick = onRefreshTts, icon = Icons.Rounded.Refresh, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Reminders
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Reminders", subtitle = "Scheduled gently via WorkManager (no exact alarms)")
                    SettingSwitch("Daily study reminder", prefs.remindersEnabled) { enable ->
                        if (!enable) onUpdateReminders(false, prefs.reminderHour, prefs.reminderMinute)
                        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else onUpdateReminders(true, prefs.reminderHour, prefs.reminderMinute)
                    }
                }
            }

            // Data & Privacy
            item {
                WashiCard(contentPadding = 16.dp) {
                    SectionHeader("Backup & Privacy")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KotobaSecondaryButton("Export Backup", { exportLauncher.launch("kotoba_backup.json") }, icon = Icons.Rounded.Backup, modifier = Modifier.weight(1f))
                        KotobaSecondaryButton("Restore", { restoreLauncher.launch(arrayOf("application/json", "*/*")) }, icon = Icons.Rounded.Restore, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KotobaSecondaryButton("Privacy Policy", { showPrivacy = true }, icon = Icons.Rounded.Policy, modifier = Modifier.weight(1f))
                        KotobaSecondaryButton("Licenses", { showLicenses = true }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showResetConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Reset Learning Progress", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
