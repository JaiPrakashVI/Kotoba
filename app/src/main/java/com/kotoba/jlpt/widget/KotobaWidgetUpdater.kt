package com.kotoba.jlpt.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.net.toUri
import com.kotoba.jlpt.KotobaApplication
import com.kotoba.jlpt.MainActivity
import com.kotoba.jlpt.R
import com.kotoba.jlpt.core.common.DateUtils
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.core.model.MasteryStatus
import com.kotoba.jlpt.core.model.ReviewRating
import com.kotoba.jlpt.core.model.WidgetTheme
import com.kotoba.jlpt.core.model.WidgetType
import com.kotoba.jlpt.data.importer.CuratedContent
import com.kotoba.jlpt.domain.review.Sm2Scheduler
import com.kotoba.jlpt.workers.KotobaWorkScheduler
import kotlinx.coroutines.flow.first
import java.util.UUID

object KotobaWidgetUpdater {
    const val ACTION_NEXT = "com.kotoba.jlpt.widget.ACTION_NEXT"
    const val ACTION_REVEAL = "com.kotoba.jlpt.widget.ACTION_REVEAL"
    const val ACTION_RATE = "com.kotoba.jlpt.widget.ACTION_RATE"
    const val EXTRA_WIDGET_ID = "extra_widget_id"
    const val EXTRA_WIDGET_TYPE = "extra_widget_type"
    const val EXTRA_RATING = "extra_rating"
    const val EXTRA_TOKEN = "extra_token"

    const val DEEP_LINK_SCHEME = "kotoba"

    fun providerClassFor(type: WidgetType): Class<*> = when (type) {
        WidgetType.KANJI_MOMENT -> KanjiWidgetProvider::class.java
        WidgetType.VOCAB_MOMENT -> VocabWidgetProvider::class.java
        WidgetType.INTERACTIVE_FLASHCARD -> FlashcardWidgetProvider::class.java
        WidgetType.DAILY_PROGRESS -> ProgressWidgetProvider::class.java
        WidgetType.DAILY_QUOTE -> QuoteWidgetProvider::class.java
        WidgetType.WRITING_SHORTCUT -> WritingWidgetProvider::class.java
    }

