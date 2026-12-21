package com.kotoba.jlpt.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kotoba.jlpt.core.model.JlptLevel
import com.kotoba.jlpt.core.model.LearningGoalFocus
import com.kotoba.jlpt.core.model.ThemeMode
import com.kotoba.jlpt.core.model.UserPreferences
import com.kotoba.jlpt.core.model.ValidationStrictness
import com.kotoba.jlpt.core.model.WidgetInterval
import com.kotoba.jlpt.core.model.WidgetTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kotobaDataStore: DataStore<Preferences> by preferencesDataStore(name = "kotoba_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val TARGET_LEVEL = stringPreferencesKey("target_level")
        val GOAL_FOCUS = stringPreferencesKey("goal_focus")
        val DAILY_NEW_GOAL = intPreferencesKey("daily_new_goal")
        val DAILY_REVIEW_GOAL = intPreferencesKey("daily_review_goal")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_ROMAJI = booleanPreferencesKey("show_romaji")
        val SHOW_PRONUNCIATION_HINTS = booleanPreferencesKey("show_pronunciation_hints")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LOCK_SCREEN_NOTIFICATION = booleanPreferencesKey("lock_screen_notification")
        val EXAM_TARGET_DATE = longPreferencesKey("exam_target_date")
        val VALIDATION_STRICTNESS = stringPreferencesKey("validation_strictness")
        val DEFAULT_WIDGET_THEME = stringPreferencesKey("default_widget_theme")
        val DEFAULT_WIDGET_INTERVAL = longPreferencesKey("default_widget_interval")
        val UNLOCK_REFRESH_BEST_EFFORT = booleanPreferencesKey("unlock_refresh_best_effort")
    }

    val preferencesFlow: Flow<UserPreferences> = context.kotobaDataStore.data.map { p ->
        UserPreferences(
            onboardingComplete = p[Keys.ONBOARDING_COMPLETE] ?: false,
            targetLevel = JlptLevel.fromString(p[Keys.TARGET_LEVEL] ?: "N5"),
            learningGoalFocus = runCatching {
                LearningGoalFocus.valueOf(p[Keys.GOAL_FOCUS] ?: LearningGoalFocus.BOTH.name)
            }.getOrDefault(LearningGoalFocus.BOTH),
            dailyNewGoal = (p[Keys.DAILY_NEW_GOAL] ?: 5).coerceIn(1, 50),
            dailyReviewGoal = (p[Keys.DAILY_REVIEW_GOAL] ?: 20).coerceIn(5, 200),
            themeMode = runCatching {
                ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            showRomaji = p[Keys.SHOW_ROMAJI] ?: true,
            showPronunciationHints = p[Keys.SHOW_PRONUNCIATION_HINTS] ?: false,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            audioSpeed = (p[Keys.AUDIO_SPEED] ?: 0.9f).coerceIn(0.5f, 1.5f),
            remindersEnabled = p[Keys.REMINDERS_ENABLED] ?: false,
            reminderHour = (p[Keys.REMINDER_HOUR] ?: 19).coerceIn(0, 23),
            reminderMinute = (p[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            lockScreenNotificationEnabled = p[Keys.LOCK_SCREEN_NOTIFICATION] ?: false,
            examTargetDateMillis = p[Keys.EXAM_TARGET_DATE] ?: 0L,
            validationStrictness = runCatching {
                ValidationStrictness.valueOf(p[Keys.VALIDATION_STRICTNESS] ?: ValidationStrictness.BALANCED.name)
            }.getOrDefault(ValidationStrictness.BALANCED),
            defaultWidgetTheme = WidgetTheme.fromString(p[Keys.DEFAULT_WIDGET_THEME] ?: WidgetTheme.RICE_PAPER.name),
            defaultWidgetInterval = WidgetInterval.fromMinutes(p[Keys.DEFAULT_WIDGET_INTERVAL] ?: 120L),
            unlockRefreshBestEffort = p[Keys.UNLOCK_REFRESH_BEST_EFFORT] ?: false,
        )
    }

    suspend fun completeOnboarding(
        level: JlptLevel,
        focus: LearningGoalFocus,
        dailyNewGoal: Int,
    ) {
        context.kotobaDataStore.edit { p ->
            p[Keys.ONBOARDING_COMPLETE] = true
            p[Keys.TARGET_LEVEL] = level.name
            p[Keys.GOAL_FOCUS] = focus.name
            p[Keys.DAILY_NEW_GOAL] = dailyNewGoal.coerceIn(1, 50)
        }
    }

    suspend fun updateTargetLevel(level: JlptLevel) {
        context.kotobaDataStore.edit { it[Keys.TARGET_LEVEL] = level.name }
    }

    suspend fun updateDailyGoals(newGoal: Int, reviewGoal: Int) {
        context.kotobaDataStore.edit {
            it[Keys.DAILY_NEW_GOAL] = newGoal.coerceIn(1, 50)
            it[Keys.DAILY_REVIEW_GOAL] = reviewGoal.coerceIn(5, 200)
        }
    }

    suspend fun updateTheme(mode: ThemeMode) {
        context.kotobaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateShowRomaji(show: Boolean) {
        context.kotobaDataStore.edit { it[Keys.SHOW_ROMAJI] = show }
    }

    suspend fun updateShowHints(show: Boolean) {
        context.kotobaDataStore.edit { it[Keys.SHOW_PRONUNCIATION_HINTS] = show }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.kotobaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateAudioSpeed(speed: Float) {
        context.kotobaDataStore.edit { it[Keys.AUDIO_SPEED] = speed.coerceIn(0.5f, 1.5f) }
    }

    suspend fun updateReminders(enabled: Boolean, hour: Int, minute: Int) {
        context.kotobaDataStore.edit {
            it[Keys.REMINDERS_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateLockScreenNotification(enabled: Boolean) {
        context.kotobaDataStore.edit { it[Keys.LOCK_SCREEN_NOTIFICATION] = enabled }
    }

    suspend fun updateExamDate(millis: Long) {
        context.kotobaDataStore.edit { it[Keys.EXAM_TARGET_DATE] = millis }
    }

    suspend fun updateStrictness(strictness: ValidationStrictness) {
        context.kotobaDataStore.edit { it[Keys.VALIDATION_STRICTNESS] = strictness.name }
    }

    suspend fun updateWidgetDefaults(theme: WidgetTheme, interval: WidgetInterval) {
        context.kotobaDataStore.edit {
            it[Keys.DEFAULT_WIDGET_THEME] = theme.name
            it[Keys.DEFAULT_WIDGET_INTERVAL] = interval.minutes
        }
    }

    suspend fun updateUnlockRefresh(enabled: Boolean) {
        context.kotobaDataStore.edit { it[Keys.UNLOCK_REFRESH_BEST_EFFORT] = enabled }
    }
}
