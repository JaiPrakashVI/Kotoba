package com.kotoba.jlpt.data.repository

import androidx.room.withTransaction
import com.kotoba.jlpt.core.common.BackupCodec
import com.kotoba.jlpt.core.common.BackupPayload
import com.kotoba.jlpt.core.common.CsvCodec
import com.kotoba.jlpt.core.common.CsvParseResult
import com.kotoba.jlpt.core.common.CsvRow
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.common.TimeProvider
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.DeckCardEntity
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.database.FavoriteEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.KotobaDatabase
import com.kotoba.jlpt.core.database.ReviewHistoryEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.database.WritingProgressEntity
import com.kotoba.jlpt.core.model.CardType
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.WidgetRotationStrategy
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.domain.review.Sm2ScheduleResult
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.domain.widget.WidgetRotationEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class UndoSnapshot(
    val previousState: ReviewStateEntity?,
    val cardId: String,
    val learningMode: String,
    val wasCorrect: Boolean,
    val wasNew: Boolean,
    val localDate: String,
)

class KotobaRepository(
    private val db: KotobaDatabase,
    private val timeProvider: TimeProvider,
) {
    // --- Curriculum queries ---
    fun observeAllKanji(): Flow<List<KanjiEntity>> = db.kanjiDao().observeAll()
    fun observeKanjiByLevel(level: String): Flow<List<KanjiEntity>> = db.kanjiDao().observeByLevel(level)
    fun observeKanji(id: String): Flow<KanjiEntity?> = db.kanjiDao().observeById(id)
    suspend fun getKanji(id: String): KanjiEntity? = db.kanjiDao().getById(id)
    suspend fun getKanjiByChar(ch: String): KanjiEntity? = db.kanjiDao().getByCharacter(ch)
    fun searchKanji(query: String): Flow<List<KanjiEntity>> =
        db.kanjiDao().search(JapaneseTextUtils.normalizeForSearch(query))

    fun observeRadicals(): Flow<List<String>> = db.kanjiDao().observeRadicals()

    fun observeVocabByLevel(level: String): Flow<List<VocabularyEntity>> = db.vocabularyDao().observeByLevel(level)
    fun observeVocab(id: String): Flow<VocabularyEntity?> = db.vocabularyDao().observeById(id)
    suspend fun getVocab(id: String): VocabularyEntity? = db.vocabularyDao().getById(id)
    fun observeVocabForKanji(ch: String): Flow<List<VocabularyEntity>> = db.vocabularyDao().observeByKanji(ch)
    suspend fun getVocabForKanji(ch: String): List<VocabularyEntity> = db.vocabularyDao().getByKanji(ch)
    fun searchVocab(query: String): Flow<List<VocabularyEntity>> =
        db.vocabularyDao().search(JapaneseTextUtils.normalizeForSearch(query))

    suspend fun getKanjiByLevels(levels: List<String>): List<KanjiEntity> =
        db.kanjiDao().getByLevels(levels.ifEmpty { listOf("N5") })

    suspend fun getVocabByLevels(levels: List<String>): List<VocabularyEntity> =
        db.vocabularyDao().getByLevels(levels.ifEmpty { listOf("N5") })

    suspend fun getStrokes(charId: String): List<StrokeEntity> = db.strokeDao().getByCharId(charId)

    // --- Progress & review flows ---
    fun observeReviewStates(): Flow<List<ReviewStateEntity>> = db.reviewDao().observeAllStates()
    fun observeStatesForCard(cardId: String): Flow<List<ReviewStateEntity>> = db.reviewDao().observeStatesForCard(cardId)
    fun observeRecentHistory(limit: Int = 20): Flow<List<ReviewHistoryEntity>> = db.reviewDao().observeRecentHistory(limit)
    fun observeCardHistory(cardId: String): Flow<List<ReviewHistoryEntity>> = db.reviewDao().observeHistoryForCard(cardId)
    fun observeWeakStates(limit: Int = 30): Flow<List<ReviewStateEntity>> = db.reviewDao().observeWeakStates(limit)

    fun observeAllDailyProgress(): Flow<List<DailyProgressEntity>> = db.progressDao().observeAllDaily()
    fun observeTodayProgress(): Flow<DailyProgressEntity?> = db.progressDao().observeDaily(timeProvider.todayKey())
    fun observeAllWritingProgress(): Flow<List<WritingProgressEntity>> = db.progressDao().observeAllWriting()

    fun observeFavorites(): Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
    fun observeFavoriteIds(): Flow<Set<String>> = db.favoriteDao().observeAll().map { list -> list.map { it.cardId }.toSet() }
    fun observeIsFavorite(cardId: String): Flow<Boolean> = db.favoriteDao().observeIsFavorite(cardId)

    // --- Decks ---
    fun observeDecks(): Flow<List<DeckEntity>> = db.deckDao().observeAllDecks()
    fun observeDeckCards(deckId: String): Flow<List<DeckCardEntity>> = db.deckDao().observeDeckCards(deckId)
    fun observeDeckCount(deckId: String): Flow<Int> = db.deckDao().observeCardCount(deckId)

    suspend fun toggleFavorite(cardId: String, cardType: CardType) {
        val current = db.favoriteDao().getAll().any { it.cardId == cardId }
        if (current) {
            db.favoriteDao().delete(cardId)
        } else {
            db.favoriteDao().insert(FavoriteEntity(cardId, cardType.name, timeProvider.nowMillis()))
        }
    }

    /**
     * Records a flashcard rating transactionally using SM-2. Duplicate interaction tokens
     * (e.g., rapid widget double taps) are ignored safely.
     */
    suspend fun recordReview(
        cardId: String,
        learningMode: LearningMode,
        cardType: CardType,
        rating: ReviewRating,
        responseDurationMs: Long = 0L,
        source: String = "APP",
        interactionToken: String = UUID.randomUUID().toString(),
    ): Pair<Sm2ScheduleResult, UndoSnapshot>? {
        val now = timeProvider.nowMillis()
        val today = timeProvider.todayKey()
        return db.withTransaction {
            if (interactionToken.isNotBlank() && db.reviewDao().countByToken(interactionToken) > 0) {
                return@withTransaction null
            }
            val prevState = db.reviewDao().getState(cardId, learningMode.name)
            val result = Sm2Scheduler.computeNext(
                current = prevState,
                cardId = cardId,
                learningMode = learningMode.name,
                cardType = cardType.name,
                rating = rating,
                nowMillis = now,
                interactionToken = interactionToken,
            )
            db.reviewDao().upsertState(result.nextState)
            db.reviewDao().insertHistory(
                ReviewHistoryEntity(
                    cardId = cardId,
                    learningMode = learningMode.name,
                    rating = rating.name,
                    reviewedAt = now,
                    responseDurationMs = responseDurationMs,
                    previousIntervalDays = result.previousIntervalDays,
                    newIntervalDays = result.newIntervalDays,
                    source = source,
                    interactionToken = interactionToken,
                )
            )
            val existingDaily = db.progressDao().getDaily(today) ?: DailyProgressEntity(today)
            db.progressDao().upsertDaily(
                existingDaily.copy(
                    newCardsStudied = existingDaily.newCardsStudied + if (result.isNewCard) 1 else 0,
                    reviewsCompleted = existingDaily.reviewsCompleted + 1,
                    correctAnswers = existingDaily.correctAnswers + if (result.isCorrect) 1 else 0,
                    incorrectAnswers = existingDaily.incorrectAnswers + if (!result.isCorrect) 1 else 0,
                    studyDurationMs = existingDaily.studyDurationMs + responseDurationMs.coerceIn(0L, 600_000L),
                )
            )
            result to UndoSnapshot(
                previousState = prevState,
                cardId = cardId,
                learningMode = learningMode.name,
                wasCorrect = result.isCorrect,
                wasNew = result.isNewCard,
                localDate = today,
            )
        }
    }

    suspend fun undoLastReview(snapshot: UndoSnapshot) {
        db.withTransaction {
            val prev = snapshot.previousState
            if (prev != null) {
                db.reviewDao().upsertState(prev)
            } else {
                db.reviewDao().upsertState(
                    ReviewStateEntity(
                        cardId = snapshot.cardId,
                        learningMode = snapshot.learningMode,
                        cardType = CardType.KANJI.name,
                        masteryStatus = MasteryStatus.NEW.name,
                    )
                )
            }
            val daily = db.progressDao().getDaily(snapshot.localDate)
            if (daily != null) {
                db.progressDao().upsertDaily(
                    daily.copy(
                        newCardsStudied = (daily.newCardsStudied - if (snapshot.wasNew) 1 else 0).coerceAtLeast(0),
                        reviewsCompleted = (daily.reviewsCompleted - 1).coerceAtLeast(0),
                        correctAnswers = (daily.correctAnswers - if (snapshot.wasCorrect) 1 else 0).coerceAtLeast(0),
                        incorrectAnswers = (daily.incorrectAnswers - if (!snapshot.wasCorrect) 1 else 0).coerceAtLeast(0),
                    )
                )
            }
        }
    }

    suspend fun recordWritingCompletion(charId: String, strokesEvaluated: Int, strokesAccepted: Int) {
        val now = timeProvider.nowMillis()
        val today = timeProvider.todayKey()
        val accuracy = if (strokesEvaluated > 0) strokesAccepted.toFloat() / strokesEvaluated else 0f
        db.withTransaction {
            val prev = db.progressDao().getWriting(charId) ?: WritingProgressEntity(charId)
            db.progressDao().upsertWriting(
                prev.copy(
                    attempts = prev.attempts + 1,
                    completions = prev.completions + 1,
                    totalStrokesEvaluated = prev.totalStrokesEvaluated + strokesEvaluated,
                    totalStrokesAccepted = prev.totalStrokesAccepted + strokesAccepted,
                    bestAccuracy = maxOf(prev.bestAccuracy, accuracy),
                    lastPracticedAt = now,
                )
            )
            val daily = db.progressDao().getDaily(today) ?: DailyProgressEntity(today)
            db.progressDao().upsertDaily(
                daily.copy(writingExercisesCompleted = daily.writingExercisesCompleted + 1)
            )
        }
    }

    // --- Custom decks & CSV ---
    suspend fun createCustomDeck(name: String, description: String, jlpt: String = "N5"): DeckEntity {
        val deck = DeckEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            description = description.trim(),
            jlpt = jlpt,
            deckType = "CUSTOM",
            displayOrder = 100,
            createdAt = timeProvider.nowMillis(),
            isBuiltIn = false,
        )
        db.deckDao().upsertDeck(deck)
        return deck
    }

    suspend fun renameCustomDeck(deckId: String, name: String, description: String) {
        val existing = db.deckDao().getDeck(deckId) ?: return
        if (existing.isBuiltIn) return
        db.deckDao().upsertDeck(existing.copy(name = name.trim(), description = description.trim()))
    }

    suspend fun deleteCustomDeck(deckId: String) = db.deckDao().deleteCustomDeck(deckId)

    suspend fun addCardToDeck(
        deckId: String,
        cardId: String,
        cardType: CardType,
        customFront: String = "",
        customBack: String = "",
        tags: String = "",
    ) {
        db.deckDao().upsertDeckCard(
            DeckCardEntity(deckId, cardId, cardType.name, customFront, customBack, tags)
        )
    }

    suspend fun removeCardFromDeck(deckId: String, cardId: String) {
        db.deckDao().removeDeckCard(deckId, cardId)
    }

    suspend fun importCsvIntoDeck(deckId: String, csvText: String): CsvParseResult {
        val parsed = CsvCodec.parse(csvText)
        val entities = parsed.rows.mapIndexed { idx, row ->
            val id = "csv_${deckId.takeLast(6)}_${row.front.hashCode()}_$idx"
            DeckCardEntity(deckId, id, CardType.CUSTOM.name, row.front, row.back, row.tags)
        }
        if (entities.isNotEmpty()) db.deckDao().upsertDeckCards(entities)
        return parsed
    }

    suspend fun exportDeckCsv(deckId: String): String {
        val cards = db.deckDao().getDeckCards(deckId)
        val rows = cards.mapNotNull { dc ->
            when {
                dc.customFront.isNotBlank() -> CsvRow(dc.customFront, dc.customBack, dc.tags)
                dc.cardType == CardType.KANJI.name -> db.kanjiDao().getById(dc.cardId)?.let {
                    CsvRow(it.character, "${it.primaryMeaning} (${it.primaryReading})", it.jlpt)
                }
                dc.cardType == CardType.VOCAB.name -> db.vocabularyDao().getById(dc.cardId)?.let {
                    CsvRow(it.word, "${it.reading} — ${it.primaryMeaning}", it.jlpt)
                }
                else -> null
            }
        }
        return CsvCodec.export(rows)
    }

    // --- Widget configuration & rotation ---
    fun observeWidgetConfigs(): Flow<List<WidgetConfigurationEntity>> = db.widgetConfigDao().observeAll()
    suspend fun getAllWidgetConfigs(): List<WidgetConfigurationEntity> = db.widgetConfigDao().getAll()
    suspend fun getWidgetConfig(widgetId: Int): WidgetConfigurationEntity? = db.widgetConfigDao().getById(widgetId)
    suspend fun saveWidgetConfig(config: WidgetConfigurationEntity) = db.widgetConfigDao().upsert(config)
    suspend fun deleteWidgetConfig(widgetId: Int) = db.widgetConfigDao().delete(widgetId)

    suspend fun pinKanjiToAllKanjiWidgets(kanjiId: String) {
        val now = timeProvider.nowMillis()
        val configs = db.widgetConfigDao().getAll()
        configs.filter {
            it.widgetType == WidgetType.KANJI_MOMENT.name ||
                it.widgetType == WidgetType.WRITING_SHORTCUT.name ||
                it.widgetType == WidgetType.INTERACTIVE_FLASHCARD.name
        }.forEach { cfg ->
            db.widgetConfigDao().upsert(WidgetRotationEngine.applyRotation(cfg, kanjiId, now))
        }
    }

    suspend fun rotateWidgetIfDue(
        widgetId: Int,
        defaultType: WidgetType,
        forceManual: Boolean = false,
    ): WidgetConfigurationEntity {
        val now = timeProvider.nowMillis()
        val existing = db.widgetConfigDao().getById(widgetId) ?: WidgetConfigurationEntity(
            widgetId = widgetId,
            widgetType = defaultType.name,
            jlptLevelsCsv = "N5",
            rotationIntervalMinutes = 120L,
        )
        if (!WidgetRotationEngine.isRotationDue(existing, now, forceManual)) {
            return existing
        }
        val levels = existing.jlptLevelsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("N5") }
        val isVocab = existing.widgetType == WidgetType.VOCAB_MOMENT.name
        val pool: List<String> = if (isVocab) {
            db.vocabularyDao().getByLevels(levels).map { it.id }
        } else {
            db.kanjiDao().getByLevels(levels).map { it.id }
        }
        val states = db.reviewDao().getAllStates()
        val dueIds = states.filter { it.nextDueAt <= now && it.masteryStatus != MasteryStatus.NEW.name && it.cardId in pool }.map { it.cardId }
        val forgottenIds = states.filter { it.lapseCount > 0 && it.cardId in pool }.map { it.cardId }
        val favIds = db.favoriteDao().getAll().map { it.cardId }.filter { it in pool }
        val reviewedSet = states.filter { it.masteryStatus != MasteryStatus.NEW.name }.map { it.cardId }.toSet()
        val newIds = pool.filter { it !in reviewedSet }
        val customIds = if (existing.deckId.isNotBlank()) {
            db.deckDao().getDeckCards(existing.deckId).map { it.cardId }
        } else emptyList()

        val nextId = WidgetRotationEngine.selectNextCardId(
            strategy = WidgetRotationStrategy.fromString(existing.rotationStrategy),
            eligiblePool = pool,
            dueIds = dueIds,
            forgottenIds = forgottenIds,
            favoriteIds = favIds,
            newIds = newIds,
            customDeckIds = customIds,
            currentCardId = existing.currentCardId,
            recentHistory = existing.recentCardIdsCsv.split(',').filter { it.isNotBlank() },
        ) ?: return existing

        val rotated = WidgetRotationEngine.applyRotation(existing, nextId, now)
        db.widgetConfigDao().upsert(rotated)
        return rotated
    }

    // --- Backup & Reset ---
    suspend fun exportBackupJson(): String {
        val favs = db.favoriteDao().getAll().map { it.cardId to it.cardType }
        val statesArr = JSONArray()
        db.reviewDao().getAllStates().forEach { s ->
            statesArr.put(JSONObject().apply {
                put("cardId", s.cardId); put("learningMode", s.learningMode); put("cardType", s.cardType)
                put("repetitions", s.repetitions); put("easeFactor", s.easeFactor.toDouble())
                put("intervalDays", s.intervalDays); put("nextDueAt", s.nextDueAt)
                put("lastReviewedAt", s.lastReviewedAt); put("lapseCount", s.lapseCount)
                put("masteryStatus", s.masteryStatus)
            })
        }
        val dailyArr = JSONArray()
        db.progressDao().getAllDaily().forEach { d ->
            dailyArr.put(JSONObject().apply {
                put("localDate", d.localDate); put("newCardsStudied", d.newCardsStudied)
                put("reviewsCompleted", d.reviewsCompleted); put("correctAnswers", d.correctAnswers)
                put("incorrectAnswers", d.incorrectAnswers); put("writingExercisesCompleted", d.writingExercisesCompleted)
                put("studyDurationMs", d.studyDurationMs)
            })
        }
        val decksArr = JSONArray()
        val customDecks = db.deckDao().getCustomDecks()
        customDecks.forEach { dk ->
            decksArr.put(JSONObject().apply {
                put("id", dk.id); put("name", dk.name); put("description", dk.description)
                put("jlpt", dk.jlpt); put("createdAt", dk.createdAt)
            })
        }
        val customDeckIds = customDecks.map { it.id }.toSet()
        val cardsArr = JSONArray()
        db.deckDao().getAllDeckCards().filter { it.deckId in customDeckIds }.forEach { dc ->
            cardsArr.put(JSONObject().apply {
                put("deckId", dc.deckId); put("cardId", dc.cardId); put("cardType", dc.cardType)
                put("customFront", dc.customFront); put("customBack", dc.customBack); put("tags", dc.tags)
            })
        }
        return BackupCodec.serialize(
            BackupPayload(BackupCodec.CURRENT_SCHEMA, timeProvider.nowMillis(), favs, statesArr, dailyArr, decksArr, cardsArr)
        )
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Int> = runCatching {
        val payload = BackupCodec.deserialize(jsonText).getOrThrow()
        var restoredCount = 0
        db.withTransaction {
            val favs = payload.favorites.map { (id, type) -> FavoriteEntity(id, type, timeProvider.nowMillis()) }
            if (favs.isNotEmpty()) { db.favoriteDao().insertAll(favs); restoredCount += favs.size }
            val states = (0 until payload.reviewStatesJson.length()).map { i ->
                val o = payload.reviewStatesJson.getJSONObject(i)
                ReviewStateEntity(
                    cardId = o.getString("cardId"),
                    learningMode = o.getString("learningMode"),
                    cardType = o.optString("cardType", "KANJI"),
                    repetitions = o.optInt("repetitions", 0),
                    easeFactor = o.optDouble("easeFactor", 2.5).toFloat(),
                    intervalDays = o.optInt("intervalDays", 0),
                    nextDueAt = o.optLong("nextDueAt", 0L),
                    lastReviewedAt = o.optLong("lastReviewedAt", 0L),
                    lapseCount = o.optInt("lapseCount", 0),
                    masteryStatus = o.optString("masteryStatus", "NEW"),
                )
            }
            if (states.isNotEmpty()) { db.reviewDao().upsertStates(states); restoredCount += states.size }
            val daily = (0 until payload.dailyProgressJson.length()).map { i ->
                val o = payload.dailyProgressJson.getJSONObject(i)
                DailyProgressEntity(
                    localDate = o.getString("localDate"),
                    newCardsStudied = o.optInt("newCardsStudied", 0),
                    reviewsCompleted = o.optInt("reviewsCompleted", 0),
                    correctAnswers = o.optInt("correctAnswers", 0),
                    incorrectAnswers = o.optInt("incorrectAnswers", 0),
                    writingExercisesCompleted = o.optInt("writingExercisesCompleted", 0),
                    studyDurationMs = o.optLong("studyDurationMs", 0L),
                )
            }
            if (daily.isNotEmpty()) { db.progressDao().upsertAllDaily(daily); restoredCount += daily.size }
            for (i in 0 until payload.customDecksJson.length()) {
                val o = payload.customDecksJson.getJSONObject(i)
                db.deckDao().upsertDeck(
                    DeckEntity(
                        id = o.getString("id"), name = o.getString("name"),
                        description = o.optString("description", ""), jlpt = o.optString("jlpt", "N5"),
                        deckType = "CUSTOM", displayOrder = 100, createdAt = o.optLong("createdAt", timeProvider.nowMillis()),
                        isBuiltIn = false,
                    )
                )
            }
            val cards = (0 until payload.customCardsJson.length()).map { i ->
                val o = payload.customCardsJson.getJSONObject(i)
                DeckCardEntity(
                    deckId = o.getString("deckId"), cardId = o.getString("cardId"),
                    cardType = o.optString("cardType", "CUSTOM"), customFront = o.optString("customFront", ""),
                    customBack = o.optString("customBack", ""), tags = o.optString("tags", ""),
                )
            }
            if (cards.isNotEmpty()) db.deckDao().upsertDeckCards(cards)
        }
        restoredCount
    }

    /**
     * Resets only personal learning progress while preserving all educational content and custom decks.
     */
    suspend fun resetUserProgress() {
        db.withTransaction {
            db.reviewDao().clearAllStates()
            db.reviewDao().clearAllHistory()
            db.progressDao().clearDaily()
            db.progressDao().clearWriting()
            db.favoriteDao().clearAll()
        }
    }

    suspend fun getLevelCounts(): Map<String, Pair<Int, Int>> = listOf("N5", "N4", "N3").associateWith { lvl ->
        db.kanjiDao().countByLevel(lvl) to db.vocabularyDao().countByLevel(lvl)
    }
}
