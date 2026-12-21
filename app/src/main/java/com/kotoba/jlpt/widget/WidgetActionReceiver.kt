package com.kotoba.jlpt.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kotoba.jlpt.KotobaApplication
import com.kotoba.jlpt.core.model.CardType
import com.kotoba.jlpt.core.model.LearningMode
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.domain.widget.WidgetRotationEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(KotobaWidgetUpdater.EXTRA_WIDGET_ID, -1)
        if (widgetId < 0) return
        val typeName = intent.getStringExtra(KotobaWidgetUpdater.EXTRA_WIDGET_TYPE) ?: WidgetType.KANJI_MOMENT.name
        val type = runCatching { WidgetType.valueOf(typeName) }.getOrDefault(WidgetType.KANJI_MOMENT)
        val token = intent.getStringExtra(KotobaWidgetUpdater.EXTRA_TOKEN).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KotobaApplication ?: return@launch
                val repo = app.container.repository
                app.container.seedImporter.ensureSeeded()

                when (intent.action) {
                    KotobaWidgetUpdater.ACTION_NEXT -> {
                        KotobaWidgetUpdater.updateWidget(context, widgetId, type, forceRotate = true)
                    }
                    KotobaWidgetUpdater.ACTION_REVEAL -> {
                        val cfg = repo.getWidgetConfig(widgetId)
                        if (cfg != null) {
                            repo.saveWidgetConfig(cfg.copy(isAnswerRevealed = true))
                        }
                        KotobaWidgetUpdater.updateWidget(context, widgetId, type, forceRotate = false, checkRotation = false)
                    }
                    KotobaWidgetUpdater.ACTION_RATE -> {
                        val ratingRaw = intent.getStringExtra(KotobaWidgetUpdater.EXTRA_RATING) ?: return@launch
                        val rating = runCatching { ReviewRating.valueOf(ratingRaw) }.getOrNull() ?: return@launch
                        val cfg = repo.getWidgetConfig(widgetId) ?: return@launch
                        // Duplicate tap guard
                        if (WidgetRotationEngine.isDuplicateRatingToken(cfg.lastRatedToken, token)) return@launch
                        if (cfg.currentCardId.isNotBlank()) {
                            repo.recordReview(
                                cardId = cfg.currentCardId,
                                learningMode = LearningMode.KANJI_TO_MEANING,
                                cardType = CardType.KANJI,
                                rating = rating,
                                source = "WIDGET",
                                interactionToken = token,
                            )
                            repo.saveWidgetConfig(cfg.copy(lastRatedToken = token, isAnswerRevealed = false))
                        }
                        KotobaWidgetUpdater.updateWidget(context, widgetId, type, forceRotate = true)
                        // Also update any Progress widgets immediately
                        KotobaWidgetUpdater.refreshAllWidgets(context, checkRotation = false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
