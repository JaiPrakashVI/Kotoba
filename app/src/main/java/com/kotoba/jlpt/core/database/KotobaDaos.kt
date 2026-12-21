package com.kotoba.jlpt.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KanjiDao {
    @Query("SELECT COUNT(*) FROM kanji")
    suspend fun count(): Int

    @Query("SELECT * FROM kanji ORDER BY CASE jlpt WHEN 'N5' THEN 0 WHEN 'N4' THEN 1 WHEN 'N3' THEN 2 WHEN 'N2' THEN 3 ELSE 4 END, COALESCE(freqRank, 99999), strokes")
    fun observeAll(): Flow<List<KanjiEntity>>

    @Query("SELECT * FROM kanji WHERE jlpt = :jlpt ORDER BY COALESCE(freqRank, 99999), strokes")
    fun observeByLevel(jlpt: String): Flow<List<KanjiEntity>>

    @Query("SELECT * FROM kanji WHERE jlpt IN (:levels) ORDER BY COALESCE(freqRank, 99999), strokes")
    suspend fun getByLevels(levels: List<String>): List<KanjiEntity>

    @Query("SELECT * FROM kanji WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): KanjiEntity?

    @Query("SELECT * FROM kanji WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<KanjiEntity?>

    @Query("SELECT * FROM kanji WHERE character = :ch LIMIT 1")
    suspend fun getByCharacter(ch: String): KanjiEntity?

    @Query("SELECT * FROM kanji WHERE searchText LIKE '%' || :query || '%' OR character LIKE '%' || :query || '%' ORDER BY CASE jlpt WHEN 'N5' THEN 0 WHEN 'N4' THEN 1 ELSE 2 END, COALESCE(freqRank, 99999) LIMIT 200")
    fun search(query: String): Flow<List<KanjiEntity>>

    @Query("SELECT COUNT(*) FROM kanji WHERE jlpt = :jlpt")
    suspend fun countByLevel(jlpt: String): Int

    @Query("SELECT DISTINCT radical FROM kanji WHERE radical != '' ORDER BY radical")
    fun observeRadicals(): Flow<List<String>>

    @Query("SELECT * FROM kanji ORDER BY COALESCE(freqRank, 99999) LIMIT :limit")
    suspend fun getTop(limit: Int): List<KanjiEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<KanjiEntity>)
}

@Dao
interface VocabularyDao {
    @Query("SELECT COUNT(*) FROM vocabulary")
    suspend fun count(): Int

    @Query("SELECT * FROM vocabulary WHERE jlpt = :jlpt ORDER BY id")
    fun observeByLevel(jlpt: String): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE jlpt IN (:levels) ORDER BY id")
    suspend fun getByLevels(levels: List<String>): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VocabularyEntity?

    @Query("SELECT * FROM vocabulary WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<VocabularyEntity?>

    @Query("SELECT * FROM vocabulary WHERE relatedKanjiPipe LIKE '%' || :kanjiChar || '%' ORDER BY CASE jlpt WHEN 'N5' THEN 0 WHEN 'N4' THEN 1 ELSE 2 END LIMIT 25")
    fun observeByKanji(kanjiChar: String): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE relatedKanjiPipe LIKE '%' || :kanjiChar || '%' ORDER BY CASE jlpt WHEN 'N5' THEN 0 WHEN 'N4' THEN 1 ELSE 2 END LIMIT 12")
    suspend fun getByKanji(kanjiChar: String): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE searchText LIKE '%' || :query || '%' OR word LIKE '%' || :query || '%' OR reading LIKE '%' || :query || '%' ORDER BY CASE jlpt WHEN 'N5' THEN 0 WHEN 'N4' THEN 1 ELSE 2 END LIMIT 200")
    fun search(query: String): Flow<List<VocabularyEntity>>

    @Query("SELECT COUNT(*) FROM vocabulary WHERE jlpt = :jlpt")
    suspend fun countByLevel(jlpt: String): Int

    @Query("SELECT * FROM vocabulary WHERE jlpt = :jlpt ORDER BY id LIMIT :limit")
    suspend fun getSampleByLevel(jlpt: String, limit: Int): List<VocabularyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VocabularyEntity>)
}

@Dao
interface StrokeDao {
    @Query("SELECT COUNT(*) FROM strokes")
    suspend fun count(): Int

    @Query("SELECT * FROM strokes WHERE charId = :charId ORDER BY strokeIndex ASC")
    suspend fun getByCharId(charId: String): List<StrokeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StrokeEntity>)
}

