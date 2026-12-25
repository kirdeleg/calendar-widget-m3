package com.kyrylo.calendarwidget.m3.data.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneOffset

/**
 * Reads friends' birthdays from Android Contacts (optional READ_CONTACTS permission)
 * so the widget displays the signature gift icon (🎁) and the Day Agenda Popup can show age.
 */
class ContactsBirthdayReader(private val context: Context) {

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun loadBirthdaysInRange(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        existingEvents: List<CalendarEventItem>,
    ): List<CalendarEventItem> {
        if (!hasContactsPermission()) return emptyList()

        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Event.START_DATE,
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?"
        val selectionArgs = arrayOf(
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString(),
        )

        val years = (startDate.year..endDateInclusive.year).toList()
        val seenKeys = hashSetOf<String>()
        val results = mutableListOf<CalendarEventItem>()

        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null,
            )?.use { cursor ->
                val contactIdIdx = cursor.getColumnIndexOrThrow(ContactsContract.Data.CONTACT_ID)
                val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                val dateIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Event.START_DATE)

                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(contactIdIdx)
                    val lookupKey = cursor.getString(lookupIdx)
                    val name = cursor.getString(nameIdx)?.trim().takeIf { !it.isNullOrEmpty() } ?: continue
                    val rawDate = cursor.getString(dateIdx)?.trim().orEmpty()
                    val parsed = parseBirthdayString(rawDate) ?: continue

                    for (year in years) {
                        val occurrenceDate = resolveDateForYear(parsed.monthDay, year)
                        if (occurrenceDate.isBefore(startDate) || occurrenceDate.isAfter(endDateInclusive)) {
                            continue
                        }
                        val dedupeKey = "${name.lowercase()}|$occurrenceDate"
                        if (!seenKeys.add(dedupeKey)) continue

                        // Avoid duplicating an event already present in Google's Birthdays calendar
                        val alreadyInCalendar = existingEvents.any { ev ->
                            ev.isBirthday &&
                                ev.startDate == occurrenceDate &&
                                ev.title.contains(name, ignoreCase = true)
                        }
                        if (alreadyInCalendar) continue

                        val age = parsed.birthYear?.let { birthYear ->
                            (year - birthYear).takeIf { it in 1..130 }
                        }
                        val lookupUri = if (!lookupKey.isNullOrBlank()) {
                            ContactsContract.Contacts.getLookupUri(contactId, lookupKey).toString()
                        } else {
                            null
                        }
                        val startMillis = occurrenceDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                        val endMillis = occurrenceDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

                        results.add(
                            CalendarEventItem(
                                id = -contactId - (year * 100_000L),
                                calendarId = CONTACTS_BIRTHDAY_CALENDAR_ID,
                                calendarName = "Contacts",
                                title = name,
                                description = "",
                                location = "",
                                startMillis = startMillis,
                                endMillis = endMillis,
                                startDate = occurrenceDate,
                                endDateInclusive = occurrenceDate,
                                allDay = true,
                                color = BIRTHDAY_ACCENT_COLOR,
                                isBirthday = true,
                                birthdayAge = age,
                                isFromContacts = true,
                                contactLookupUri = lookupUri,
                            )
                        )
                    }
                }
            }
        }
        return results
    }

    internal data class ParsedBirthday(
        val monthDay: MonthDay,
        val birthYear: Int?,
    )

    companion object {
        const val CONTACTS_BIRTHDAY_CALENDAR_ID = -9001L
        const val BIRTHDAY_ACCENT_COLOR = 0xFFE6C84F.toInt()

        internal fun parseBirthdayString(raw: String): ParsedBirthday? {
            if (raw.isBlank()) return null
            val clean = raw.trim().substringBefore('T').substringBefore(' ')

            // Formats: --MM-DD or --MMDD
            if (clean.startsWith("--")) {
                val rest = clean.removePrefix("--").replace("-", "")
                if (rest.length == 4) {
                    val m = rest.substring(0, 2).toIntOrNull() ?: return null
                    val d = rest.substring(2, 4).toIntOrNull() ?: return null
                    return runCatching { ParsedBirthday(MonthDay.of(m, d), null) }.getOrNull()
                }
            }

            // Format: YYYY-MM-DD or YYYY/MM/DD
            val parts = clean.split('-', '/', '.')
            if (parts.size == 3) {
                val p0 = parts[0].toIntOrNull()
                val p1 = parts[1].toIntOrNull()
                val p2 = parts[2].toIntOrNull()
                if (p0 != null && p1 != null && p2 != null) {
                    if (p0 >= 1900 && p1 in 1..12 && p2 in 1..31) {
                        return runCatching { ParsedBirthday(MonthDay.of(p1, p2), p0) }.getOrNull()
                    }
                    if (p2 >= 1900 && p0 in 1..12 && p1 in 1..31) {
                        return runCatching { ParsedBirthday(MonthDay.of(p0, p1), p2) }.getOrNull()
                    }
                }
            }

            // Format: YYYYMMDD
            if (clean.length == 8 && clean.all { it.isDigit() }) {
                val y = clean.substring(0, 4).toInt()
                val m = clean.substring(4, 6).toInt()
                val d = clean.substring(6, 8).toInt()
                return runCatching { ParsedBirthday(MonthDay.of(m, d), y) }.getOrNull()
            }
            return null
        }

        private fun resolveDateForYear(monthDay: MonthDay, year: Int): LocalDate {
            return if (monthDay.monthValue == 2 && monthDay.dayOfMonth == 29 && !LocalDate.of(year, 1, 1).isLeapYear) {
                LocalDate.of(year, 2, 28)
            } else {
                monthDay.atYear(year)
            }
        }
    }
}
