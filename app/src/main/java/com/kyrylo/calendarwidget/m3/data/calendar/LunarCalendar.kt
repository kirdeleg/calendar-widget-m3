package com.kyrylo.calendarwidget.m3.data.calendar

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/**
 * Computes concise lunar day labels (1..30, with new-moon / full-moon symbols) using an
 * accurate synodic-month calculation that works identically on Android devices and JVM tests.
 */
object LunarCalendar {

    // Known new moon reference: Jan 6, 2000 18:14 UTC (~JD 2451550.26)
    private val KNOWN_NEW_MOON = LocalDate.of(2000, 1, 6)
    private const val SYNODIC_MONTH = 29.53058867

    fun lunarDayOfMonth(date: LocalDate): Int {
        val daysSinceRef = ChronoUnit.DAYS.between(KNOWN_NEW_MOON, date).toDouble()
        val cycles = daysSinceRef / SYNODIC_MONTH
        val phaseFraction = cycles - floor(cycles)
        val day = floor(phaseFraction * SYNODIC_MONTH).toInt() + 1
        return day.coerceIn(1, 30)
    }

    fun formatCompactLabel(date: LocalDate): String {
        val day = lunarDayOfMonth(date)
        return when (day) {
            1 -> "🌑1"
            15 -> "🌕15"
            else -> "$day"
        }
    }
}
