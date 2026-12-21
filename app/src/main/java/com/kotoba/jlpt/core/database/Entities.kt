package com.kotoba.jlpt.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kanji",
    indices = [
        Index("character", unique = true),
        Index("jlpt"),
        Index("strokes"),
        Index("radical"),
        Index("freqRank"),
    ],
)
data class KanjiEntity(
    @PrimaryKey val id: String,
    val character: String,
    val meaningsPipe: String,       // "sun|day|Japan"
    val onyomiPipe: String,         // "ニチ|ジツ"
    val kunyomiPipe: String,        // "ひ|-び|-か"
    val jlpt: String,               // "N5", "N4", "N3"
    val strokes: Int,
    val radical: String = "",
    val componentsPipe: String = "",
    val grade: Int? = null,
    val freqRank: Int? = null,
    val mnemonic: String = "",
    val source: String = "",
    val searchText: String = "",
) {
    val meanings: List<String> get() = meaningsPipe.split('|').filter { it.isNotBlank() }
    val onyomi: List<String> get() = onyomiPipe.split('|').filter { it.isNotBlank() }
    val kunyomi: List<String> get() = kunyomiPipe.split('|').filter { it.isNotBlank() }
    val components: List<String> get() = componentsPipe.split('|').filter { it.isNotBlank() }
    val primaryMeaning: String get() = meanings.firstOrNull().orEmpty()
    val primaryReading: String get() = kunyomi.firstOrNull() ?: onyomi.firstOrNull().orEmpty()
}

@Entity(
    tableName = "vocabulary",
    indices = [
        Index("jlpt"),
        Index("word"),
        Index("reading"),
        Index("searchText"),
    ],
)
data class VocabularyEntity(
    @PrimaryKey val id: String,
    val word: String,
    val reading: String,
    val romaji: String,
    val meaningsPipe: String,
    val partOfSpeech: String,
    val jlpt: String,
    val relatedKanjiPipe: String,
    val exampleRef: String = "",
    val source: String = "",
    val searchText: String = "",
) {
    val meanings: List<String> get() = meaningsPipe.split('|').filter { it.isNotBlank() }
    val relatedKanji: List<String> get() = relatedKanjiPipe.split('|').filter { it.isNotBlank() }
    val primaryMeaning: String get() = meanings.firstOrNull().orEmpty()
}

@Entity(
    tableName = "strokes",
    primaryKeys = ["charId", "strokeIndex"],
    indices = [Index("charId")],
)
data class StrokeEntity(
    val charId: String,
    val strokeIndex: Int,
    val pathData: String,
    val viewBoxSize: Float = 109f,
    val componentMeta: String = "",
)

// ---------- User-owned tables (preserved across curriculum updates) ----------

@Entity(tableName = "decks", indices = [Index("jlpt"), Index("isBuiltIn")])
data class DeckEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val jlpt: String,
    val deckType: String, // "KANJI", "VOCAB", "CUSTOM"
    val displayOrder: Int,
    val createdAt: Long,
    val isBuiltIn: Boolean,
)

@Entity(
    tableName = "deck_cards",
    primaryKeys = ["deckId", "cardId"],
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("deckId"), Index("cardId")],
)
data class DeckCardEntity(
    val deckId: String,
    val cardId: String,
    val cardType: String, // "KANJI", "VOCAB", "KANA", "CUSTOM"
    val customFront: String = "",
    val customBack: String = "",
    val tags: String = "",
)

@Entity(
    tableName = "review_states",
    primaryKeys = ["cardId", "learningMode"],
    indices = [
        Index("nextDueAt"),
        Index("masteryStatus"),
        Index("cardId"),
    ],
)
data class ReviewStateEntity(
    val cardId: String,
    val learningMode: String,
    val cardType: String,
    val repetitions: Int = 0,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val nextDueAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val lapseCount: Int = 0,
    val masteryStatus: String = "NEW", // NEW, LEARNING, REVIEWING, RELEARNING, MASTERED
    val lastInteractionToken: String = "",
)

@Entity(
    tableName = "review_history",
    indices = [
        Index("cardId"),
        Index("reviewedAt"),
        Index("interactionToken"),
    ],
)
data class ReviewHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: String,
    val learningMode: String,
    val rating: String, // AGAIN, HARD, GOOD, EASY
    val reviewedAt: Long,
    val responseDurationMs: Long = 0L,
    val previousIntervalDays: Int = 0,
    val newIntervalDays: Int = 0,
    val source: String = "APP", // APP or WIDGET
    val interactionToken: String = "",
)

@Entity(tableName = "daily_progress")
data class DailyProgressEntity(
    @PrimaryKey val localDate: String, // yyyy-MM-dd
    val newCardsStudied: Int = 0,
    val reviewsCompleted: Int = 0,
    val correctAnswers: Int = 0,
    val incorrectAnswers: Int = 0,
    val writingExercisesCompleted: Int = 0,
    val studyDurationMs: Long = 0L,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val cardId: String,
    val cardType: String,
    val addedAt: Long,
)

@Entity(tableName = "widget_configurations")
data class WidgetConfigurationEntity(
    @PrimaryKey val widgetId: Int,
    val widgetType: String,           // WidgetType.name
    val deckId: String = "",          // optional custom deck
    val jlptLevelsCsv: String = "N5", // e.g. "N5,N4"
    val currentCardId: String = "",
    val isAnswerRevealed: Boolean = false,
    val lastRotatedAt: Long = 0L,
    val nextEligibleRotationAt: Long = 0L,
    val rotationIntervalMinutes: Long = 120L, // default 2 hours
    val themeName: String = "RICE_PAPER",
    val rotationStrategy: String = "RANDOM",
    val showPronunciation: Boolean = true,
    val showMeaning: Boolean = true,
    val showRomaji: Boolean = true,
    val textScale: Float = 1.0f,
    val recentCardIdsCsv: String = "",
    val passiveExposures: Int = 0,
    val lastRatedToken: String = "",
)

@Entity(tableName = "writing_progress")
data class WritingProgressEntity(
    @PrimaryKey val charId: String,
    val attempts: Int = 0,
    val completions: Int = 0,
    val totalStrokesEvaluated: Int = 0,
    val totalStrokesAccepted: Int = 0,
    val bestAccuracy: Float = 0f,
    val lastPracticedAt: Long = 0L,
)

@Entity(tableName = "study_goals")
data class StudyGoalEntity(
    @PrimaryKey val id: Int = 1,
    val targetJlpt: String = "N5",
    val dailyNewCards: Int = 5,
    val dailyReviews: Int = 20,
    val examDateMillis: Long = 0L,
    val updatedAt: Long = 0L,
)
