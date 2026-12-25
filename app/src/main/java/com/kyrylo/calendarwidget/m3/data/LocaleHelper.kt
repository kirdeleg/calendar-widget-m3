package com.kyrylo.calendarwidget.m3.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.kyrylo.calendarwidget.m3.data.model.AppLanguage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object LocaleHelper {

    fun resolveLocale(language: AppLanguage): Locale {
        return when (language) {
            AppLanguage.SYSTEM -> Locale.getDefault()
            AppLanguage.UKRAINIAN -> Locale.forLanguageTag("uk")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
    }

    /**
     * Wraps a Context with the selected app language so both Glance widgets and Compose UI
     * resolve string resources and date formatting consistently in EN or UK.
     */
    fun localizedContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val locale = resolveLocale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    /**
     * Applies per-app system locale on Android 13+ (API 33+) when supported.
     */
    fun applySystemAppLocale(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                val list = when (language) {
                    AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
                    AppLanguage.UKRAINIAN -> LocaleList.forLanguageTags("uk")
                    AppLanguage.ENGLISH -> LocaleList.forLanguageTags("en")
                }
                lm?.applicationLocales = list
            }
        }
    }

    /**
     * Formats month title cleanly in nominative case (e.g., "Грудень" / "December",
     * or "Січень 2027" when viewing a year other than [today]'s year).
     */
    fun formatMonthHeader(
        month: YearMonth,
        today: LocalDate,
        locale: Locale,
    ): String {
        val monthName = month.month
            .getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
        return if (month.year == today.year) {
            monthName
        } else {
            "$monthName ${month.year}"
        }
    }

    /**
     * Formats concise 2-letter uppercase weekday label ("ПН", "ВТ"... / "MO", "TU"...).
     */
    fun formatWeekdayShort(dayOfWeek: DayOfWeek, locale: Locale): String {
        val isUk = locale.language.equals("uk", ignoreCase = true)
        if (isUk) {
            return when (dayOfWeek) {
                DayOfWeek.MONDAY -> "ПН"
                DayOfWeek.TUESDAY -> "ВТ"
                DayOfWeek.WEDNESDAY -> "СР"
                DayOfWeek.THURSDAY -> "ЧТ"
                DayOfWeek.FRIDAY -> "ПТ"
                DayOfWeek.SATURDAY -> "СБ"
                DayOfWeek.SUNDAY -> "НД"
            }
        }
        return when (dayOfWeek) {
            DayOfWeek.MONDAY -> "MO"
            DayOfWeek.TUESDAY -> "TU"
            DayOfWeek.WEDNESDAY -> "WE"
            DayOfWeek.THURSDAY -> "TH"
            DayOfWeek.FRIDAY -> "FR"
            DayOfWeek.SATURDAY -> "SA"
            DayOfWeek.SUNDAY -> "SU"
        }
    }

    fun formatMonthShortName(monthNumber: Int, locale: Locale): String {
        val ym = YearMonth.of(2026, monthNumber)
        return ym.month
            .getDisplayName(TextStyle.SHORT_STANDALONE, locale)
            .trimEnd('.')
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
    }

    fun formatFullDateHeader(date: LocalDate, locale: Locale): String {
        val pattern = if (locale.language.equals("uk", ignoreCase = true)) {
            "EEEE, d MMMM yyyy"
        } else {
            "EEEE, MMMM d, yyyy"
        }
        val formatted = date.format(DateTimeFormatter.ofPattern(pattern, locale))
        return formatted.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
    }
}
