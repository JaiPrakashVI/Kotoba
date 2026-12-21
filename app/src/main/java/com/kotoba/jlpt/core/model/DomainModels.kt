package com.kotoba.jlpt.core.model

enum class JlptLevel(val label: String, val order: Int) {
    N5("N5", 5),
    N4("N4", 4),
    N3("N3", 3),
    N2("N2", 2),
    N1("N1", 1);

    companion object {
        fun fromString(raw: String): JlptLevel =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: N5

        val coreLevels = listOf(N5, N4, N3)
    }
}

enum class CardType { KANJI, VOCAB, KANA, CUSTOM }

enum class LearningMode(val title: String, val cardType: CardType) {
    KANJI_TO_MEANING("Kanji → Meaning", CardType.KANJI),
    MEANING_TO_KANJI("Meaning → Kanji", CardType.KANJI),
    KANJI_TO_READING("Kanji → Reading", CardType.KANJI),
    READING_TO_KANJI("Reading → Kanji", CardType.KANJI),
    VOCAB_TO_MEANING("Vocab → Meaning", CardType.VOCAB),
    MEANING_TO_VOCAB("Meaning → Vocab", CardType.VOCAB),
    KANA_RECOGNITION("Kana Recognition", CardType.KANA),
    MIXED("Mixed Review", CardType.KANJI);
}

enum class MasteryStatus(val label: String) {
    NEW("New"),
    LEARNING("Learning"),
    REVIEWING("Reviewing"),
    RELEARNING("Relearning"),
    MASTERED("Mastered");