@Dao
interface DeckDao {
    @Query("SELECT * FROM decks ORDER BY isBuiltIn DESC, displayOrder ASC, createdAt DESC")
    fun observeAllDecks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks WHERE isBuiltIn = 0 ORDER BY createdAt DESC")
    suspend fun getCustomDecks(): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE id = :id LIMIT 1")
    suspend fun getDeck(id: String): DeckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeck(deck: DeckEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBuiltInDecks(decks: List<DeckEntity>)

    @Query("DELETE FROM decks WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomDeck(id: String)

    @Query("SELECT * FROM deck_cards WHERE deckId = :deckId ORDER BY cardId")
    fun observeDeckCards(deckId: String): Flow<List<DeckCardEntity>>

    @Query("SELECT * FROM deck_cards WHERE deckId = :deckId")
    suspend fun getDeckCards(deckId: String): List<DeckCardEntity>

    @Query("SELECT * FROM deck_cards")
    suspend fun getAllDeckCards(): List<DeckCardEntity>

    @Query("SELECT COUNT(*) FROM deck_cards WHERE deckId = :deckId")
    fun observeCardCount(deckId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeckCard(card: DeckCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeckCards(cards: List<DeckCardEntity>)

    @Query("DELETE FROM deck_cards WHERE deckId = :deckId AND cardId = :cardId")
    suspend fun removeDeckCard(deckId: String, cardId: String)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM review_states")
    fun observeAllStates(): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states")
    suspend fun getAllStates(): List<ReviewStateEntity>

    @Query("SELECT * FROM review_states WHERE cardId = :cardId AND learningMode = :mode LIMIT 1")
    suspend fun getState(cardId: String, mode: String): ReviewStateEntity?

    @Query("SELECT * FROM review_states WHERE cardId = :cardId")
    fun observeStatesForCard(cardId: String): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states WHERE nextDueAt <= :nowMillis AND masteryStatus != 'NEW' ORDER BY nextDueAt ASC")
    suspend fun getDueStates(nowMillis: Long): List<ReviewStateEntity>

    @Query("SELECT * FROM review_states WHERE lapseCount > 0 ORDER BY lapseCount DESC, easeFactor ASC LIMIT :limit")
    fun observeWeakStates(limit: Int): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states WHERE lapseCount > 0 ORDER BY lapseCount DESC, lastReviewedAt DESC")
    suspend fun getForgottenStates(): List<ReviewStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: ReviewStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStates(states: List<ReviewStateEntity>)

    @Query("SELECT * FROM review_history ORDER BY reviewedAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int): Flow<List<ReviewHistoryEntity>>

    @Query("SELECT * FROM review_history WHERE cardId = :cardId ORDER BY reviewedAt DESC LIMIT 20")
    fun observeHistoryForCard(cardId: String): Flow<List<ReviewHistoryEntity>>

    @Query("SELECT COUNT(*) FROM review_history WHERE interactionToken = :token AND interactionToken != ''")
    suspend fun countByToken(token: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHistory(entry: ReviewHistoryEntity)

    @Query("DELETE FROM review_states")
    suspend fun clearAllStates()

    @Query("DELETE FROM review_history")
    suspend fun clearAllHistory()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM daily_progress ORDER BY localDate DESC")
    fun observeAllDaily(): Flow<List<DailyProgressEntity>>

    @Query("SELECT * FROM daily_progress ORDER BY localDate DESC")
    suspend fun getAllDaily(): List<DailyProgressEntity>

    @Query("SELECT * FROM daily_progress WHERE localDate = :date LIMIT 1")
    suspend fun getDaily(date: String): DailyProgressEntity?

    @Query("SELECT * FROM daily_progress WHERE localDate = :date LIMIT 1")
    fun observeDaily(date: String): Flow<DailyProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaily(entity: DailyProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDaily(items: List<DailyProgressEntity>)

    @Query("DELETE FROM daily_progress")
    suspend fun clearDaily()

    @Query("SELECT * FROM writing_progress")
    fun observeAllWriting(): Flow<List<WritingProgressEntity>>

    @Query("SELECT * FROM writing_progress WHERE charId = :charId LIMIT 1")
    suspend fun getWriting(charId: String): WritingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWriting(entity: WritingProgressEntity)

    @Query("DELETE FROM writing_progress")
    suspend fun clearWriting()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getAll(): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE cardId = :cardId)")
    fun observeIsFavorite(cardId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE cardId = :cardId")
    suspend fun delete(cardId: String)

    @Query("DELETE FROM favorites")
    suspend fun clearAll()
}

@Dao
interface WidgetConfigDao {
    @Query("SELECT * FROM widget_configurations ORDER BY widgetId ASC")
    fun observeAll(): Flow<List<WidgetConfigurationEntity>>

    @Query("SELECT * FROM widget_configurations")
    suspend fun getAll(): List<WidgetConfigurationEntity>

    @Query("SELECT * FROM widget_configurations WHERE widgetId = :widgetId LIMIT 1")
    suspend fun getById(widgetId: Int): WidgetConfigurationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: WidgetConfigurationEntity)

    @Update
    suspend fun update(config: WidgetConfigurationEntity)

    @Query("DELETE FROM widget_configurations WHERE widgetId = :widgetId")
    suspend fun delete(widgetId: Int)
}

@Dao
interface StudyGoalDao {
    @Query("SELECT * FROM study_goals WHERE id = 1 LIMIT 1")
    fun observeGoal(): Flow<StudyGoalEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: StudyGoalEntity)
}
