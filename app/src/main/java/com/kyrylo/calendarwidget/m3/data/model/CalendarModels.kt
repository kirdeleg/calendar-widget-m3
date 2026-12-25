package com.kyrylo.calendarwidget.m3.data.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    UKRAINIAN("uk"),
    ENGLISH("en"),
}

enum class WidgetThemeStyle {
    MONTH_CLASSIC_M3,
    M3_EXPRESSIVE,
    SURFACE_MINIMAL,
    TRANSLUCENT_GLASS,
    AMOLED_CONTRAST,
    TONAL_ACCENT,
}

enum class TodayMarkerShape {
    CIRCLE,
    SQUIRCLE,
    COOKIE,
}

enum class IndicatorStyle {
    DOTS,
    BARS,
}

enum class IndicatorColorMode {
    CALENDAR_COLORS,
    DYNAMIC_M3,
}

enum class FirstDayOfWeekOption {
    SYSTEM,
    MONDAY,
    SUNDAY,
    SATURDAY,
}

enum class DayTapAction {
    AGENDA_POPUP,
    OPEN_CALENDAR,
}

/**
 * Independent configuration for each placed widget instance (or template id = 0).
 */
data class WidgetConfig(
    val appWidgetId: Int = DEFAULT_TEMPLATE_ID,
    val customLabel: String = "",
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.MONTH_CLASSIC_M3,
    val todayMarkerShape: TodayMarkerShape = TodayMarkerShape.CIRCLE,
    val indicatorStyle: IndicatorStyle = IndicatorStyle.DOTS,
    val indicatorColorMode: IndicatorColorMode = IndicatorColorMode.CALENDAR_COLORS,
    val backgroundAlphaPercent: Int = 100,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.SYSTEM,
    val showWeekNumbers: Boolean = false,
    val highlightWeekends: Boolean = false,
    val showAdjacentMonthDays: Boolean = true,
    val showAdjacentMonthEvents: Boolean = true,
    val showBirthdayGiftIcon: Boolean = true,
    val showContactsBirthdays: Boolean = true,
    val showLunarCalendar: Boolean = false,
    val showAddButton: Boolean = true,
    val showMenuButton: Boolean = true,
    val dayTapAction: DayTapAction = DayTapAction.AGENDA_POPUP,
    val excludedCalendarIds: Set<Long> = emptySet(),
    /** ISO YearMonth string ("YYYY-MM") or null to automatically follow current month. */
    val displayedYearMonth: String? = null,
) {
    fun resolveDisplayedMonth(today: LocalDate = LocalDate.now()): YearMonth {
        val raw = displayedYearMonth ?: return YearMonth.from(today)
        return runCatching { YearMonth.parse(raw) }.getOrElse { YearMonth.from(today) }
    }

    fun isCalendarEnabled(calendarId: Long): Boolean = calendarId !in excludedCalendarIds

    fun effectiveAlpha(): Float {
        val pct = if (themeStyle == WidgetThemeStyle.TRANSLUCENT_GLASS && backgroundAlphaPercent == 100) {
            68
        } else {
            backgroundAlphaPercent.coerceIn(15, 100)
        }
        return pct / 100f
    }

    companion object {
        const val DEFAULT_TEMPLATE_ID = 0
    }
}

data class GlobalSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val preferredCalendarPackage: String = "",
)

data class CalendarSource(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val color: Int,
    val isPrimary: Boolean,
    val isBirthdayCalendar: Boolean,
)

data class CalendarEventItem(
    val id: Long,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val description: String,
    val location: String,
    val startMillis: Long,
    val endMillis: Long,
    val startDate: LocalDate,
    val endDateInclusive: LocalDate,
    val allDay: Boolean,
    val color: Int,
    val isBirthday: Boolean,
    val birthdayAge: Int? = null,
    val isFromContacts: Boolean = false,
    val contactLookupUri: String? = null,
)

data class DayIndicator(
    val color: Int,
    val isBirthday: Boolean,
)

data class DayCell(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isWeekend: Boolean,
    val hasBirthday: Boolean,
    val eventColors: List<Int>,
    val eventCount: Int,
    val lunarDayLabel: String? = null,
)

data class WeekRow(
    val weekNumber: Int,
    val days: List<DayCell>,
)

data class MonthGridData(
    val displayedMonth: YearMonth,
    val today: LocalDate,
    val weekdayOrder: List<DayOfWeek>,
    val weeks: List<WeekRow>,
    val eventsByDate: Map<LocalDate, List<CalendarEventItem>>,
) {
    val isShowingCurrentMonth: Boolean
        get() = displayedMonth == YearMonth.from(today)
}
