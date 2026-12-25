package com.kyrylo.calendarwidget.m3.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kyrylo.calendarwidget.m3.data.model.AppLanguage
import com.kyrylo.calendarwidget.m3.data.model.DayTapAction
import com.kyrylo.calendarwidget.m3.data.model.FirstDayOfWeekOption
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.IndicatorColorMode
import com.kyrylo.calendarwidget.m3.data.model.IndicatorStyle
import com.kyrylo.calendarwidget.m3.data.model.TodayMarkerShape
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.data.model.WidgetThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.calendarPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calendar_widget_m3_prefs",
)

data class StoredState(
    val globalSettings: GlobalSettings = GlobalSettings(),
    val defaultTemplate: WidgetConfig = WidgetConfig(appWidgetId = WidgetConfig.DEFAULT_TEMPLATE_ID),
    val widgetConfigs: Map<Int, WidgetConfig> = emptyMap(),
)

/**
 * Manages global app settings (language, preferred calendar app) and completely independent
 * per-widget configurations keyed by [appWidgetId].
 */
class CalendarPreferencesStore(context: Context) {

    private val dataStore = context.applicationContext.calendarPreferencesDataStore

    private object GlobalKeys {
        val LANGUAGE = stringPreferencesKey("global_language")
        val PREFERRED_CALENDAR_PKG = stringPreferencesKey("global_preferred_calendar_pkg")
        val ACTIVE_WIDGET_IDS = stringSetPreferencesKey("active_widget_ids")
    }

    private fun prefix(id: Int) = "w_${id}_"
    private fun kCustomLabel(id: Int) = stringPreferencesKey("${prefix(id)}label")
    private fun kThemeStyle(id: Int) = stringPreferencesKey("${prefix(id)}theme")
    private fun kTodayShape(id: Int) = stringPreferencesKey("${prefix(id)}today_shape")
    private fun kIndicatorStyle(id: Int) = stringPreferencesKey("${prefix(id)}indicator_style")
    private fun kIndicatorColorMode(id: Int) = stringPreferencesKey("${prefix(id)}indicator_color_mode")
    private fun kBgAlpha(id: Int) = intPreferencesKey("${prefix(id)}bg_alpha")
    private fun kFirstDay(id: Int) = stringPreferencesKey("${prefix(id)}first_day")
    private fun kWeekNumbers(id: Int) = booleanPreferencesKey("${prefix(id)}week_numbers")
    private fun kHighlightWeekends(id: Int) = booleanPreferencesKey("${prefix(id)}highlight_weekends")
    private fun kShowAdjacentDays(id: Int) = booleanPreferencesKey("${prefix(id)}show_adjacent_days")
    private fun kShowAdjacentEvents(id: Int) = booleanPreferencesKey("${prefix(id)}show_adjacent_events")
    private fun kShowGiftIcon(id: Int) = booleanPreferencesKey("${prefix(id)}show_gift_icon")
    private fun kShowContactsBirthdays(id: Int) = booleanPreferencesKey("${prefix(id)}show_contacts_birthdays")
    private fun kShowLunar(id: Int) = booleanPreferencesKey("${prefix(id)}show_lunar")
    private fun kShowAddButton(id: Int) = booleanPreferencesKey("${prefix(id)}show_add_btn")
    private fun kShowMenuButton(id: Int) = booleanPreferencesKey("${prefix(id)}show_menu_btn")
    private fun kDayTapAction(id: Int) = stringPreferencesKey("${prefix(id)}day_tap_action")
    private fun kExcludedCalendars(id: Int) = stringSetPreferencesKey("${prefix(id)}excluded_cals")
    private fun kDisplayedMonth(id: Int) = stringPreferencesKey("${prefix(id)}displayed_month")

    val stateFlow: Flow<StoredState> = dataStore.data.map { prefs ->
        decodeState(prefs)
    }

    suspend fun getSnapshot(): StoredState = decodeState(dataStore.data.first())

    suspend fun getWidgetConfig(appWidgetId: Int): WidgetConfig {
        val prefs = dataStore.data.first()
        val hasOwnConfig = prefs.contains(kThemeStyle(appWidgetId))
        return if (hasOwnConfig) {
            decodeWidgetConfig(prefs, appWidgetId)
        } else {
            decodeWidgetConfig(prefs, WidgetConfig.DEFAULT_TEMPLATE_ID).copy(appWidgetId = appWidgetId)
        }
    }

