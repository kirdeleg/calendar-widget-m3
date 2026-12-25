package com.kyrylo.calendarwidget.m3

import com.kyrylo.calendarwidget.m3.data.calendar.ContactsBirthdayReader
import com.kyrylo.calendarwidget.m3.data.calendar.LunarCalendar
import com.kyrylo.calendarwidget.m3.data.calendar.MonthGridBuilder
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.FirstDayOfWeekOption
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.YearMonth
import java.util.Locale

class MonthGridBuilderTest {

    @Test
    fun `december 2026 starts on november 30 when monday is first day`() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 21)
        val config = WidgetConfig(firstDayOfWeek = FirstDayOfWeekOption.MONDAY)

        val grid = MonthGridBuilder.build(
            displayedMonth = month,
            today = today,
            config = config,
            events = emptyList(),
            locale = Locale.forLanguageTag("uk"),
        )

        assertEquals(6, grid.weeks.size)
        assertEquals(DayOfWeek.MONDAY, grid.weekdayOrder.first())
        assertEquals(LocalDate.of(2026, 11, 30), grid.weeks.first().days.first().date)
        assertFalse(grid.weeks.first().days.first().isCurrentMonth)
        assertEquals(LocalDate.of(2027, 1, 10), grid.weeks.last().days.last().date)

        val todayCell = grid.weeks.flatMap { it.days }.single { it.isToday }
        assertEquals(today, todayCell.date)
    }

    @Test
    fun `adjacent month days show events when enabled and hide when disabled`() {
        val month = YearMonth.of(2026, 12)
        val jan1Event = sampleEvent(
            id = 1L,
            date = LocalDate.of(2027, 1, 1),
            color = 0xFFE6C84F.toInt(),
            isBirthday = false,
        )

        val withAdj = MonthGridBuilder.build(
            displayedMonth = month,
            today = LocalDate.of(2026, 12, 21),
            config = WidgetConfig(
                firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
                showAdjacentMonthDays = true,
                showAdjacentMonthEvents = true,
            ),
            events = listOf(jan1Event),
            locale = Locale.ENGLISH,
        )
        val jan1CellShown = withAdj.weeks.flatMap { it.days }.single { it.date == LocalDate.of(2027, 1, 1) }
        assertEquals(listOf(0xFFE6C84F.toInt()), jan1CellShown.eventColors)

        val withoutAdj = MonthGridBuilder.build(
            displayedMonth = month,
            today = LocalDate.of(2026, 12, 21),
            config = WidgetConfig(
                firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
                showAdjacentMonthDays = true,
                showAdjacentMonthEvents = false,
            ),
            events = listOf(jan1Event),
            locale = Locale.ENGLISH,
        )
        val jan1CellHidden = withoutAdj.weeks.flatMap { it.days }.single { it.date == LocalDate.of(2027, 1, 1) }
        assertTrue(jan1CellHidden.eventColors.isEmpty())
    }

    @Test
    fun `birthday day shows gift icon and keeps regular event dot separate`() {
        val month = YearMonth.of(2026, 12)
        val dec16 = LocalDate.of(2026, 12, 16)
        val dec27 = LocalDate.of(2026, 12, 27)
        val events = listOf(
            sampleEvent(1L, dec16, 0xFFE6C84F.toInt(), isBirthday = true),
            sampleEvent(2L, dec16, 0xFF4285F4.toInt(), isBirthday = false),
            sampleEvent(3L, dec27, 0xFFE6C84F.toInt(), isBirthday = true),
        )

        val grid = MonthGridBuilder.build(
            displayedMonth = month,
            today = LocalDate.of(2026, 12, 21),
            config = WidgetConfig(showBirthdayGiftIcon = true),
            events = events,
            locale = Locale.ENGLISH,
        )

        val cell16 = grid.weeks.flatMap { it.days }.single { it.date == dec16 }
        assertTrue(cell16.hasBirthday)
        assertEquals(listOf(0xFF4285F4.toInt()), cell16.eventColors)

        val cell27 = grid.weeks.flatMap { it.days }.single { it.date == dec27 }
        assertTrue(cell27.hasBirthday)
        assertTrue(cell27.eventColors.isEmpty())
    }

    @Test
    fun `birthday string parser handles iso and yearless formats`() {
        val full = ContactsBirthdayReader.parseBirthdayString("1994-05-18")
        assertNotNull(full)
        assertEquals(MonthDay.of(5, 18), full!!.monthDay)
        assertEquals(1994, full.birthYear)

        val yearless = ContactsBirthdayReader.parseBirthdayString("--12-27")
        assertNotNull(yearless)
        assertEquals(MonthDay.of(12, 27), yearless!!.monthDay)
        assertNull(yearless.birthYear)

        val compact = ContactsBirthdayReader.parseBirthdayString("19881103")
        assertNotNull(compact)
        assertEquals(MonthDay.of(11, 3), compact!!.monthDay)
        assertEquals(1988, compact.birthYear)
    }

    @Test
    fun `lunar day stays within 1 to 30`() {
        for (day in 1..31) {
            val lunar = LunarCalendar.lunarDayOfMonth(LocalDate.of(2026, 12, day))
            assertTrue(lunar in 1..30)
        }
    }

    private fun sampleEvent(
        id: Long,
        date: LocalDate,
        color: Int,
        isBirthday: Boolean,
    ) = CalendarEventItem(
        id = id,
        calendarId = 1L,
        calendarName = "Main",
        title = if (isBirthday) "Birthday" else "Meeting",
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
}
