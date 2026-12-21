package com.kotoba.jlpt.domain.widget

import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.model.WidgetRotationStrategy
import kotlin.random.Random

/**
 * Pure, clock-injectable engine deciding when a widget may rotate and which card
 * should appear next. Guarantees card stability between eligible rotation windows.
 */
object WidgetRotationEngine {

    fun isRotationDue(
        config: WidgetConfigurationEntity,
        nowMillis: Long,
        forceManual: Boolean = false,
    ): Boolean {
        if (config.currentCardId.isBlank()) return true
        if (forceManual) return true
        if (config.rotationIntervalMinutes <= 0L) return false // Manual only
        // Handle clock moving backward gracefully
        if (nowMillis < config.lastRotatedAt) return false
        return nowMillis >= config.nextEligibleRotationAt
    }

    fun nextEligibleTimestamp(nowMillis: Long, intervalMinutes: Long): Long {
        if (intervalMinutes <= 0L) return Long.MAX_VALUE
        return nowMillis + intervalMinutes * DateUtils.MINUTE_MILLIS
    }

    fun selectNextCardId(
        strategy: WidgetRotationStrategy,
        eligiblePool: List<String>,
        dueIds: List<String>,
        forgottenIds: List<String>,
        favoriteIds: List<String>,
        newIds: List<String>,
        customDeckIds: List<String>,
        currentCardId: String,
        recentHistory: List<String>,
        random: Random = Random.Default,
    ): String? {
        val primaryPool = when (strategy) {
            WidgetRotationStrategy.DUE_FIRST -> dueIds.ifEmpty { eligiblePool }
            WidgetRotationStrategy.FORGOTTEN -> forgottenIds.ifEmpty { eligiblePool }
            WidgetRotationStrategy.FAVORITES -> favoriteIds.ifEmpty { eligiblePool }
            WidgetRotationStrategy.NEW_CARDS -> newIds.ifEmpty { eligiblePool }
            WidgetRotationStrategy.CUSTOM_DECK -> customDeckIds.ifEmpty { eligiblePool }
            WidgetRotationStrategy.SEQUENTIAL,
            WidgetRotationStrategy.RANDOM -> eligiblePool
        }.distinct()

        if (primaryPool.isEmpty()) return null
        if (primaryPool.size == 1) return primaryPool.first()

        if (strategy == WidgetRotationStrategy.SEQUENTIAL) {
            val idx = primaryPool.indexOf(currentCardId)
            return if (idx < 0) primaryPool.first() else primaryPool[(idx + 1) % primaryPool.size]
        }

        // Prefer cards not equal to current and outside the recent window
        val notRecent = primaryPool.filter { it != currentCardId && it !in recentHistory }
        val pool = when {
            notRecent.isNotEmpty() -> notRecent
            else -> primaryPool.filter { it != currentCardId }.ifEmpty { primaryPool }
        }
        return pool[random.nextInt(pool.size)]
    }

    fun applyRotation(
        config: WidgetConfigurationEntity,
        nextCardId: String,
        nowMillis: Long,
    ): WidgetConfigurationEntity {
        val recent = config.recentCardIdsCsv
            .split(',')
            .filter { it.isNotBlank() && it != nextCardId }
            .toMutableList()
        if (config.currentCardId.isNotBlank()) recent.add(0, config.currentCardId)
        val trimmedRecent = recent.distinct().take(12)
        return config.copy(
            currentCardId = nextCardId,
            isAnswerRevealed = false,
            lastRotatedAt = nowMillis,
            nextEligibleRotationAt = nextEligibleTimestamp(nowMillis, config.rotationIntervalMinutes),
            recentCardIdsCsv = trimmedRecent.joinToString(","),
            passiveExposures = config.passiveExposures + 1,
        )
    }

    fun isDuplicateRatingToken(lastToken: String, incomingToken: String): Boolean =
        incomingToken.isNotBlank() && lastToken == incomingToken
}
