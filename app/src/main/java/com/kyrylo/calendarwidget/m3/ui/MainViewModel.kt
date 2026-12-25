package com.kyrylo.calendarwidget.m3.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kyrylo.calendarwidget.m3.CalendarWidgetApp
import com.kyrylo.calendarwidget.m3.data.CalendarIntents
import com.kyrylo.calendarwidget.m3.data.InstalledCalendarApp
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.calendar.MonthGridBuilder
import com.kyrylo.calendarwidget.m3.data.model.AppLanguage
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.CalendarSource
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.MonthGridData
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.data.store.StoredState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class MainUiState(
    val globalSettings: GlobalSettings = GlobalSettings(),
    val placedWidgetIds: List<Int> = emptyList(),
    val selectedWidgetId: Int = WidgetConfig.DEFAULT_TEMPLATE_ID,
    val widgetConfigs: Map<Int, WidgetConfig> = emptyMap(),
    val defaultTemplate: WidgetConfig = WidgetConfig(appWidgetId = WidgetConfig.DEFAULT_TEMPLATE_ID),
    val calendars: List<CalendarSource> = emptyList(),
    val installedCalendarApps: List<InstalledCalendarApp> = emptyList(),
    val hasCalendarPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val previewGrid: MonthGridData? = null,
    val isPreviewSampleData: Boolean = false,
) {
    val activeConfig: WidgetConfig
        get() = widgetConfigs[selectedWidgetId] ?: defaultTemplate
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CalendarWidgetApp
    private val repo = app.container.repository

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var lastStoredState: StoredState = StoredState()
    private var requestedWidgetId: Int? = null

    init {
        viewModelScope.launch {
            repo.storedStateFlow.collectLatest { stored ->
                lastStoredState = stored
                applyStoredState(stored)
                reloadPreview()
            }
        }
        refreshEnvironment()
    }

    fun selectWidgetId(appWidgetId: Int) {
        requestedWidgetId = appWidgetId
        _uiState.update { it.copy(selectedWidgetId = appWidgetId) }
        viewModelScope.launch { reloadPreview() }
    }

    fun refreshEnvironment(focusWidgetId: Int? = null) {
        if (focusWidgetId != null && focusWidgetId > 0) {
            requestedWidgetId = focusWidgetId
        }
        viewModelScope.launch {
            val realIds = repo.syncPlacedWidgetIds()
            val hasCal = repo.hasCalendarPermission()
            val hasContacts = repo.hasContactsPermission()
            val calendars = if (hasCal) repo.loadCalendars() else emptyList()
            val apps = CalendarIntents.queryInstalledCalendarApps(app)

            _uiState.update { current ->
                val targetId = resolveSelectedWidgetId(
                    placedIds = realIds,
                    preferred = requestedWidgetId ?: current.selectedWidgetId,
                )
                current.copy(
                    placedWidgetIds = realIds,
                    selectedWidgetId = targetId,
                    calendars = calendars,
                    installedCalendarApps = apps,
                    hasCalendarPermission = hasCal,
                    hasContactsPermission = hasContacts,
                )
            }
            reloadPreview()
        }
    }

    fun updateActiveWidget(transform: (WidgetConfig) -> WidgetConfig) {
        val targetId = _uiState.value.selectedWidgetId
        viewModelScope.launch {
            repo.updateWidgetConfigAndRefresh(targetId, transform)
        }
    }

    fun toggleCalendarForActiveWidget(calendarId: Long, enabled: Boolean) {
        updateActiveWidget { cfg ->
            val updatedExcluded = if (enabled) {
                cfg.excludedCalendarIds - calendarId
            } else {
                cfg.excludedCalendarIds + calendarId
            }
            cfg.copy(excludedCalendarIds = updatedExcluded)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repo.updateGlobalSettingsAndRefresh { it.copy(language = language) }
        }
    }

    fun setPreferredCalendarPackage(packageName: String) {
        viewModelScope.launch {
            repo.updateGlobalSettingsAndRefresh { it.copy(preferredCalendarPackage = packageName) }
        }
    }

    fun refreshAllWidgets() {
        viewModelScope.launch {
            val realIds = repo.syncPlacedWidgetIds()
            val hasCal = repo.hasCalendarPermission()
            val hasContacts = repo.hasContactsPermission()
            val calendars = if (hasCal) repo.loadCalendars() else emptyList()
            _uiState.update {
                it.copy(
                    placedWidgetIds = realIds,
                    calendars = calendars,
                    hasCalendarPermission = hasCal,
                    hasContactsPermission = hasContacts,
                )
            }
            repo.refreshAllWidgets()
            reloadPreview()
        }
    }

    private fun applyStoredState(stored: StoredState) {
        val placedIds = repo.getRealPlacedWidgetIds()
        _uiState.update { current ->
            val effectiveIds = if (placedIds.isNotEmpty()) placedIds else stored.widgetConfigs.keys.sorted()
            val targetId = resolveSelectedWidgetId(
                placedIds = effectiveIds,
                preferred = requestedWidgetId ?: current.selectedWidgetId,
            )
            current.copy(
                globalSettings = stored.globalSettings,
                defaultTemplate = stored.defaultTemplate,
                widgetConfigs = stored.widgetConfigs,
                placedWidgetIds = effectiveIds,
                selectedWidgetId = targetId,
            )
        }
    }

    private fun resolveSelectedWidgetId(placedIds: List<Int>, preferred: Int): Int {
        if (placedIds.isEmpty()) return WidgetConfig.DEFAULT_TEMPLATE_ID
        if (preferred in placedIds) return preferred
        return placedIds.first()
    }

    private suspend fun reloadPreview() {
        val state = _uiState.value
        val config = state.activeConfig
        val global = state.globalSettings
        val today = LocalDate.now()

        if (state.hasCalendarPermission) {
            val liveGrid = repo.loadMonthGrid(
                config = config,
                globalSettings = global,
                today = today,
            )
            _uiState.update {
                it.copy(previewGrid = liveGrid, isPreviewSampleData = false)
            }
        } else {
            val locale = LocaleHelper.resolveLocale(global.language)
            val displayedMonth = config.resolveDisplayedMonth(today)
            val sampleEvents = buildSampleEvents(displayedMonth)
            val sampleGrid = MonthGridBuilder.build(
                displayedMonth = displayedMonth,
                today = today,
                config = config,
                events = sampleEvents,
                locale = locale,
            )
            _uiState.update {
                it.copy(previewGrid = sampleGrid, isPreviewSampleData = true)
            }
        }
    }

    private fun buildSampleEvents(month: YearMonth): List<CalendarEventItem> {
        val yellow = 0xFFE6C84F.toInt()
        val blue = 0xFF4285F4.toInt()
        val green = 0xFF34A853.toInt()
        val maxDay = month.lengthOfMonth()

        fun ev(id: Long, date: LocalDate, color: Int, isBirthday: Boolean = false) = CalendarEventItem(
            id = id,
            calendarId = 1L,
            calendarName = "Sample",
            title = if (isBirthday) "Birthday" else "Event",
            description = "",
            location = "",
            startMillis = 0L,
            endMillis = 0L,
            startDate = date,
            endDateInclusive = date,
            allDay = true,
            color = color,
            isBirthday = isBirthday,
        )

        return listOf(
            ev(1L, month.atDay(2.coerceAtMost(maxDay)), yellow),
            ev(2L, month.atDay(11.coerceAtMost(maxDay)), yellow),
            ev(3L, month.atDay(16.coerceAtMost(maxDay)), yellow, isBirthday = true),
            ev(4L, month.atDay(16.coerceAtMost(maxDay)), blue, isBirthday = false),
            ev(5L, month.atDay(25.coerceAtMost(maxDay)), yellow),
            ev(6L, month.atDay(25.coerceAtMost(maxDay)), green),
            ev(7L, month.atDay(27.coerceAtMost(maxDay)), yellow, isBirthday = true),
            ev(8L, month.atDay(30.coerceAtMost(maxDay)), yellow),
            ev(9L, month.plusMonths(1).atDay(1), yellow),
        )
    }
}
