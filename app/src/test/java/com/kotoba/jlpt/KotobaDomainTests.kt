package com.kotoba.jlpt

import com.kotoba.jlpt.core.common.BackupCodec
import com.kotoba.jlpt.core.common.BackupPayload
import com.kotoba.jlpt.core.common.CsvCodec
import com.kotoba.jlpt.core.common.CsvRow
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.DailyProgressEntity
import com.kotoba.jlpt.core.database.ReviewStateEntity
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.ValidationStrictness
import com.kotoba.jlpt.core.model.WidgetRotationStrategy
import com.kotoba.jlpt.domain.handwriting.StrokeGeometry
import com.kotoba.jlpt.domain.handwriting.StrokePoint
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.domain.widget.WidgetRotationEngine
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KotobaDomainTests {

    private val baseNow = 1_760_000_000_000L

    @Test
    fun sm2_goodEasyHardAgain_transitionsAndMinEase() {
        val r1 = Sm2Scheduler.computeNext(null, "k_1", "KANJI_TO_MEANING", "KANJI", ReviewRating.GOOD, baseNow)
        assertTrue(r1.isNewCard)
        assertTrue(r1.isCorrect)
        assertEquals(1, r1.newIntervalDays)
        assertEquals(1, r1.nextState.repetitions)

        val r2 = Sm2Scheduler.computeNext(r1.nextState, "k_1", "KANJI_TO_MEANING", "KANJI", ReviewRating.GOOD, baseNow + DateUtils.DAY_MILLIS)
        assertEquals(6, r2.newIntervalDays)
        assertEquals(2, r2.nextState.repetitions)
        assertEquals(MasteryStatus.REVIEWING.name, r2.nextState.masteryStatus)

        val r3 = Sm2Scheduler.computeNext(r2.nextState, "k_1", "KANJI_TO_MEANING", "KANJI", ReviewRating.EASY, baseNow + 7 * DateUtils.DAY_MILLIS)
        assertTrue(r3.newIntervalDays >= 18)
        assertEquals(3, r3.nextState.repetitions)

        // Repeated AGAIN must clamp ease at MIN_EASE_FACTOR (1.3f) and reset reps
        var st = r3.nextState
        repeat(12) {
            val lapse = Sm2Scheduler.computeNext(st, "k_1", "KANJI_TO_MEANING", "KANJI", ReviewRating.AGAIN, baseNow + 10 * DateUtils.DAY_MILLIS)
            assertFalse(lapse.isCorrect)
            assertEquals(0, lapse.nextState.repetitions)
            assertEquals(0, lapse.newIntervalDays)
            assertTrue(lapse.nextState.easeFactor >= Sm2Scheduler.MIN_EASE_FACTOR)
            st = lapse.nextState
        }
        assertEquals(Sm2Scheduler.MIN_EASE_FACTOR, st.easeFactor, 0.0001f)
    }

    @Test
    fun sm2_queuePriority_overdueBeforeDueBeforeNew() {
        val overdue = ReviewStateEntity("k_over", "M", "KANJI", 1, 2.5f, 1, baseNow - 5000, baseNow - 86_400_000L, 0, MasteryStatus.LEARNING.name)
        val todayDue = ReviewStateEntity("k_today", "M", "KANJI", 1, 2.5f, 1, baseNow + 1000, baseNow - 86_400_000L, 0, MasteryStatus.LEARNING.name)
        val weak = ReviewStateEntity("k_weak", "M", "KANJI", 1, 1.8f, 5, baseNow + 5 * DateUtils.DAY_MILLIS, baseNow, 3, MasteryStatus.REVIEWING.name)
        val map = listOf(overdue, todayDue, weak).associateBy { it.cardId }

        val queue = Sm2Scheduler.prioritizeQueue(
            candidateIds = listOf("k_new1", "k_new2", "k_new3", "k_weak", "k_today", "k_over"),
            stateByCardId = map,
            nowMillis = baseNow,
            dailyNewRemaining = 2,
        )
        assertEquals(listOf("k_over", "k_today", "k_weak", "k_new1", "k_new2"), queue)
    }

    @Test
    fun streakCalculation_countsConsecutiveDaysAndLongest() {
        val days = listOf(
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, 0), reviewsCompleted = 5),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -1), reviewsCompleted = 3),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -2), writingExercisesCompleted = 1),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -10), reviewsCompleted = 4),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -11), reviewsCompleted = 4),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -12), reviewsCompleted = 4),
            DailyProgressEntity(DateUtils.dayKeyOffset(baseNow, -13), reviewsCompleted = 4),
        )
        val (current, longest) = Sm2Scheduler.calculateStreaks(days, baseNow)
        assertEquals(3, current)
        assertEquals(4, longest)
    }

    @Test
    fun studyPlan_estimatesDailyNeeded() {
        assertEquals(3, Sm2Scheduler.estimateDailyNeeded(79, 30))
        assertEquals(0, Sm2Scheduler.estimateDailyNeeded(0, 30))
        assertEquals(10, Sm2Scheduler.estimateDailyNeeded(10, 0))
    }

    @Test
    fun widgetRotation_respectsDeadlineStabilityAndClockBackward() {
        val cfg = WidgetConfigurationEntity(
            widgetId = 42,
            widgetType = "KANJI_MOMENT",
            currentCardId = "k_065e5",
            lastRotatedAt = baseNow,
            nextEligibleRotationAt = baseNow + 120 * DateUtils.MINUTE_MILLIS,
            rotationIntervalMinutes = 120L,
        )
        // Before deadline: must stay stable
        assertFalse(WidgetRotationEngine.isRotationDue(cfg, baseNow + 60 * DateUtils.MINUTE_MILLIS))
        // Clock moved backwards: must stay stable
        assertFalse(WidgetRotationEngine.isRotationDue(cfg, baseNow - 10_000L))
        // At deadline: rotates
        assertTrue(WidgetRotationEngine.isRotationDue(cfg, baseNow + 120 * DateUtils.MINUTE_MILLIS))
        // Manual override rotates anytime
        assertTrue(WidgetRotationEngine.isRotationDue(cfg, baseNow + 1_000L, forceManual = true))

        // Manual-only interval never auto-rotates
        val manualCfg = cfg.copy(rotationIntervalMinutes = 0L)
        assertFalse(WidgetRotationEngine.isRotationDue(manualCfg, baseNow + 999 * DateUtils.DAY_MILLIS))
    }

    @Test
    fun widgetRotation_avoidsImmediateRepeatAndGuardsDuplicateTokens() {
        val pool = listOf("a", "b", "c")
        val next = WidgetRotationEngine.selectNextCardId(
            strategy = WidgetRotationStrategy.RANDOM,
            eligiblePool = pool,
            dueIds = emptyList(), forgottenIds = emptyList(), favoriteIds = emptyList(),
            newIds = emptyList(), customDeckIds = emptyList(),
            currentCardId = "a", recentHistory = listOf("b"),
        )
        assertEquals("c", next)

        val seqNext = WidgetRotationEngine.selectNextCardId(
            strategy = WidgetRotationStrategy.SEQUENTIAL,
            eligiblePool = pool,
            dueIds = emptyList(), forgottenIds = emptyList(), favoriteIds = emptyList(),
            newIds = emptyList(), customDeckIds = emptyList(),
            currentCardId = "b", recentHistory = emptyList(),
        )
        assertEquals("c", seqNext)

        assertTrue(WidgetRotationEngine.isDuplicateRatingToken("tok_1", "tok_1"))
        assertFalse(WidgetRotationEngine.isDuplicateRatingToken("tok_1", "tok_2"))
        assertNotEquals("a", next)
    }

    @Test
    fun handwriting_validatesGoodReversedAndShortStrokes() {
        val ref = StrokeGeometry.sampleSvgPath("M 20,50 L 90,50")
        assertTrue(ref.size >= 2)

        val good = (0..10).map { i -> StrokePoint(21f + i * 6.8f, 51f) }
        assertTrue(StrokeGeometry.validateStroke(good, ref, ValidationStrictness.BALANCED).accepted)

        val reversed = (0..10).map { i -> StrokePoint(90f - i * 7f, 50f) }
        val revRes = StrokeGeometry.validateStroke(reversed, ref, ValidationStrictness.BALANCED)
        assertFalse(revRes.accepted)
        assertTrue(revRes.isReversed)

        val tooShort = listOf(StrokePoint(20f, 50f), StrokePoint(28f, 50f))
        assertFalse(StrokeGeometry.validateStroke(tooShort, ref, ValidationStrictness.BALANCED).accepted)
    }

    @Test
    fun csvAndBackup_roundTripAndValidation() {
        val exported = CsvCodec.export(listOf(CsvRow("日本", "Japan, nippon", "N5")))
        val parsed = CsvCodec.parse(exported)
        assertEquals(1, parsed.rows.size)
        assertEquals("Japan, nippon", parsed.rows.first().back)
        assertTrue(parsed.errors.isEmpty())

        val bad = CsvCodec.parse("only_one_column\n語,word,N5")
        assertEquals(1, bad.rows.size)
        assertEquals(1, bad.errors.size)

        val payload = BackupPayload(1, baseNow, listOf("k_1" to "KANJI"), JSONArray(), JSONArray(), JSONArray(), JSONArray())
        val json = BackupCodec.serialize(payload)
        val decoded = BackupCodec.deserialize(json).getOrThrow()
        assertEquals(1, decoded.favorites.size)
        assertEquals("k_1", decoded.favorites.first().first)
    }

    @Test
    fun japaneseTextUtils_normalizesAndRomanizes() {
        assertEquals("にほん", JapaneseTextUtils.katakanaToHiragana("ニホン"))
        assertEquals("kotoba", JapaneseTextUtils.kanaToRomaji("ことば"))
        assertEquals("gakkou", JapaneseTextUtils.kanaToRomaji("がっこう"))
        assertEquals("shinjuku", JapaneseTextUtils.kanaToRomaji("しんじゅく"))
    }

    @Test
    fun ttsSanitize_stripsOkuriganaAndAffixes() {
        assertEquals("ひとつ", com.kotoba.jlpt.core.audio.JapaneseTtsManager.sanitizeForSpeech("ひと.つ"))
        assertEquals("び", com.kotoba.jlpt.core.audio.JapaneseTtsManager.sanitizeForSpeech("-び"))
        assertEquals("おきる", com.kotoba.jlpt.core.audio.JapaneseTtsManager.sanitizeForSpeech("お.きる"))
        assertEquals("コーヒー", com.kotoba.jlpt.core.audio.JapaneseTtsManager.sanitizeForSpeech("コーヒー"))
        assertEquals("ことば", com.kotoba.jlpt.core.audio.JapaneseTtsManager.sanitizeForSpeech("  こ・と・ば  "))
    }
}
