package com.kotoba.jlpt.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.kotoba.jlpt.KotobaApplication
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.workers.KotobaWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseKotobaWidgetProvider(
    private val widgetType: WidgetType,
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { id ->
                    KotobaWidgetUpdater.updateWidget(context, id, widgetType, forceRotate = false, checkRotation = true)
                }
                val app = context.applicationContext as? KotobaApplication
                if (app != null) {
                    KotobaWorkScheduler.scheduleWidgetRotationIfNeeded(context, app.container.repository.getAllWidgetConfigs())
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Re-render without rotating so card stays stable during resize
                KotobaWidgetUpdater.updateWidget(context, appWidgetId, widgetType, forceRotate = false, checkRotation = false)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KotobaApplication ?: return@launch
                appWidgetIds.forEach { app.container.repository.deleteWidgetConfig(it) }
                val remaining = KotobaWidgetUpdater.getAllActiveWidgetIds(context)
                if (remaining.isEmpty()) {
                    KotobaWorkScheduler.cancelWidgetRotation(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class KanjiWidgetProvider : BaseKotobaWidgetProvider(WidgetType.KANJI_MOMENT)
class VocabWidgetProvider : BaseKotobaWidgetProvider(WidgetType.VOCAB_MOMENT)
class FlashcardWidgetProvider : BaseKotobaWidgetProvider(WidgetType.INTERACTIVE_FLASHCARD)
class ProgressWidgetProvider : BaseKotobaWidgetProvider(WidgetType.DAILY_PROGRESS)
class QuoteWidgetProvider : BaseKotobaWidgetProvider(WidgetType.DAILY_QUOTE)
class WritingWidgetProvider : BaseKotobaWidgetProvider(WidgetType.WRITING_SHORTCUT)