    /**
     * Synchronizes our active widget IDs list with the real AppWidgetManager IDs.
     * Newly placed widgets inherit the current default template (id = 0) so they immediately have
     * their own independent configuration section.
     */
    suspend fun syncActiveWidgetIds(realWidgetIds: Set<Int>) {
        dataStore.edit { prefs ->
            val currentStored = (prefs[GlobalKeys.ACTIVE_WIDGET_IDS] ?: emptySet())
                .mapNotNull { it.toIntOrNull() }
                .toSet()

            val template = decodeWidgetConfig(prefs, WidgetConfig.DEFAULT_TEMPLATE_ID)

            // Seed newly discovered widgets from template if they don't yet have persisted keys
            realWidgetIds.forEach { id ->
                if (id > 0 && !prefs.contains(kThemeStyle(id))) {
                    writeWidgetConfig(prefs, template.copy(appWidgetId = id, customLabel = "", displayedYearMonth = null))
                }
            }

            // Clean up keys for widgets that were removed from the home screen
            val removed = currentStored - realWidgetIds
            removed.forEach { id ->
                if (id > 0) removeWidgetKeys(prefs, id)
            }

            prefs[GlobalKeys.ACTIVE_WIDGET_IDS] = realWidgetIds
                .filter { it > 0 }
                .map { it.toString() }
                .toSet()
        }
    }

    suspend fun registerWidgetIfNeeded(appWidgetId: Int) {
        if (appWidgetId <= 0) return
        dataStore.edit { prefs ->
            val existing = (prefs[GlobalKeys.ACTIVE_WIDGET_IDS] ?: emptySet()).toMutableSet()
            existing.add(appWidgetId.toString())
            prefs[GlobalKeys.ACTIVE_WIDGET_IDS] = existing

            if (!prefs.contains(kThemeStyle(appWidgetId))) {
                val template = decodeWidgetConfig(prefs, WidgetConfig.DEFAULT_TEMPLATE_ID)
                writeWidgetConfig(prefs, template.copy(appWidgetId = appWidgetId, customLabel = "", displayedYearMonth = null))
            }
        }
    }

    suspend fun removeWidgets(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { prefs ->
            val existing = (prefs[GlobalKeys.ACTIVE_WIDGET_IDS] ?: emptySet()).toMutableSet()
            appWidgetIds.forEach { id ->
                existing.remove(id.toString())
                if (id > 0) removeWidgetKeys(prefs, id)
            }
            prefs[GlobalKeys.ACTIVE_WIDGET_IDS] = existing
        }
    }

    suspend fun updateWidgetConfig(appWidgetId: Int, transform: (WidgetConfig) -> WidgetConfig) {
        dataStore.edit { prefs ->
            val current = if (appWidgetId > 0 && !prefs.contains(kThemeStyle(appWidgetId))) {
                decodeWidgetConfig(prefs, WidgetConfig.DEFAULT_TEMPLATE_ID).copy(appWidgetId = appWidgetId)
            } else {
                decodeWidgetConfig(prefs, appWidgetId)
            }
            val updated = transform(current).copy(appWidgetId = appWidgetId)
            writeWidgetConfig(prefs, updated)
            if (appWidgetId > 0) {
                val existing = (prefs[GlobalKeys.ACTIVE_WIDGET_IDS] ?: emptySet()).toMutableSet()
                existing.add(appWidgetId.toString())
                prefs[GlobalKeys.ACTIVE_WIDGET_IDS] = existing
            }
        }
    }

    suspend fun updateGlobalSettings(transform: (GlobalSettings) -> GlobalSettings) {
        dataStore.edit { prefs ->
            val current = decodeGlobal(prefs)
            val updated = transform(current)
            prefs[GlobalKeys.LANGUAGE] = updated.language.name
            prefs[GlobalKeys.PREFERRED_CALENDAR_PKG] = updated.preferredCalendarPackage
        }
    }

