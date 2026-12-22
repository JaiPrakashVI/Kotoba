package com.kotoba.jlpt.domain.review

import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.ReviewRating
import kotlin.math.max
import kotlin.math.roundToInt

data class Sm2ScheduleResult(
    val nextState: ReviewStateEntity,
    val previousIntervalDays: Int,
    val newIntervalDays: Int,
    val isCorrect: Boolean,
    val isNewCard: Boolean,
    val nextDueLabel: String,
)

object Sm2Scheduler {
    const val MIN_EASE_FACTOR = 1.3f
    const val DEFAULT_EASE_FACTOR = 2.5f
    const val RELEARN_STEP_MINUTES = 10L
    const val MASTERED_INTERVAL_DAYS = 21
    const val MASTERED_MIN_REPS = 3

    fun computeNext(
        current: ReviewStateEntity?,
        cardId: String,
        learningMode: String,
        cardType: String,
        rating: ReviewRating,
        nowMillis: Long,
        interactionToken: String = "",
    ): Sm2ScheduleResult {
        val base = current ?: ReviewStateEntity(
            cardId = cardId,
            learningMode = learningMode,
            cardType = cardType,
            repetitions = 0,
            easeFactor = DEFAULT_EASE_FACTOR,
            intervalDays = 0,
            nextDueAt = 0L,
            lastReviewedAt = 0L,
            lapseCount = 0,
            masteryStatus = MasteryStatus.NEW.name,
        )
        val isNew = base.masteryStatus == MasteryStatus.NEW.name && base.lastReviewedAt == 0L
        val q = rating.sm2Quality
        val previousInterval = base.intervalDays

        var ease = base.easeFactor
        var reps = base.repetitions
        var lapses = base.lapseCount
        val newIntervalDays: Int
        val nextDueAt: Long
        val status: MasteryStatus
        val isCorrect = rating != ReviewRating.AGAIN

        if (rating == ReviewRating.AGAIN) {
            reps = 0
            lapses += 1
            ease = max(MIN_EASE_FACTOR, ease - 0.20f)
            newIntervalDays = 0
            nextDueAt = nowMillis + RELEARN_STEP_MINUTES * DateUtils.MINUTE_MILLIS
            status = if (isNew) MasteryStatus.LEARNING else MasteryStatus.RELEARNING
        } else {
            // Standard SM-2 ease adjustment formula
            val delta = 0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)
            ease = max(MIN_EASE_FACTOR, ease + delta)

            newIntervalDays = when {
                reps == 0 -> when (rating) {
                    ReviewRating.HARD -> 1
                    ReviewRating.GOOD -> 1
                    ReviewRating.EASY -> 4
                    ReviewRating.AGAIN -> 0
                }
                reps == 1 -> when (rating) {
                    ReviewRating.HARD -> 3
                    ReviewRating.GOOD -> 6
                    ReviewRating.EASY -> 10
                    ReviewRating.AGAIN -> 1
                }
                else -> {
                    val multiplier = when (rating) {
                        ReviewRating.HARD -> max(1.1f, ease * 0.8f)
                        ReviewRating.GOOD -> ease
                        ReviewRating.EASY -> ease * 1.3f
                        ReviewRating.AGAIN -> ease
                    }
                    max(previousInterval + 1, (previousInterval * multiplier).roundToInt())
                }
            }
            reps += 1
            nextDueAt = nowMillis + newIntervalDays * DateUtils.DAY_MILLIS
            status = when {
                newIntervalDays >= MASTERED_INTERVAL_DAYS && reps >= MASTERED_MIN_REPS -> MasteryStatus.MASTERED
                reps >= 2 -> MasteryStatus.REVIEWING
                else -> MasteryStatus.LEARNING
            }
        }

