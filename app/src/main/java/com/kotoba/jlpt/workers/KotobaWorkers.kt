package com.kotoba.jlpt.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kotoba.jlpt.KotobaApplication
import com.kotoba.jlpt.MainActivity
import com.kotoba.jlpt.R
import com.kotoba.jlpt.core.database.WidgetConfigurationEntity
import com.kotoba.jlpt.widget.KotobaWidgetUpdater
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

object KotobaWorkScheduler {
    private const val WIDGET_WORK_NAME = "kotoba_widget_rotation_poll"
    private const val REMINDER_WORK_NAME = "kotoba_daily_study_reminder"

    /**
     * Single coordinated periodic worker checking eligibility against each widget's
     * nextEligibleRotationAt timestamp. Only scheduled when active auto-rotating widgets exist.
     */
    fun scheduleWidgetRotationIfNeeded(context: Context, configs: List<WidgetConfigurationEntity>) {
        val wm = WorkManager.getInstance(context)
        val hasAuto = configs.any { it.rotationIntervalMinutes > 0L } || KotobaWidgetUpdater.getAllActiveWidgetIds(context).isNotEmpty()
        if (!hasAuto) {
            wm.cancelUniqueWork(WIDGET_WORK_NAME)
            return
        }
        val req = PeriodicWorkRequestBuilder<WidgetRotationWorker>(15, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WIDGET_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun cancelWidgetRotation(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WIDGET_WORK_NAME)
    }

    fun scheduleDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(REMINDER_WORK_NAME)
            return
        }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMinutes = ((target.timeInMillis - now.timeInMillis) / 60_000L).coerceAtLeast(1L)
        val req = PeriodicWorkRequestBuilder<StudyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(REMINDER_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}

class WidgetRotationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            KotobaWidgetUpdater.refreshAllWidgets(applicationContext, checkRotation = true)
            val app = applicationContext as? KotobaApplication
            if (app != null) {
                val prefs = app.container.preferences.preferencesFlow.first()
                if (prefs.lockScreenNotificationEnabled) {
                    KotobaNotificationHelper.showLockScreenCardNotification(applicationContext)
                }
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

class StudyReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? KotobaApplication ?: return Result.success()
        val prefs = app.container.preferences.preferencesFlow.first()
        if (!prefs.remindersEnabled) return Result.success()
        KotobaNotificationHelper.showStudyReminder(applicationContext)
        return Result.success()
    }
}

object KotobaNotificationHelper {
    const val CHANNEL_REMINDERS = "kotoba_reminders"
    const val CHANNEL_LOCK_CARD = "kotoba_lock_card"
    private const val ID_REMINDER = 1001
    private const val ID_LOCK_CARD = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Study Reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Gentle daily Japanese study reminders"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_LOCK_CARD, "Lock-Screen Card Alternative", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Optional ordinary notification showing a daily kanji when lock-screen widgets are unavailable"
            }
        )
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

    fun showStudyReminder(context: Context) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val pi = PendingIntent.getActivity(
            context,
            ID_REMINDER,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Time for a calm Japanese moment")
            .setContentText("Your daily kanji and flashcards are ready in Kotoba.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.notify(ID_REMINDER, notif)
    }

    suspend fun showLockScreenCardNotification(context: Context) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val app = context.applicationContext as? KotobaApplication ?: return
        app.container.seedImporter.ensureSeeded()
        val kanji = app.container.repository.getKanjiByLevels(listOf("N5")).randomOrNull() ?: return
        val pi = PendingIntent.getActivity(
            context,
            ID_LOCK_CARD,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_LOCK_CARD)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${kanji.character}  ·  ${kanji.primaryMeaning}")
            .setContentText("${kanji.primaryReading}  (${kanji.jlpt} · Notification alternative)")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.notify(ID_LOCK_CARD, notif)
    }

    fun dismissLockScreenCardNotification(context: Context) {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(ID_LOCK_CARD)
    }
}
