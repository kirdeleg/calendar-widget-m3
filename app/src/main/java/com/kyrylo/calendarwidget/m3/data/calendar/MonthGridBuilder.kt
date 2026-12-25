package com.kyrylo.calendarwidget.m3.data.calendar

import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.DayCell
import com.kyrylo.calendarwidget.m3.data.model.FirstDayOfWeekOption
import com.kyrylo.calendarwidget.m3.data.model.MonthGridData
import com.kyrylo.calendarwidget.m3.data.model.WeekRow
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale

object MonthGridBuilder {

    const val GRID_ROWS = 6
    const val GRID_COLS = 7
    const val TOTAL_CELLS = GRID_ROWS * GRID_COLS

    fun resolveFirstDayOfWeek(option: FirstDayOfWeekOption, locale: Locale): DayOfWeek {
        return when (option) {
            FirstDayOfWeekOption.MONDAY -> DayOfWeek.MONDAY
            FirstDayOfWeekOption.SUNDAY -> DayOfWeek.SUNDAY
            FirstDayOfWeekOption.SATURDAY -> DayOfWeek.SATURDAY
            FirstDayOfWeekOption.SYSTEM -> {
                if (locale.language.equals("uk", ignoreCase = true)) {
                    DayOfWeek.MONDAY
                } else {
                    WeekFields.of(locale).firstDayOfWeek
                }
            }
        }
    }

    fun buildWeekdayOrder(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
        return List(GRID_COLS) { offset -> firstDayOfWeek.plus(offset.toLong()) }
    }

    /**
     * Returns the exact inclusive date range (42 days) covered by the 6×7 grid for [month].
     */
    fun gridDateRange(month: YearMonth, firstDayOfWeek: DayOfWeek): Pair<LocalDate, LocalDate> {
        val firstOfMonth = month.atDay(1)
        val leadingDays = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val start = firstOfMonth.minusDays(leadingDays.toLong())
        val end = start.plusDays((TOTAL_CELLS - 1).toLong())
        return start to end
    }

    fun build(
        displayedMonth: YearMonth,
        today: LocalDate,
        config: WidgetConfig,
        events: List<CalendarEventItem>,
        locale: Locale,
    ): MonthGridData {
        val firstDay = resolveFirstDayOfWeek(config.firstDayOfWeek, locale)
        val weekdayOrder = buildWeekdayOrder(firstDay)
        val (gridStart, gridEnd) = gridDateRange(displayedMonth, firstDay)

        val eventsByDate = linkedMapOf<LocalDate, MutableList<CalendarEventItem>>()
        for (event in events) {
            val clampedStart = maxOf(event.startDate, gridStart)
            val clampedEnd = minOf(event.endDateInclusive, gridEnd)
            if (clampedEnd.isBefore(clampedStart)) continue
            var cursor = clampedStart
            while (!cursor.isAfter(clampedEnd)) {
                eventsByDate.getOrPut(cursor) { mutableListOf() }.add(event)
                cursor = cursor.plusDays(1)
            }
        }

        // Sort each day's events: birthdays first, then all-day, then chronological
        eventsByDate.values.forEach { dayList ->
            dayList.sortWith(
                compareByDescending<CalendarEventItem> { it.isBirthday }
                    .thenByDescending { it.allDay }
                    .thenBy { it.startMillis }
                    .thenBy { it.title.lowercase(locale) }
            )
        }

        val weekFields = WeekFields.of(firstDay, 4)
        val weeks = List(GRID_ROWS) { row ->
            val rowStart = gridStart.plusDays((row * GRID_COLS).toLong())
            val weekNumber = rowStart.get(weekFields.weekOfWeekBasedYear())
            val cells = List(GRID_COLS) { col ->
                val date = rowStart.plusDays(col.toLong())
                val isCurrentMonth = YearMonth.from(date) == displayedMonth
                val showEventsForCell = isCurrentMonth || (config.showAdjacentMonthDays && config.showAdjacentMonthEvents)
                val dayEvents = if (showEventsForCell) eventsByDate[date].orEmpty() else emptyList()

                val hasBirthday = dayEvents.any { it.isBirthday }
                val regularColors = buildIndicatorColors(
                    dayEvents = dayEvents,
                    separateBirthdayIcon = config.showBirthdayGiftIcon,
                )

                DayCell(
                    date = date,
                    isCurrentMonth = isCurrentMonth,
                    isToday = date == today,
                    isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY,
                    hasBirthday = hasBirthday && config.showBirthdayGiftIcon,
                    eventColors = regularColors,
                    eventCount = dayEvents.size,
                    lunarDayLabel = if (config.showLunarCalendar && (isCurrentMonth || config.showAdjacentMonthDays)) {
                        LunarCalendar.formatCompactLabel(date)
                    } else {
                        null
                    },
                )
            }
            WeekRow(weekNumber = weekNumber, days = cells)
        }

        return MonthGridData(
            displayedMonth = displayedMonth,
            today = today,
            weekdayOrder = weekdayOrder,
            weeks = weeks,
            eventsByDate = eventsByDate,
        )
    }

    private fun buildIndicatorColors(
        dayEvents: List<CalendarEventItem>,
        separateBirthdayIcon: Boolean,
    ): List<Int> {
        if (dayEvents.isEmpty()) return emptyList()
        val filtered = if (separateBirthdayIcon) {
            dayEvents.filterNot { it.isBirthday }
        } else {
            dayEvents
        }
        if (filtered.isEmpty()) return emptyList()

        // Preserve distinct calendar colors first, up to 4 indicators (like Month widget)
        val distinct = linkedSetOf<Int>()
        for (item in filtered) {
            distinct.add(item.color)
            if (distinct.size >= 4) break
        }
        return distinct.toList()
    }
}