        val updated = base.copy(
            repetitions = reps,
            easeFactor = ease,
            intervalDays = newIntervalDays,
            nextDueAt = nextDueAt,
            lastReviewedAt = nowMillis,
            lapseCount = lapses,
            masteryStatus = status.name,
            lastInteractionToken = interactionToken,
        )
        return Sm2ScheduleResult(
            nextState = updated,
            previousIntervalDays = previousInterval,
            newIntervalDays = newIntervalDays,
            isCorrect = isCorrect,
            isNewCard = isNew,
            nextDueLabel = if (rating == ReviewRating.AGAIN) "${RELEARN_STEP_MINUTES}m" else DateUtils.formatInterval(newIntervalDays),
        )
    }

    fun previewLabels(
        current: ReviewStateEntity?,
        cardId: String,
        learningMode: String,
        cardType: String,
        nowMillis: Long,
    ): Map<ReviewRating, String> = ReviewRating.entries.associateWith { rating ->
        computeNext(current, cardId, learningMode, cardType, rating, nowMillis).nextDueLabel
    }

    /**
     * Queue priority:
     * 1. Overdue reviews
     * 2. Reviews due today
     * 3. Difficult or recently forgotten cards
     * 4. New cards within the daily learning limit
     */
    fun prioritizeQueue(
        candidateIds: List<String>,
        stateByCardId: Map<String, ReviewStateEntity>,
        nowMillis: Long,
        dailyNewRemaining: Int,
    ): List<String> {
        val endOfToday = DateUtils.startOfDayMillis(nowMillis) + DateUtils.DAY_MILLIS
        val unique = candidateIds.distinct()
        val overdue = mutableListOf<Pair<String, Long>>()
        val dueToday = mutableListOf<Pair<String, Long>>()
        val weak = mutableListOf<Pair<String, Int>>()
        val fresh = mutableListOf<String>()

        for (id in unique) {
            val st = stateByCardId[id]
            when {
                st == null || st.masteryStatus == MasteryStatus.NEW.name -> fresh.add(id)
                st.nextDueAt <= nowMillis -> overdue.add(id to st.nextDueAt)
                st.nextDueAt <= endOfToday -> dueToday.add(id to st.nextDueAt)
                st.lapseCount > 0 -> weak.add(id to st.lapseCount)
            }
        }
        val result = mutableListOf<String>()
        result += overdue.sortedBy { it.second }.map { it.first }
        result += dueToday.sortedBy { it.second }.map { it.first }
        result += weak.sortedByDescending { it.second }.map { it.first }
        if (dailyNewRemaining > 0) {
            result += fresh.take(dailyNewRemaining)
        }
        return result
    }

    fun calculateStreaks(dailyRows: List<DailyProgressEntity>, nowMillis: Long): Pair<Int, Int> {
        val activeDays = dailyRows
            .filter { (it.reviewsCompleted + it.newCardsStudied + it.writingExercisesCompleted) > 0 }
            .map { it.localDate }
            .toSet()
        if (activeDays.isEmpty()) return 0 to 0

        val today = DateUtils.formatLocalDay(nowMillis)
        val yesterday = DateUtils.dayKeyOffset(nowMillis, -1)
        var current = 0
        if (today in activeDays || yesterday in activeDays) {
            var offset = if (today in activeDays) 0 else -1
            while (DateUtils.dayKeyOffset(nowMillis, offset) in activeDays) {
                current++
                offset--
            }
        }

        val sorted = activeDays.sorted()
        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val prevMillis = parseDayStart(sorted[i - 1])
            val currMillis = parseDayStart(sorted[i])
            val diffDays = ((currMillis - prevMillis + DateUtils.DAY_MILLIS / 2) / DateUtils.DAY_MILLIS).toInt()
            if (diffDays == 1) {
                run++
                if (run > longest) longest = run
            } else if (diffDays > 1) {
                run = 1
            }
        }
        return current to longest
    }

    private fun parseDayStart(dayKey: String): Long {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return sdf.parse(dayKey)?.time ?: 0L
    }

    fun estimateDailyNeeded(remainingCards: Int, daysLeft: Int): Int {
        if (remainingCards <= 0) return 0
        if (daysLeft <= 0) return remainingCards
        return (remainingCards + daysLeft - 1) / daysLeft
    }
}