    fun getAllActiveWidgetIds(context: Context): List<Pair<Int, WidgetType>> {
        val manager = AppWidgetManager.getInstance(context)
        val out = mutableListOf<Pair<Int, WidgetType>>()
        WidgetType.entries.forEach { type ->
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClassFor(type)))
            ids.forEach { id -> out.add(id to type) }
        }
        return out
    }

    suspend fun refreshAllWidgets(context: Context, checkRotation: Boolean = true) {
        val app = context.applicationContext as? KotobaApplication ?: return
        app.container.seedImporter.ensureSeeded()
        val active = getAllActiveWidgetIds(context)
        if (active.isEmpty()) {
            KotobaWorkScheduler.cancelWidgetRotation(context)
            return
        }
        active.forEach { (id, type) ->
            updateWidget(context, id, type, forceRotate = false, checkRotation = checkRotation)
        }
        KotobaWorkScheduler.scheduleWidgetRotationIfNeeded(context, app.container.repository.getAllWidgetConfigs())
    }

    suspend fun updateWidget(
        context: Context,
        widgetId: Int,
        defaultType: WidgetType,
        forceRotate: Boolean = false,
        checkRotation: Boolean = true,
    ) {
        val app = context.applicationContext as? KotobaApplication ?: return
        val repo = app.container.repository
        app.container.seedImporter.ensureSeeded()

        val config = if (checkRotation || forceRotate) {
            repo.rotateWidgetIfDue(widgetId, defaultType, forceManual = forceRotate)
        } else {
            repo.getWidgetConfig(widgetId) ?: repo.rotateWidgetIfDue(widgetId, defaultType, forceManual = true)
        }

        val theme = WidgetTheme.fromString(config.themeName)
        val manager = AppWidgetManager.getInstance(context)
        val views = when (defaultType) {
            WidgetType.KANJI_MOMENT -> buildKanjiViews(context, widgetId, config, theme)
            WidgetType.VOCAB_MOMENT -> buildVocabViews(context, widgetId, config, theme)
            WidgetType.INTERACTIVE_FLASHCARD -> buildFlashcardViews(context, widgetId, config, theme)
            WidgetType.DAILY_PROGRESS -> buildProgressViews(context, theme)
            WidgetType.DAILY_QUOTE -> buildQuoteViews(context, theme)
            WidgetType.WRITING_SHORTCUT -> buildWritingViews(context, widgetId, config, theme)
        }
        manager.updateAppWidget(widgetId, views)
    }

    private suspend fun buildKanjiViews(
        context: Context,
        widgetId: Int,
        config: WidgetConfigurationEntity,
        theme: WidgetTheme,
    ): RemoteViews {
        val repo = (context.applicationContext as KotobaApplication).container.repository
        val kanji = config.currentCardId.takeIf { it.isNotBlank() }?.let { repo.getKanji(it) }
            ?: repo.getKanjiByLevels(listOf("N5")).firstOrNull()
        val rv = RemoteViews(context.packageName, R.layout.widget_kanji)
        applyThemeBg(rv, theme)
        val textPrimary = theme.textPrimary.toInt()
        val textSecondary = theme.textSecondary.toInt()
        val accent = theme.accent.toInt()

        rv.setTextColor(R.id.widget_badge, accent)
        rv.setTextColor(R.id.widget_subtitle, textSecondary)
        rv.setTextColor(R.id.widget_kanji, textPrimary)
        rv.setTextColor(R.id.widget_meaning, textPrimary)
        rv.setTextColor(R.id.widget_reading, textSecondary)
        rv.setTextColor(R.id.widget_romaji, textSecondary)
        rv.setTextColor(R.id.widget_next_btn, textPrimary)
        applyPillBg(rv, R.id.widget_next_btn, theme)

        if (kanji != null) {
            rv.setTextViewText(R.id.widget_badge, kanji.jlpt)
            rv.setTextViewText(R.id.widget_kanji, kanji.character)
            rv.setTextViewText(R.id.widget_meaning, kanji.meanings.take(2).joinToString(", "))
            rv.setViewVisibility(R.id.widget_meaning, if (config.showMeaning) View.VISIBLE else View.GONE)
            val reading = listOfNotNull(
                kanji.kunyomi.firstOrNull(),
                kanji.onyomi.firstOrNull(),
            ).joinToString(" · ")
            rv.setTextViewText(R.id.widget_reading, reading)
            rv.setViewVisibility(R.id.widget_reading, if (config.showPronunciation && reading.isNotBlank()) View.VISIBLE else View.GONE)
            val romaji = listOfNotNull(
                kanji.kunyomi.firstOrNull()?.let { JapaneseTextUtils.kanaToRomaji(it) },
                kanji.onyomi.firstOrNull()?.let { JapaneseTextUtils.kanaToRomaji(it) },
            ).joinToString(" / ")
            rv.setTextViewText(R.id.widget_romaji, romaji)
            rv.setViewVisibility(R.id.widget_romaji, if (config.showRomaji && romaji.isNotBlank()) View.VISIBLE else View.GONE)
            rv.setOnClickPendingIntent(R.id.widget_root, deepLinkIntent(context, "kanji/${kanji.id}", widgetId * 10 + 1))
        }
        rv.setOnClickPendingIntent(R.id.widget_next_btn, actionBroadcast(context, ACTION_NEXT, widgetId, WidgetType.KANJI_MOMENT))
        return rv
    }

    private suspend fun buildVocabViews(
        context: Context,
        widgetId: Int,
        config: WidgetConfigurationEntity,
        theme: WidgetTheme,
    ): RemoteViews {
        val repo = (context.applicationContext as KotobaApplication).container.repository
        val vocab = config.currentCardId.takeIf { it.isNotBlank() }?.let { repo.getVocab(it) }
            ?: repo.getVocabByLevels(listOf("N5")).firstOrNull()
        val rv = RemoteViews(context.packageName, R.layout.widget_vocab)
        applyThemeBg(rv, theme)
        val textPrimary = theme.textPrimary.toInt()
        val textSecondary = theme.textSecondary.toInt()
        rv.setTextColor(R.id.widget_badge, theme.accent.toInt())
        rv.setTextColor(R.id.widget_subtitle, textSecondary)
        rv.setTextColor(R.id.widget_word, textPrimary)
        rv.setTextColor(R.id.widget_reading, textSecondary)
        rv.setTextColor(R.id.widget_meaning, textPrimary)
        rv.setTextColor(R.id.widget_next_btn, textPrimary)
        applyPillBg(rv, R.id.widget_next_btn, theme)

        if (vocab != null) {
            rv.setTextViewText(R.id.widget_badge, vocab.jlpt)
            rv.setTextViewText(R.id.widget_word, vocab.word)
            val readingLine = if (config.showRomaji && vocab.romaji.isNotBlank()) "${vocab.reading} · ${vocab.romaji}" else vocab.reading
            rv.setTextViewText(R.id.widget_reading, readingLine)
            rv.setViewVisibility(R.id.widget_reading, if (config.showPronunciation) View.VISIBLE else View.GONE)
            rv.setTextViewText(R.id.widget_meaning, vocab.meanings.take(2).joinToString(", "))
            rv.setViewVisibility(R.id.widget_meaning, if (config.showMeaning) View.VISIBLE else View.GONE)
            rv.setOnClickPendingIntent(R.id.widget_root, deepLinkIntent(context, "vocab/${vocab.id}", widgetId * 10 + 2))
        }
        rv.setOnClickPendingIntent(R.id.widget_next_btn, actionBroadcast(context, ACTION_NEXT, widgetId, WidgetType.VOCAB_MOMENT))
        return rv
    }

    private suspend fun buildFlashcardViews(
        context: Context,
        widgetId: Int,
        config: WidgetConfigurationEntity,
        theme: WidgetTheme,
    ): RemoteViews {
        val repo = (context.applicationContext as KotobaApplication).container.repository
        val kanji = config.currentCardId.takeIf { it.isNotBlank() }?.let { repo.getKanji(it) }
            ?: repo.getKanjiByLevels(listOf("N5")).firstOrNull()
        val rv = RemoteViews(context.packageName, R.layout.widget_flashcard)
        applyThemeBg(rv, theme)
        val textPrimary = theme.textPrimary.toInt()
        val textSecondary = theme.textSecondary.toInt()
        val accent = theme.accent.toInt()

        rv.setTextColor(R.id.widget_badge, accent)
        rv.setTextColor(R.id.widget_subtitle, textSecondary)
        rv.setTextColor(R.id.widget_next_btn, textSecondary)
        rv.setTextColor(R.id.widget_kanji, textPrimary)
        rv.setTextColor(R.id.widget_answer, textPrimary)
        rv.setTextColor(R.id.widget_reveal_btn, textPrimary)
        applyPillBg(rv, R.id.widget_reveal_btn, theme)
        applyPillBg(rv, R.id.widget_rate_again, theme)
        applyPillBg(rv, R.id.widget_rate_hard, theme)
        applyPillBg(rv, R.id.widget_rate_good, theme)
        applyPillBg(rv, R.id.widget_rate_easy, theme)

        if (kanji != null) {
            rv.setTextViewText(R.id.widget_badge, kanji.jlpt)
            rv.setTextViewText(R.id.widget_kanji, kanji.character)
            rv.setTextViewText(R.id.widget_answer, "${kanji.meanings.take(2).joinToString(", ")} · ${kanji.primaryReading}")
            rv.setOnClickPendingIntent(R.id.widget_kanji, deepLinkIntent(context, "kanji/${kanji.id}", widgetId * 10 + 3))
        }

        if (config.isAnswerRevealed) {
            rv.setViewVisibility(R.id.widget_answer, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_reveal_btn, View.GONE)
            rv.setViewVisibility(R.id.widget_rating_row, View.VISIBLE)
        } else {
            rv.setViewVisibility(R.id.widget_answer, View.GONE)
            rv.setViewVisibility(R.id.widget_reveal_btn, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_rating_row, View.GONE)
        }

        rv.setOnClickPendingIntent(R.id.widget_next_btn, actionBroadcast(context, ACTION_NEXT, widgetId, WidgetType.INTERACTIVE_FLASHCARD))
        rv.setOnClickPendingIntent(R.id.widget_reveal_btn, actionBroadcast(context, ACTION_REVEAL, widgetId, WidgetType.INTERACTIVE_FLASHCARD))
        val token = "${widgetId}_${config.currentCardId}_${config.lastRotatedAt}"
        rv.setOnClickPendingIntent(R.id.widget_rate_again, rateBroadcast(context, widgetId, ReviewRating.AGAIN, token))
        rv.setOnClickPendingIntent(R.id.widget_rate_hard, rateBroadcast(context, widgetId, ReviewRating.HARD, token))
        rv.setOnClickPendingIntent(R.id.widget_rate_good, rateBroadcast(context, widgetId, ReviewRating.GOOD, token))
        rv.setOnClickPendingIntent(R.id.widget_rate_easy, rateBroadcast(context, widgetId, ReviewRating.EASY, token))
        return rv
    }

    private suspend fun buildProgressViews(context: Context, theme: WidgetTheme): RemoteViews {
        val app = context.applicationContext as KotobaApplication
        val repo = app.container.repository
        val now = app.container.timeProvider.nowMillis()
        val prefs = app.container.preferences.preferencesFlow.first()
        val daily = repo.observeAllDailyProgress().first()
        val states = repo.observeReviewStates().first()
        val (streak, _) = Sm2Scheduler.calculateStreaks(daily, now)
        val todayRow = daily.firstOrNull { it.localDate == app.container.timeProvider.todayKey() }
        val reviewsToday = todayRow?.reviewsCompleted ?: 0
        val dueCount = states.count { it.masteryStatus != MasteryStatus.NEW.name && it.nextDueAt <= now }
        val learnedCount = states.filter { it.masteryStatus != MasteryStatus.NEW.name }.map { it.cardId }.distinct().size
        val goalPct = if (prefs.dailyReviewGoal > 0) (reviewsToday * 100 / prefs.dailyReviewGoal).coerceIn(0, 100) else 0

        val rv = RemoteViews(context.packageName, R.layout.widget_progress)
        applyThemeBg(rv, theme)
        rv.setTextColor(R.id.widget_subtitle, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_streak_val, theme.accent.toInt())
        rv.setTextColor(R.id.widget_due_val, theme.textPrimary.toInt())
        rv.setTextColor(R.id.widget_learned_val, theme.textPrimary.toInt())
        rv.setTextColor(R.id.widget_streak_lbl, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_due_lbl, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_learned_lbl, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_goal_text, theme.textSecondary.toInt())

        rv.setTextViewText(R.id.widget_streak_val, streak.toString())
        rv.setTextViewText(R.id.widget_due_val, dueCount.toString())
        rv.setTextViewText(R.id.widget_learned_val, learnedCount.toString())
        rv.setProgressBar(R.id.widget_goal_bar, 100, goalPct, false)
        rv.setTextViewText(R.id.widget_goal_text, "$reviewsToday / ${prefs.dailyReviewGoal} reviews today")
        rv.setOnClickPendingIntent(R.id.widget_root, deepLinkIntent(context, "today", 9001))
        return rv
    }

    private fun buildQuoteViews(context: Context, theme: WidgetTheme): RemoteViews {
        val dayKey = DateUtils.formatLocalDay(System.currentTimeMillis())
        val quote = CuratedContent.quoteForDay(dayKey)
        val rv = RemoteViews(context.packageName, R.layout.widget_quote)
        applyThemeBg(rv, theme)
        rv.setTextColor(R.id.widget_subtitle, theme.accent.toInt())
        rv.setTextColor(R.id.widget_quote_jp, theme.textPrimary.toInt())
        rv.setTextColor(R.id.widget_quote_reading, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_quote_en, theme.textPrimary.toInt())
        rv.setTextViewText(R.id.widget_quote_jp, quote.japanese)
        rv.setTextViewText(R.id.widget_quote_reading, quote.reading)
        rv.setTextViewText(R.id.widget_quote_en, quote.english)
        rv.setOnClickPendingIntent(R.id.widget_root, deepLinkIntent(context, "today", 9002))
        return rv
    }

    private suspend fun buildWritingViews(
        context: Context,
        widgetId: Int,
        config: WidgetConfigurationEntity,
        theme: WidgetTheme,
    ): RemoteViews {
        val repo = (context.applicationContext as KotobaApplication).container.repository
        val kanji = config.currentCardId.takeIf { it.isNotBlank() }?.let { repo.getKanji(it) }
            ?: repo.getKanjiByLevels(listOf("N5")).firstOrNull()
        val rv = RemoteViews(context.packageName, R.layout.widget_writing)
        applyThemeBg(rv, theme)
        rv.setTextColor(R.id.widget_kanji, theme.textPrimary.toInt())
        rv.setTextColor(R.id.widget_meaning, theme.textSecondary.toInt())
        rv.setTextColor(R.id.widget_write_btn, theme.accent.toInt())
        applyPillBg(rv, R.id.widget_write_btn, theme)
        if (kanji != null) {
            rv.setTextViewText(R.id.widget_kanji, kanji.character)
            rv.setTextViewText(R.id.widget_meaning, "${kanji.primaryMeaning} · ${kanji.strokes} strokes")
            val pi = deepLinkIntent(context, "write/${kanji.id}", widgetId * 10 + 6)
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
            rv.setOnClickPendingIntent(R.id.widget_write_btn, pi)
        }
        return rv
    }

    private fun applyThemeBg(rv: RemoteViews, theme: WidgetTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(theme.bgColor.toInt()))
        } else {
            rv.setInt(R.id.widget_root, "setBackgroundColor", theme.bgColor.toInt())
        }
    }

    private fun applyPillBg(rv: RemoteViews, viewId: Int, theme: WidgetTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setColorStateList(viewId, "setBackgroundTintList", ColorStateList.valueOf(theme.surfaceColor.toInt()))
        } else {
            rv.setInt(viewId, "setBackgroundColor", Color.argb(40, 128, 128, 128))
        }
    }

    private fun deepLinkIntent(context: Context, path: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$DEEP_LINK_SCHEME://app/$path".toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionBroadcast(context: Context, action: String, widgetId: Int, type: WidgetType): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_WIDGET_ID, widgetId)
            putExtra(EXTRA_WIDGET_TYPE, type.name)
            putExtra(EXTRA_TOKEN, UUID.randomUUID().toString())
        }
        return PendingIntent.getBroadcast(
            context,
            widgetId * 100 + action.hashCode().and(0x3F),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun rateBroadcast(context: Context, widgetId: Int, rating: ReviewRating, token: String): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_RATE
            putExtra(EXTRA_WIDGET_ID, widgetId)
            putExtra(EXTRA_WIDGET_TYPE, WidgetType.INTERACTIVE_FLASHCARD.name)
            putExtra(EXTRA_RATING, rating.name)
            putExtra(EXTRA_TOKEN, "${token}_${rating.name}")
        }
        return PendingIntent.getBroadcast(
            context,
            widgetId * 100 + 50 + rating.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun requestPinWidget(context: Context, type: WidgetType): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClassFor(type))
        return manager.requestPinAppWidget(provider, null, null)
    }
}
