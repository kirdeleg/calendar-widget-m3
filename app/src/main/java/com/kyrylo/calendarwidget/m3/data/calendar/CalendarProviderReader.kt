package com.kyrylo.calendarwidget.m3.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.CalendarSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class CalendarProviderReader(private val context: Context) {

    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun loadCalendars(): List<CalendarSource> {
        if (!hasCalendarPermission()) return emptyList()

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.OWNER_ACCOUNT,
            CalendarContract.Calendars.VISIBLE,
        )

        val result = mutableListOf<CalendarSource>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Calendars.ACCOUNT_NAME} ASC, ${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val accTypeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                val primaryIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)
                val ownerIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.OWNER_ACCOUNT)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: "Calendar"
                    val accountName = cursor.getString(accNameIdx).orEmpty()
                    val accountType = cursor.getString(accTypeIdx).orEmpty()
                    val owner = cursor.getString(ownerIdx).orEmpty()
                    val color = cursor.getInt(colorIdx).takeIf { it != 0 } ?: DEFAULT_EVENT_COLOR
                    val isPrimary = cursor.getInt(primaryIdx) == 1

                    result.add(
                        CalendarSource(
                            id = id,
                            displayName = displayName,
                            accountName = accountName,
                            accountType = accountType,
                            color = ensureOpaqueColor(color),
                            isPrimary = isPrimary,
                            isBirthdayCalendar = isBirthdayCalendarMeta(displayName, owner, accountName),
                        )
                    )
                }
            }
        }
        return result
    }

    fun loadEvents(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        excludedCalendarIds: Set<Long>,
        calendarsById: Map<Long, CalendarSource>,
    ): List<CalendarEventItem> {
        if (!hasCalendarPermission()) return emptyList()

        val zone = ZoneId.systemDefault()
        // Pad window by ±2 days to safely include UTC all-day boundaries
        val queryStartMillis = startDate.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val queryEndMillis = endDateInclusive.plusDays(3).atStartOfDay(zone).toInstant().toEpochMilli()

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, queryStartMillis)
        ContentUris.appendId(uriBuilder, queryEndMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.OWNER_ACCOUNT,
        )

        val items = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val eventIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val calIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val descIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val calNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val ownerIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.OWNER_ACCOUNT)

                while (cursor.moveToNext()) {
                    val calId = cursor.getLong(calIdIdx)
                    if (calId in excludedCalendarIds) continue

                    val eventId = cursor.getLong(eventIdIdx)
                    val title = cursor.getString(titleIdx)?.trim().takeIf { !it.isNullOrEmpty() } ?: "(No title)"
                    val description = cursor.getString(descIdx)?.trim().orEmpty()
                    val location = cursor.getString(locIdx)?.trim().orEmpty()
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx).coerceAtLeast(begin)
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val rawColor = cursor.getInt(colorIdx)
                    val calSource = calendarsById[calId]
                    val calName = cursor.getString(calNameIdx)?.takeIf { it.isNotBlank() }
                        ?: calSource?.displayName.orEmpty()
                    val owner = cursor.getString(ownerIdx).orEmpty()

                    val eventStartDate: LocalDate
                    val eventEndDateInclusive: LocalDate
                    if (allDay) {
                        eventStartDate = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
                        val endAdjust = if (end > begin) end - 1L else begin
                        val computedEnd = Instant.ofEpochMilli(endAdjust).atZone(ZoneOffset.UTC).toLocalDate()
                        eventEndDateInclusive = maxOf(eventStartDate, computedEnd)
                    } else {
                        eventStartDate = Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
                        val endAdjust = if (end > begin) end - 1L else begin
                        val computedEnd = Instant.ofEpochMilli(endAdjust).atZone(zone).toLocalDate()
                        eventEndDateInclusive = maxOf(eventStartDate, computedEnd)
                    }

                    if (eventEndDateInclusive.isBefore(startDate) || eventStartDate.isAfter(endDateInclusive)) {
                        continue
                    }

                    val isBirthday = (calSource?.isBirthdayCalendar == true) ||
                        isBirthdayCalendarMeta(calName, owner, "") ||
                        looksLikeBirthdayTitle(title)

                    val resolvedColor = ensureOpaqueColor(
                        when {
                            rawColor != 0 -> rawColor
                            calSource != null -> calSource.color
                            else -> DEFAULT_EVENT_COLOR
                        }
                    )

                    items.add(
                        CalendarEventItem(
                            id = eventId,
                            calendarId = calId,
                            calendarName = calName,
                            title = title,
                            description = description,
                            location = location,
                            startMillis = begin,
                            endMillis = end,
                            startDate = eventStartDate,
                            endDateInclusive = eventEndDateInclusive,
                            allDay = allDay,
                            color = resolvedColor,
                            isBirthday = isBirthday,
                        )
                    )
                }
            }
        }
        return items
    }

    companion object {
        const val DEFAULT_EVENT_COLOR = 0xFFE6C84F.toInt()

        fun ensureOpaqueColor(color: Int): Int {
            val rgb = color and 0x00FFFFFF
            return Color.argb(255, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }

        fun isBirthdayCalendarMeta(displayName: String, owner: String, accountName: String): Boolean {
            val joined = "$displayName $owner $accountName".lowercase()
            return joined.contains("#contacts@group.v.calendar.google.com") ||
                joined.contains("birthday") ||
                joined.contains("birthdays") ||
                joined.contains("дні народж") ||
                joined.contains("день народж") ||
                joined.contains("дни рожд") ||
                joined.contains("день рожд")
        }

        fun looksLikeBirthdayTitle(title: String): Boolean {
            val lower = title.lowercase()
            return lower.contains("birthday") ||
                lower.contains("день народж") ||
                lower.contains("дн ") ||
                lower.startsWith("дн:") ||
                lower.contains("🎂") ||
                lower.contains("🎁")
        }
    }
}