    companion object {
        fun fromString(raw: String): MasteryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

/**
 * Maps directly to SM-2 quality values:
 * AGAIN -> 1 (lapse, reset repetitions, short relearning step)
 * HARD  -> 3 (pass with difficulty, modest interval growth)
 * GOOD  -> 4 (standard successful recall)
 * EASY  -> 5 (instant recall, accelerated interval growth)
 */
enum class ReviewRating(val label: String, val sm2Quality: Int) {
    AGAIN("Again", 1),
    HARD("Hard", 3),
    GOOD("Good", 4),
    EASY("Easy", 5),
}

enum class SessionOrder(val label: String) {
    DUE_FIRST("Due first"),
    DIFFICULTY("Hardest first"),
    SHUFFLED("Shuffled"),
    ORDERED("Sequential"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class LearningGoalFocus(val label: String) {
    KANJI("Kanji"),
    VOCAB("Vocabulary"),
    BOTH("Kanji & Vocab"),
    KANA("Kana Foundations"),
}

enum class ValidationStrictness(val label: String, val distanceTolerance: Float, val directionMinCos: Float) {
    RELAXED("Relaxed", 26f, 0.20f),
    BALANCED("Balanced", 19f, 0.42f),
    STRICT("Strict", 13f, 0.62f),
}

enum class WidgetType(val label: String, val shortLabel: String) {
    KANJI_MOMENT("Kanji of the Moment", "Kanji"),
    VOCAB_MOMENT("Vocabulary of the Moment", "Vocab"),
    INTERACTIVE_FLASHCARD("Interactive Flashcard", "Flashcard"),
    DAILY_PROGRESS("Daily Progress", "Progress"),
    DAILY_QUOTE("Daily Japanese Quote", "Quote"),
    WRITING_SHORTCUT("Writing Shortcut", "Write"),
}

enum class WidgetTheme(
    val label: String,
    val bgColor: Long,
    val surfaceColor: Long,
    val textPrimary: Long,
    val textSecondary: Long,
    val accent: Long,
    val borderColor: Long,
) {
    RICE_PAPER("Rice Paper", 0xFFF8F5EFL, 0xFFFFFFFFL, 0xFF292923L, 0xFF77766DL, 0xFFB84436L, 0xFFE5DFD3L),
    SUMI_INK("Sumi Ink", 0xFF141513L, 0xFF20221FL, 0xFFF3F0E8L, 0xFFAFAEA2L, 0xFFE18373L, 0xFF343731L),
    MATCHA("Matcha", 0xFFEBF2ECL, 0xFFF5F9F5L, 0xFF1E2B20L, 0xFF566B59L, 0xFF4B6B51L, 0xFFC9DACBL),
    SAKURA("Sakura", 0xFFFDF0F1L, 0xFFFFF8F8L, 0xFF3B2225L, 0xFF836166L, 0xFFB84457L, 0xFFF0D5D8L),
    MIDNIGHT("Midnight", 0xFF131B2BL, 0xFF1E2940L, 0xFFEEF2F8L, 0xFFA0AEC6L, 0xFFE18373L, 0xFF2F3E5CL),
    MINIMAL_TRANSPARENT("Minimal Transparent", 0x80181A17L, 0x40FFFFFFL, 0xFFFFFFFFL, 0xFFE0DDD6L, 0xFFF2A496L, 0x33FFFFFFL),
    SYSTEM_DYNAMIC("System Dynamic", 0xFFF4F1EAL, 0xFFFFFFFFL, 0xFF22221EL, 0xFF6B6A62L, 0xFFB84436L, 0xFFDAD5CBL);

    companion object {
        fun fromString(raw: String): WidgetTheme =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RICE_PAPER
    }
}

enum class WidgetInterval(val label: String, val minutes: Long) {
    MIN_15("Every 15 min", 15L),
    MIN_30("Every 30 min", 30L),
    HOUR_1("Every hour", 60L),
    HOUR_2("Every 2 hours", 120L),
    HOUR_4("Every 4 hours", 240L),
    HOUR_6("Every 6 hours", 360L),
    HOUR_12("Every 12 hours", 720L),
    DAILY("Daily", 1440L),
    MANUAL("Manual only", 0L);

    companion object {
        fun fromMinutes(minutes: Long): WidgetInterval =
            entries.firstOrNull { it.minutes == minutes } ?: HOUR_2
    }
}

enum class WidgetRotationStrategy(val label: String) {
    RANDOM("Random within levels"),
    SEQUENTIAL("Sequential"),
    DUE_FIRST("Due reviews first"),
    FORGOTTEN("Recently forgotten"),
    FAVORITES("Favorites only"),
    CUSTOM_DECK("Selected deck"),
    NEW_CARDS("Newly introduced");

    companion object {
        fun fromString(raw: String): WidgetRotationStrategy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RANDOM
    }
}

data class QuoteItem(
    val id: String,
    val japanese: String,
    val reading: String,
    val english: String,
    val note: String,
)

data class SimilarKanjiPair(
    val id: String,
    val left: String,
    val right: String,
    val level: String,
    val tip: String,
)

data class ContextSentence(
    val id: String,
    val sentence: String,
    val reading: String,
    val english: String,
    val targetKanji: String,
    val targetReading: String,
    val targetMeaning: String,
    val jlpt: String,
)

data class KanaItem(
    val id: String,
    val character: String,
    val romaji: String,
    val script: String, // "HIRAGANA" or "KATAKANA"
    val rowGroup: String,
    val orderIndex: Int,
)

data class UserPreferences(
    val onboardingComplete: Boolean = false,
    val targetLevel: JlptLevel = JlptLevel.N5,
    val learningGoalFocus: LearningGoalFocus = LearningGoalFocus.BOTH,
    val dailyNewGoal: Int = 5,
    val dailyReviewGoal: Int = 20,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val showRomaji: Boolean = true,
    val showPronunciationHints: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val audioSpeed: Float = 0.9f,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val lockScreenNotificationEnabled: Boolean = false,
    val examTargetDateMillis: Long = 0L,
    val validationStrictness: ValidationStrictness = ValidationStrictness.BALANCED,
    val defaultWidgetTheme: WidgetTheme = WidgetTheme.RICE_PAPER,
    val defaultWidgetInterval: WidgetInterval = WidgetInterval.HOUR_2,
    val unlockRefreshBestEffort: Boolean = false,
)