    private fun decodeState(prefs: Preferences): StoredState {
        val global = decodeGlobal(prefs)
        val template = decodeWidgetConfig(prefs, WidgetConfig.DEFAULT_TEMPLATE_ID)
        val ids = (prefs[GlobalKeys.ACTIVE_WIDGET_IDS] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .filter { it > 0 }
            .sorted()
        val configs = linkedMapOf<Int, WidgetConfig>()
        ids.forEach { id ->
            configs[id] = decodeWidgetConfig(prefs, id)
        }
        return StoredState(
            globalSettings = global,
            defaultTemplate = template,
            widgetConfigs = configs,
        )
    }

    private fun decodeGlobal(prefs: Preferences): GlobalSettings {
        val lang = prefs[GlobalKeys.LANGUAGE]?.let { raw ->
            enumValueOfOrNull<AppLanguage>(raw)
        } ?: AppLanguage.SYSTEM
        val pkg = prefs[GlobalKeys.PREFERRED_CALENDAR_PKG] ?: ""
        return GlobalSettings(
            language = lang,
            preferredCalendarPackage = pkg,
        )
    }

    private fun decodeWidgetConfig(prefs: Preferences, id: Int): WidgetConfig {
        val defaults = WidgetConfig(appWidgetId = id)
        return WidgetConfig(
            appWidgetId = id,
            customLabel = prefs[kCustomLabel(id)] ?: defaults.customLabel,
            themeStyle = prefs[kThemeStyle(id)]?.let { enumValueOfOrNull<WidgetThemeStyle>(it) } ?: defaults.themeStyle,
            todayMarkerShape = prefs[kTodayShape(id)]?.let { enumValueOfOrNull<TodayMarkerShape>(it) } ?: defaults.todayMarkerShape,
            indicatorStyle = prefs[kIndicatorStyle(id)]?.let { enumValueOfOrNull<IndicatorStyle>(it) } ?: defaults.indicatorStyle,
            indicatorColorMode = prefs[kIndicatorColorMode(id)]?.let { enumValueOfOrNull<IndicatorColorMode>(it) } ?: defaults.indicatorColorMode,
            backgroundAlphaPercent = prefs[kBgAlpha(id)] ?: defaults.backgroundAlphaPercent,
            firstDayOfWeek = prefs[kFirstDay(id)]?.let { enumValueOfOrNull<FirstDayOfWeekOption>(it) } ?: defaults.firstDayOfWeek,
            showWeekNumbers = prefs[kWeekNumbers(id)] ?: defaults.showWeekNumbers,
            highlightWeekends = prefs[kHighlightWeekends(id)] ?: defaults.highlightWeekends,
            showAdjacentMonthDays = prefs[kShowAdjacentDays(id)] ?: defaults.showAdjacentMonthDays,
            showAdjacentMonthEvents = prefs[kShowAdjacentEvents(id)] ?: defaults.showAdjacentMonthEvents,
            showBirthdayGiftIcon = prefs[kShowGiftIcon(id)] ?: defaults.showBirthdayGiftIcon,
            showContactsBirthdays = prefs[kShowContactsBirthdays(id)] ?: defaults.showContactsBirthdays,
            showLunarCalendar = prefs[kShowLunar(id)] ?: defaults.showLunarCalendar,
            showAddButton = prefs[kShowAddButton(id)] ?: defaults.showAddButton,
            showMenuButton = prefs[kShowMenuButton(id)] ?: defaults.showMenuButton,
            dayTapAction = prefs[kDayTapAction(id)]?.let { enumValueOfOrNull<DayTapAction>(it) } ?: defaults.dayTapAction,
            excludedCalendarIds = (prefs[kExcludedCalendars(id)] ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet(),
            displayedYearMonth = prefs[kDisplayedMonth(id)]?.takeIf { it.isNotBlank() },
        )
    }

    private fun writeWidgetConfig(prefs: MutablePreferences, config: WidgetConfig) {
        val id = config.appWidgetId
        prefs[kCustomLabel(id)] = config.customLabel
        prefs[kThemeStyle(id)] = config.themeStyle.name
        prefs[kTodayShape(id)] = config.todayMarkerShape.name
        prefs[kIndicatorStyle(id)] = config.indicatorStyle.name
        prefs[kIndicatorColorMode(id)] = config.indicatorColorMode.name
        prefs[kBgAlpha(id)] = config.backgroundAlphaPercent
        prefs[kFirstDay(id)] = config.firstDayOfWeek.name
        prefs[kWeekNumbers(id)] = config.showWeekNumbers
        prefs[kHighlightWeekends(id)] = config.highlightWeekends
        prefs[kShowAdjacentDays(id)] = config.showAdjacentMonthDays
        prefs[kShowAdjacentEvents(id)] = config.showAdjacentMonthEvents
        prefs[kShowGiftIcon(id)] = config.showBirthdayGiftIcon
        prefs[kShowContactsBirthdays(id)] = config.showContactsBirthdays
        prefs[kShowLunar(id)] = config.showLunarCalendar
        prefs[kShowAddButton(id)] = config.showAddButton
        prefs[kShowMenuButton(id)] = config.showMenuButton
        prefs[kDayTapAction(id)] = config.dayTapAction.name
        prefs[kExcludedCalendars(id)] = config.excludedCalendarIds.map { it.toString() }.toSet()
        if (config.displayedYearMonth.isNullOrBlank()) {
            prefs.remove(kDisplayedMonth(id))
        } else {
            prefs[kDisplayedMonth(id)] = config.displayedYearMonth
        }
    }

    private fun removeWidgetKeys(prefs: MutablePreferences, id: Int) {
        prefs.remove(kCustomLabel(id))
        prefs.remove(kThemeStyle(id))
        prefs.remove(kTodayShape(id))
        prefs.remove(kIndicatorStyle(id))
        prefs.remove(kIndicatorColorMode(id))
        prefs.remove(kBgAlpha(id))
        prefs.remove(kFirstDay(id))
        prefs.remove(kWeekNumbers(id))
        prefs.remove(kHighlightWeekends(id))
        prefs.remove(kShowAdjacentDays(id))
        prefs.remove(kShowAdjacentEvents(id))
        prefs.remove(kShowGiftIcon(id))
        prefs.remove(kShowContactsBirthdays(id))
        prefs.remove(kShowLunar(id))
        prefs.remove(kShowAddButton(id))
        prefs.remove(kShowMenuButton(id))
        prefs.remove(kDayTapAction(id))
        prefs.remove(kExcludedCalendars(id))
        prefs.remove(kDisplayedMonth(id))
    }

    private inline fun <reified T : Enum<T>> enumValueOfOrNull(name: String): T? =
        runCatching { enumValueOf<T>(name) }.getOrNull()
}
