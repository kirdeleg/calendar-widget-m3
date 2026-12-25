package com.kyrylo.calendarwidget.m3.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class InstalledCalendarApp(
    val packageName: String,
    val label: String,
)

object CalendarIntents {

    const val EXTRA_WIDGET_ID = "extra_widget_id"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"

    fun createNewEventIntent(
        date: LocalDate = LocalDate.now(),
        preferredPackage: String = "",
    ): Intent {
        val zone = ZoneId.systemDefault()
        val nowHour = LocalTime.now().hour.coerceIn(8, 21)
        val startMillis = date.atTime(nowHour, 0).atZone(zone).toInstant().toEpochMilli()
        val endMillis = date.atTime((nowHour + 1).coerceAtMost(23), 0).atZone(zone).toInstant().toEpochMilli()

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            if (preferredPackage.isNotBlank()) {
                setPackage(preferredPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openDayInCalendarIntent(
        date: LocalDate,
        preferredPackage: String = "",
    ): Intent {
        val startMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .let { ContentUris.appendId(it, startMillis).build() }

        return Intent(Intent.ACTION_VIEW, uri).apply {
            if (preferredPackage.isNotBlank()) {
                setPackage(preferredPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openEventIntent(
        eventId: Long,
        startMillis: Long,
        endMillis: Long,
        preferredPackage: String = "",
    ): Intent {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        return Intent(Intent.ACTION_VIEW, uri).apply {
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            if (preferredPackage.isNotBlank()) {
                setPackage(preferredPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openContactIntent(lookupUri: String): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchSafely(context: Context, intent: Intent) {
        val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!launched && intent.`package` != null) {
            val fallback = Intent(intent).apply { setPackage(null) }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun queryInstalledCalendarApps(context: Context): List<InstalledCalendarApp> {
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
        return runCatching {
            pm.queryIntentActivities(probe, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledCalendarApp(packageName = pkg, label = label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }
}
