package com.kotoba.jlpt.core.navigation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kotoba.jlpt.KotobaApplication
import com.kotoba.jlpt.core.audio.TtsAvailability
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.ReviewHistoryEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.database.WritingProgressEntity
import com.kotoba.jlpt.core.model.CardType
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.LearningGoalFocus
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.SessionOrder
import com.kotoba.jlpt.core.model.ThemeMode
import com.kotoba.jlpt.core.model.UserPreferences
import com.kotoba.jlpt.core.model.ValidationStrictness
import com.kotoba.jlpt.core.model.WidgetInterval
import com.kotoba.jlpt.core.model.WidgetRotationStrategy
import com.kotoba.jlpt.core.model.WidgetTheme
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.data.repository.UndoSnapshot
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.feature.flashcards.FlashcardItem
import com.kotoba.jlpt.feature.flashcards.FlashcardSessionUiState
import com.kotoba.jlpt.feature.home.TodayUiState
import com.kotoba.jlpt.widget.KotobaWidgetUpdater
import com.kotoba.jlpt.workers.KotobaNotificationHelper
import com.kotoba.jlpt.workers.KotobaWorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KotobaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KotobaApplication
    private val repo = app.container.repository
    private val prefsManager = app.container.preferences
    private val tts = app.container.ttsManager
    private val timeProvider = app.container.timeProvider

    val prefs: StateFlow<UserPreferences> = prefsManager.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences(),
    )

    val allKanji: StateFlow<List<KanjiEntity>> = repo.observeAllKanji().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val n5Vocab: StateFlow<List<VocabularyEntity>> = repo.observeVocabByLevel("N5").stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val n4Vocab: StateFlow<List<VocabularyEntity>> = repo.observeVocabByLevel("N4").stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val n3Vocab: StateFlow<List<VocabularyEntity>> = repo.observeVocabByLevel("N3").stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val decks: StateFlow<List<DeckEntity>> = repo.observeDecks().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val reviewStates: StateFlow<List<ReviewStateEntity>> = repo.observeReviewStates().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val dailyHistory: StateFlow<List<DailyProgressEntity>> = repo.observeAllDailyProgress().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val writingProgress: StateFlow<List<WritingProgressEntity>> = repo.observeAllWritingProgress().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recentHistory: StateFlow<List<ReviewHistoryEntity>> = repo.observeRecentHistory(20).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val favoriteIds: StateFlow<Set<String>> = repo.observeFavoriteIds().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )
    val widgetConfigs: StateFlow<List<WidgetConfigurationEntity>> = repo.observeWidgetConfigs().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val ttsAvailability: StateFlow<TtsAvailability> = tts.availability

    private val _levelCounts = MutableStateFlow<Map<String, Pair<Int, Int>>>(emptyMap())
    val levelCounts: StateFlow<Map<String, Pair<Int, Int>>> = _levelCounts.asStateFlow()

    data class SnackbarEvent(
        val message: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null,
    )

    private val _snackbarEvent = MutableStateFlow<SnackbarEvent?>(null)
    val snackbarEvent: StateFlow<SnackbarEvent?> = _snackbarEvent.asStateFlow()

    private val _flashcardState = MutableStateFlow<FlashcardSessionUiState?>(null)
    val flashcardState: StateFlow<FlashcardSessionUiState?> = _flashcardState.asStateFlow()

    private var lastUndo: UndoSnapshot? = null

    val todayState: StateFlow<TodayUiState> = combine(
        prefs,
        allKanji,
        n5Vocab,
        reviewStates,
        dailyHistory,
    ) { p, kanji, vocab, states, daily ->
        val now = timeProvider.nowMillis()
        val todayKey = timeProvider.todayKey()
        val todayRow = daily.firstOrNull { it.localDate == todayKey }
        val (streak, _) = Sm2Scheduler.calculateStreaks(daily, now)
        val dueCount = states.count { it.masteryStatus != MasteryStatus.NEW.name && it.nextDueAt <= now }
        val newStudied = todayRow?.newCardsStudied ?: 0
        val newRemaining = (p.dailyNewGoal - newStudied).coerceAtLeast(0)
        val levelKanji = kanji.filter { it.jlpt == p.targetLevel.label }.ifEmpty { kanji }
        val dayHash = todayKey.hashCode().let { if (it < 0) -it else it }
        val todayKanji = levelKanji.takeIf { it.isNotEmpty() }?.let { it[dayHash % it.size] }
        val todayVocab = vocab.takeIf { it.isNotEmpty() }?.let { it[dayHash % it.size] }
        val learnedCount = states.filter { it.masteryStatus != MasteryStatus.NEW.name }.map { it.cardId }.distinct().size
        TodayUiState(
            prefs = p,
            todayKanji = todayKanji,
            todayVocab = todayVocab,
            streak = streak,
            dueCount = dueCount,
            newRemaining = newRemaining,
            todayProgress = todayRow,
            recentHistory = recentHistory.value,
            learnedCount = learnedCount,
            activeWidgetCount = KotobaWidgetUpdater.getAllActiveWidgetIds(app).size,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TodayUiState(UserPreferences(), null, null, 0, 0, 5, null, emptyList(), 0, 0),
    )

    init {
        viewModelScope.launch {
            app.container.seedImporter.ensureSeeded()
            _levelCounts.value = repo.getLevelCounts()
        }
    }

    fun clearSnackbar() { _snackbarEvent.value = null }
    fun showMessage(msg: String) { _snackbarEvent.value = SnackbarEvent(msg) }

    fun speak(text: String) {
        tts.setSpeechRate(prefs.value.audioSpeed)
        val ok = tts.speak(text)
        if (!ok) {
            _snackbarEvent.value = when (tts.availability.value) {
                TtsAvailability.MissingJapaneseVoice -> SnackbarEvent(
                    message = "Japanese voice isn't installed yet.",
                    actionLabel = "Install",
                    onAction = { tts.openVoiceInstallSettings() },
                )
                TtsAvailability.Initializing -> SnackbarEvent(
                    message = "Speech engine is still warming up. Try again in a moment.",
                )
                else -> SnackbarEvent(
                    message = "Japanese speech is unavailable. Check your device TTS settings.",
                    actionLabel = "Settings",
                    onAction = { tts.openTtsSettings() },
                )
            }
        }
    }

    fun openInstallTtsVoice() = tts.openVoiceInstallSettings()
    fun openTtsSettings() = tts.openTtsSettings()
    fun refreshTts() = tts.refreshAvailability()

    // --- Onboarding & preferences ---
    fun completeOnboarding(level: JlptLevel, focus: LearningGoalFocus, dailyGoal: Int) {
        viewModelScope.launch { prefsManager.completeOnboarding(level, focus, dailyGoal) }
    }
    fun updateTheme(mode: ThemeMode) { viewModelScope.launch { prefsManager.updateTheme(mode) } }
    fun updateTargetLevel(level: JlptLevel) { viewModelScope.launch { prefsManager.updateTargetLevel(level) } }
    fun updateDailyGoals(newGoal: Int, reviewGoal: Int) { viewModelScope.launch { prefsManager.updateDailyGoals(newGoal, reviewGoal) } }
    fun updateRomaji(show: Boolean) { viewModelScope.launch { prefsManager.updateShowRomaji(show) } }
    fun updateHints(show: Boolean) { viewModelScope.launch { prefsManager.updateShowHints(show) } }
    fun updateHaptics(enabled: Boolean) { viewModelScope.launch { prefsManager.updateHaptics(enabled) } }
    fun updateAudioSpeed(speed: Float) {
        tts.setSpeechRate(speed)
        viewModelScope.launch { prefsManager.updateAudioSpeed(speed) }
    }
    fun updateStrictness(strictness: ValidationStrictness) { viewModelScope.launch { prefsManager.updateStrictness(strictness) } }
    fun setExamWindowDays(days: Int) {
        viewModelScope.launch {
            prefsManager.updateExamDate(timeProvider.nowMillis() + days * DateUtils.DAY_MILLIS)
        }
    }
    fun updateReminders(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsManager.updateReminders(enabled, hour, minute)
            KotobaWorkScheduler.scheduleDailyReminder(app, enabled, hour, minute)
        }
    }
    fun updateLockScreenNotification(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.updateLockScreenNotification(enabled)
            if (enabled) KotobaNotificationHelper.showLockScreenCardNotification(app)
            else KotobaNotificationHelper.dismissLockScreenCardNotification(app)
        }
    }

    // --- Favorites & details ---
    fun toggleFavorite(cardId: String, type: CardType) {
        viewModelScope.launch { repo.toggleFavorite(cardId, type) }
    }
    suspend fun getKanjiByChar(ch: String): KanjiEntity? = repo.getKanjiByChar(ch)
    suspend fun getStrokes(charId: String): List<StrokeEntity> = repo.getStrokes(charId)
    fun observeKanji(id: String) = repo.observeKanji(id)
    fun observeVocab(id: String) = repo.observeVocab(id)
    fun observeVocabForKanji(ch: String) = repo.observeVocabForKanji(ch)
    fun observeCardHistory(cardId: String) = repo.observeCardHistory(cardId)

    fun recordWritingCompleted(charId: String, evaluated: Int, accepted: Int) {
        viewModelScope.launch { repo.recordWritingCompletion(charId, evaluated, accepted) }
    }

    // --- Flashcard sessions ---
    fun startFlashcardSession(mode: LearningMode, order: SessionOrder = SessionOrder.DUE_FIRST) {
        viewModelScope.launch {
            app.container.seedImporter.ensureSeeded()
            val p = prefs.value
            val now = timeProvider.nowMillis()
            val stateMap = reviewStates.value.filter { it.learningMode == mode.name }.associateBy { it.cardId }
            val levels = listOf(p.targetLevel.label)

            val rawItems: List<FlashcardItem> = when (mode) {
                LearningMode.KANA_RECOGNITION -> (CuratedContent.hiragana + CuratedContent.katakana).map { FlashcardItem.Kana(it) }
                LearningMode.VOCAB_TO_MEANING, LearningMode.MEANING_TO_VOCAB ->
                    repo.getVocabByLevels(levels).map { FlashcardItem.Vocab(it) }
                LearningMode.MIXED -> {
                    val k = repo.getKanjiByLevels(levels).take(12).map { FlashcardItem.Kanji(it) }
                    val v = repo.getVocabByLevels(levels).take(12).map { FlashcardItem.Vocab(it) }
                    (k + v).shuffled()
                }
                else -> repo.getKanjiByLevels(levels).map { FlashcardItem.Kanji(it) }
            }

            val byId = rawItems.associateBy { it.cardId }
            val orderedIds = when (order) {
                SessionOrder.DUE_FIRST -> Sm2Scheduler.prioritizeQueue(
                    candidateIds = rawItems.map { it.cardId },
                    stateByCardId = stateMap,
                    nowMillis = now,
                    dailyNewRemaining = p.dailyNewGoal.coerceAtLeast(10),
                )
                SessionOrder.DIFFICULTY -> rawItems.sortedByDescending { stateMap[it.cardId]?.lapseCount ?: 0 }.take(20).map { it.cardId }
                SessionOrder.SHUFFLED -> rawItems.map { it.cardId }.shuffled().take(20)
                SessionOrder.ORDERED -> rawItems.map { it.cardId }.take(20)
            }
            val queue = orderedIds.mapNotNull { byId[it] }.ifEmpty { rawItems.take(15) }
            lastUndo = null
            _flashcardState.value = FlashcardSessionUiState(
                mode = mode,
                order = order,
                queue = queue,
                currentIndex = 0,
                isRevealed = false,
                isPaused = false,
                completedCount = 0,
                correctCount = 0,
                canUndo = false,
                favoriteIds = favoriteIds.value,
                statesByCardId = stateMap,
                showRomaji = p.showRomaji,
                showPronunciationHints = p.showPronunciationHints,
                hapticsEnabled = p.hapticsEnabled,
            )
        }
    }

    fun revealFlashcard() {
        _flashcardState.value = _flashcardState.value?.copy(isRevealed = true)
    }

    fun togglePauseFlashcard() {
        _flashcardState.value = _flashcardState.value?.let { it.copy(isPaused = !it.isPaused) }
    }

    fun rateFlashcard(rating: ReviewRating, durationMs: Long) {
        val st = _flashcardState.value ?: return
        val card = st.currentCard ?: return
        viewModelScope.launch {
            val res = repo.recordReview(
                cardId = card.cardId,
                learningMode = st.mode,
                cardType = card.cardType,
                rating = rating,
                responseDurationMs = durationMs,
                source = "APP",
            )
            if (res != null) {
                val (sched, undo) = res
                lastUndo = undo
                val updatedMap = st.statesByCardId.toMutableMap().apply { put(card.cardId, sched.nextState) }
                // Requeue forgotten card at end once for relearning within session if appropriate
                val nextQueue = if (rating == ReviewRating.AGAIN && st.queue.size < 35) st.queue + card else st.queue
                _flashcardState.value = st.copy(
                    queue = nextQueue,
                    currentIndex = st.currentIndex + 1,
                    isRevealed = false,
                    completedCount = st.completedCount + 1,
                    correctCount = st.correctCount + if (sched.isCorrect) 1 else 0,
                    canUndo = true,
                    statesByCardId = updatedMap,
                )
                KotobaWidgetUpdater.refreshAllWidgets(app, checkRotation = false)
            }
        }
    }

    fun undoLastFlashcard() {
        val snap = lastUndo ?: return
        val st = _flashcardState.value ?: return
        viewModelScope.launch {
            repo.undoLastReview(snap)
            lastUndo = null
            _flashcardState.value = st.copy(
                currentIndex = (st.currentIndex - 1).coerceAtLeast(0),
                isRevealed = true,
                completedCount = (st.completedCount - 1).coerceAtLeast(0),
                correctCount = (st.correctCount - if (snap.wasCorrect) 1 else 0).coerceAtLeast(0),
                canUndo = false,
            )
            KotobaWidgetUpdater.refreshAllWidgets(app, checkRotation = false)
        }
    }

    // --- Custom decks & CSV ---
    fun createCustomDeck(name: String, desc: String) {
        viewModelScope.launch { repo.createCustomDeck(name, desc, prefs.value.targetLevel.label) }
    }
    fun renameCustomDeck(id: String, name: String, desc: String) {
        viewModelScope.launch { repo.renameCustomDeck(id, name, desc) }
    }
    fun deleteCustomDeck(id: String) {
        viewModelScope.launch { repo.deleteCustomDeck(id) }
    }
    fun addCustomCard(deckId: String, front: String, back: String, tags: String) {
        viewModelScope.launch {
            repo.addCardToDeck(deckId, "c_${System.currentTimeMillis()}", CardType.CUSTOM, front, back, tags)
        }
    }
    suspend fun importCsv(deckId: String, csvText: String): String {
        val res = repo.importCsvIntoDeck(deckId, csvText)
        return if (res.errors.isEmpty()) "Imported ${res.rows.size} card(s)."
        else "Imported ${res.rows.size} card(s) with ${res.errors.size} skipped row(s): ${res.errors.first()}"
    }
    suspend fun exportCsv(deckId: String): String = repo.exportDeckCsv(deckId)

    // --- Widgets ---
    fun pinKanjiToWidgets(kanjiId: String) {
        viewModelScope.launch {
            repo.pinKanjiToAllKanjiWidgets(kanjiId)
            KotobaWidgetUpdater.refreshAllWidgets(app, checkRotation = false)
            val count = KotobaWidgetUpdater.getAllActiveWidgetIds(app).size
            _snackbarEvent.value = SnackbarEvent(
                if (count > 0) "Updated active Kotoba widget(s)." else "Add a Kotoba widget to your home screen to display this kanji."
            )
        }
    }

    fun applyWidgetSettings(
        theme: WidgetTheme,
        interval: WidgetInterval,
        strategy: WidgetRotationStrategy,
        levelsCsv: String,
        showReading: Boolean,
        showMeaning: Boolean,
        showRomaji: Boolean,
    ) {
        viewModelScope.launch {
            prefsManager.updateWidgetDefaults(theme, interval)
            val existing = repo.getAllWidgetConfigs()
            existing.forEach { cfg ->
                repo.saveWidgetConfig(
                    cfg.copy(
                        themeName = theme.name,
                        rotationIntervalMinutes = interval.minutes,
                        rotationStrategy = strategy.name,
                        jlptLevelsCsv = levelsCsv,
                        showPronunciation = showReading,
                        showMeaning = showMeaning,
                        showRomaji = showRomaji,
                    )
                )
            }
            KotobaWidgetUpdater.refreshAllWidgets(app, checkRotation = false)
        }
    }

    fun rotateAllWidgetsNow() {
        viewModelScope.launch {
            KotobaWidgetUpdater.getAllActiveWidgetIds(app).forEach { (id, type) ->
                KotobaWidgetUpdater.updateWidget(app, id, type, forceRotate = true)
            }
        }
    }

    // --- Backup & Reset ---
    suspend fun exportBackupJson(): String = repo.exportBackupJson()
    suspend fun restoreBackupJson(json: String): Result<Int> = repo.restoreBackupJson(json)
    fun resetProgress() {
        viewModelScope.launch {
            repo.resetUserProgress()
            KotobaWidgetUpdater.refreshAllWidgets(app, checkRotation = false)
        }
    }
}
