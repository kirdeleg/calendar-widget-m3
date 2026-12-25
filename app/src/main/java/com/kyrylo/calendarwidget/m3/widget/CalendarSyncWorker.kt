package com.kyrylo.calendarwidget.m3.widget

import android.content.Context
import android.provider.CalendarContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kyrylo.calendarwidget.m3.CalendarWidgetApp
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Keeps all Calendar M3 widgets fresh automatically:
 * 1. ContentUriTrigger reacts immediately when Google/device calendars change.
 * 2. Midnight rollover refreshes "Today" cleanly at 00:01 every day.
 * 3. Lightweight periodic backup every 4 hours.
 */
class CalendarSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CalendarWidgetApp ?: return Result.success()
        app.container.repository.refreshAllWidgets()

        if (tags.contains(TAG_CONTENT_OBSERVER)) {
            scheduleCalendarContentObserver(applicationContext)
        }
        if (tags.contains(TAG_MIDNIGHT_ROLLOVER)) {
            scheduleNextMidnightRollover(applicationContext)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_CONTENT_OBSERVER = "calendar_m3_content_observer"
        private const val WORK_MIDNIGHT = "calendar_m3_midnight_rollover"
        private const val WORK_PERIODIC = "calendar_m3_periodic_sync"

        private const val TAG_CONTENT_OBSERVER = "tag_content_observer"
        private const val TAG_MIDNIGHT_ROLLOVER = "tag_midnight_rollover"

        fun scheduleAll(context: Context) {
            scheduleCalendarContentObserver(context)
            scheduleNextMidnightRollover(context)
            schedulePeriodicBackup(context)
        }

        fun scheduleCalendarContentObserver(context: Context) {
            val constraints = Constraints.Builder()
                .addContentUriTrigger(CalendarContract.Events.CONTENT_URI, true)
                .addContentUriTrigger(CalendarContract.Instances.CONTENT_URI, true)
                .setTriggerContentUpdateDelay(2, TimeUnit.SECONDS)
                .setTriggerContentMaxDelay(10, TimeUnit.SECONDS)
                .build()

            val request = OneTimeWorkRequestBuilder<CalendarSyncWorker>()
                .setConstraints(constraints)
                .addTag(TAG_CONTENT_OBSERVER)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_CONTENT_OBSERVER,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun scheduleNextMidnightRollover(context: Context) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atTime(0, 1)
            val delayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(60_000L)

            val request = OneTimeWorkRequestBuilder<CalendarSyncWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .addTag(TAG_MIDNIGHT_ROLLOVER)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_MIDNIGHT,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        private fun schedulePeriodicBackup(context: Context) {
            val request = PeriodicWorkRequestBuilder<CalendarSyncWorker>(4, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
