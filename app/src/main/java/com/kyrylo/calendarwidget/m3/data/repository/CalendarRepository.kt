package com.kyrylo.calendarwidget.m3.data.repository

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.calendar.CalendarProviderReader
import com.kyrylo.calendarwidget.m3.data.calendar.ContactsBirthdayReader
import com.kyrylo.calendarwidget.m3.data.calendar.MonthGridBuilder
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.CalendarSource
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.MonthGridData
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.data.store.CalendarPreferencesStore
import com.kyrylo.calendarwidget.m3.data.store.StoredState
import com.kyrylo.calendarwidget.m3.widget.CalendarGlanceWidget
import com.kyrylo.calendarwidget.m3.widget.CalendarWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class CalendarRepository(
    private val context: Context,
    val preferencesStore: CalendarPreferencesStore,
    val calendarReader: CalendarProviderReader,
    val contactsBirthdayReader: ContactsBirthdayReader,
) {

    val storedStateFlow: Flow<StoredState> = preferencesStore.stateFlow

    private val _refreshVersion = MutableStateFlow(0L)
    val refreshVersion: StateFlow<Long> = _refreshVersion.asStateFlow()

    fun hasCalendarPermission(): Boolean = calendarReader.hasCalendarPermission()

    fun hasContactsPermission(): Boolean = contactsBirthdayReader.hasContactsPermission()

    fun getRealPlacedWidgetIds(): List<Int> {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, CalendarWidgetReceiver::class.java)
        return manager.getAppWidgetIds(provider).filter { it > 0 }.sorted()
    }

    suspend fun syncPlacedWidgetIds(): List<Int> {
        val realIds = getRealPlacedWidgetIds()
        preferencesStore.syncActiveWidgetIds(realIds.toSet())
        return realIds
    }

    suspend fun loadCalendars(): List<CalendarSource> = withContext(Dispatchers.IO) {
        calendarReader.loadCalendars()
    }

    suspend fun loadMonthGrid(
        config: WidgetConfig,
        globalSettings: GlobalSettings,
        today: LocalDate = LocalDate.now(),
        overrideMonth: YearMonth? = null,
    ): MonthGridData = withContext(Dispatchers.IO) {
        val locale = LocaleHelper.resolveLocale(globalSettings.language)
        val month = overrideMonth ?: config.resolveDisplayedMonth(today)
        val firstDay = MonthGridBuilder.resolveFirstDayOfWeek(config.firstDayOfWeek, locale)
        val (gridStart, gridEnd) = MonthGridBuilder.gridDateRange(month, firstDay)

        val calendars = calendarReader.loadCalendars()
        val calendarsById = calendars.associateBy { it.id }

        val calendarEvents = calendarReader.loadEvents(
            startDate = gridStart,
            endDateInclusive = gridEnd,
            excludedCalendarIds = config.excludedCalendarIds,
            calendarsById = calendarsById,
        )
        val contactBirthdays = if (config.showContactsBirthdays) {
            contactsBirthdayReader.loadBirthdaysInRange(
                startDate = gridStart,
                endDateInclusive = gridEnd,
                existingEvents = calendarEvents,
            )
        } else {
            emptyList()
        }

        MonthGridBuilder.build(
            displayedMonth = month,
            today = today,
            config = config,
            events = calendarEvents + contactBirthdays,
            locale = locale,
        )
    }

    suspend fun loadEventsForSingleDay(
        date: LocalDate,
        config: WidgetConfig,
        globalSettings: GlobalSettings,
    ): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        val locale = LocaleHelper.resolveLocale(globalSettings.language)
        val calendars = calendarReader.loadCalendars().associateBy { it.id }
        val calendarEvents = calendarReader.loadEvents(
            startDate = date,
            endDateInclusive = date,
            excludedCalendarIds = config.excludedCalendarIds,
            calendarsById = calendars,
        )
        val contactBirthdays = if (config.showContactsBirthdays) {
            contactsBirthdayReader.loadBirthdaysInRange(
                startDate = date,
                endDateInclusive = date,
                existingEvents = calendarEvents,
            )
        } else {
            emptyList()
        }
        (calendarEvents + contactBirthdays).sortedWith(
            compareByDescending<CalendarEventItem> { it.isBirthday }
                .thenByDescending { it.allDay }
                .thenBy { it.startMillis }
                .thenBy { it.title.lowercase(locale) }
        )
    }

    suspend fun updateWidgetConfigAndRefresh(
        appWidgetId: Int,
        transform: (WidgetConfig) -> WidgetConfig,
    ) {
        preferencesStore.updateWidgetConfig(appWidgetId, transform)
        refreshWidget(appWidgetId)
    }

    suspend fun updateGlobalSettingsAndRefresh(
        transform: (GlobalSettings) -> GlobalSettings,
    ) {
        preferencesStore.updateGlobalSettings(transform)
        val updated = preferencesStore.getSnapshot().globalSettings
        LocaleHelper.applySystemAppLocale(context, updated.language)
        refreshAllWidgets()
    }

    suspend fun refreshWidget(appWidgetId: Int) {
        _refreshVersion.value = _refreshVersion.value + 1L
        runCatching {
            val glanceManager = GlanceAppWidgetManager(context)
            val widget = CalendarGlanceWidget()
            if (appWidgetId > 0) {
                val glanceId = glanceManager.getGlanceIdBy(appWidgetId)
                widget.update(context, glanceId)
            } else {
                widget.updateAll(context)
            }
        }
    }

    suspend fun refreshAllWidgets() {
        _refreshVersion.value = _refreshVersion.value + 1L
        runCatching {
            CalendarGlanceWidget().updateAll(context)
        }
    }
}
