package com.kyrylo.calendarwidget.m3.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.data.model.WidgetThemeStyle

data class WidgetPalette(
    val bodyBg: Int,
    val headerBg: Int,
    val hasDistinctHeaderBand: Boolean,
    val overlappingFab: Boolean,
    val headerTitle: Int,
    val headerIcon: Int,
    val menuButtonBg: Int?,
    val weekdayText: Int,
    val weekendText: Int,
    val dayText: Int,
    val adjacentDayText: Int,
    val weekNumberText: Int,
    val todayBg: Int,
    val todayText: Int,
    val fabBg: Int,
    val fabIcon: Int,
    val giftColor: Int,
    val dynamicDotColors: List<Int>,
    val borderColor: Int?,
)

object CalendarWidgetPaletteResolver {

    fun isNightMode(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun resolve(context: Context, config: WidgetConfig): WidgetPalette {
        val dark = isNightMode(context)
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val alpha = config.effectiveAlpha()

        val surface = scheme.surface.toArgb()
        val surfaceContainerLowest = scheme.surfaceContainerLowest.toArgb()
        val surfaceContainerLow = scheme.surfaceContainerLow.toArgb()
        val surfaceContainer = scheme.surfaceContainer.toArgb()
        val surfaceContainerHigh = scheme.surfaceContainerHigh.toArgb()
        val surfaceContainerHighest = scheme.surfaceContainerHighest.toArgb()
        val primary = scheme.primary.toArgb()
        val onPrimary = scheme.onPrimary.toArgb()
        val primaryContainer = scheme.primaryContainer.toArgb()
        val onPrimaryContainer = scheme.onPrimaryContainer.toArgb()
        val secondary = scheme.secondary.toArgb()
        val secondaryContainer = scheme.secondaryContainer.toArgb()
        val onSecondaryContainer = scheme.onSecondaryContainer.toArgb()
        val tertiary = scheme.tertiary.toArgb()
        val onTertiary = scheme.onTertiary.toArgb()
        val tertiaryContainer = scheme.tertiaryContainer.toArgb()
        val onSurface = scheme.onSurface.toArgb()
        val onSurfaceVariant = scheme.onSurfaceVariant.toArgb()
        val outlineVariant = scheme.outlineVariant.toArgb()

        val dynamicDots = listOf(primary, tertiary, secondary, onPrimaryContainer)

        return when (config.themeStyle) {
            // Faithful rebirth of Month: Calendar Widget in pure M3 Dynamic Color:
            // deep calm surface body, soft slate-tinted header band, crisp overlapping '+' FAB.
            WidgetThemeStyle.MONTH_CLASSIC_M3 -> {
                val baseBody = if (dark) surfaceContainerLow else surfaceContainerLowest
                val baseHeader = if (dark) {
                    ColorUtils.blendARGB(surfaceContainerHighest, secondaryContainer, 0.28f)
                } else {
                    ColorUtils.blendARGB(surfaceContainerHigh, primaryContainer, 0.36f)
                }
                WidgetPalette(
                    bodyBg = applyAlpha(baseBody, alpha),
                    headerBg = applyAlpha(baseHeader, alpha),
                    hasDistinctHeaderBand = true,
                    overlappingFab = true,
                    headerTitle = onSurface,
                    headerIcon = onSurface,
                    menuButtonBg = null,
                    weekdayText = ColorUtils.setAlphaComponent(onSurfaceVariant, 225),
                    weekendText = primary,
                    dayText = onSurface,
                    adjacentDayText = ColorUtils.setAlphaComponent(onSurfaceVariant, 105),
                    weekNumberText = ColorUtils.setAlphaComponent(onSurfaceVariant, 140),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = tertiary,
                    fabIcon = onTertiary,
                    giftColor = primary,
                    dynamicDotColors = dynamicDots,
                    borderColor = null,
                )
            }

            // Pure M3 Expressive — seamlessly matches battery_widget_m3 sitting right below it
            WidgetThemeStyle.M3_EXPRESSIVE -> {
                val baseBody = if (dark) surfaceContainer else surfaceContainerLow
                WidgetPalette(
                    bodyBg = applyAlpha(baseBody, alpha),
                    headerBg = applyAlpha(baseBody, alpha),
                    hasDistinctHeaderBand = false,
                    overlappingFab = false,
                    headerTitle = onSurface,
                    headerIcon = onSecondaryContainer,
                    menuButtonBg = secondaryContainer,
                    weekdayText = onSurfaceVariant,
                    weekendText = tertiary,
                    dayText = onSurface,
                    adjacentDayText = ColorUtils.setAlphaComponent(onSurfaceVariant, 105),
                    weekNumberText = ColorUtils.setAlphaComponent(onSurfaceVariant, 145),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = primaryContainer,
                    fabIcon = onPrimaryContainer,
                    giftColor = tertiary,
                    dynamicDotColors = dynamicDots,
                    borderColor = null,
                )
            }

            WidgetThemeStyle.SURFACE_MINIMAL -> {
                WidgetPalette(
                    bodyBg = applyAlpha(surface, alpha),
                    headerBg = applyAlpha(surface, alpha),
                    hasDistinctHeaderBand = false,
                    overlappingFab = false,
                    headerTitle = onSurface,
                    headerIcon = onSurfaceVariant,
                    menuButtonBg = null,
                    weekdayText = onSurfaceVariant,
                    weekendText = primary,
                    dayText = onSurface,
                    adjacentDayText = ColorUtils.setAlphaComponent(onSurfaceVariant, 95),
                    weekNumberText = ColorUtils.setAlphaComponent(onSurfaceVariant, 140),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = secondaryContainer,
                    fabIcon = onSecondaryContainer,
                    giftColor = primary,
                    dynamicDotColors = dynamicDots,
                    borderColor = ColorUtils.setAlphaComponent(outlineVariant, 90),
                )
            }

            WidgetThemeStyle.TRANSLUCENT_GLASS -> {
                val glassBase = if (dark) surfaceContainerLow else surface
                val glassHeader = if (dark) surfaceContainerHigh else surfaceContainerLow
                WidgetPalette(
                    bodyBg = applyAlpha(glassBase, alpha),
                    headerBg = applyAlpha(glassHeader, (alpha + 0.08f).coerceAtMost(0.92f)),
                    hasDistinctHeaderBand = true,
                    overlappingFab = false,
                    headerTitle = onSurface,
                    headerIcon = onSurface,
                    menuButtonBg = null,
                    weekdayText = ColorUtils.setAlphaComponent(onSurface, 205),
                    weekendText = primary,
                    dayText = onSurface,
                    adjacentDayText = ColorUtils.setAlphaComponent(onSurface, 105),
                    weekNumberText = ColorUtils.setAlphaComponent(onSurface, 140),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = primaryContainer,
                    fabIcon = onPrimaryContainer,
                    giftColor = tertiary,
                    dynamicDotColors = dynamicDots,
                    borderColor = ColorUtils.setAlphaComponent(onSurface, 40),
                )
            }

            WidgetThemeStyle.AMOLED_CONTRAST -> {
                val pureBg = if (dark) Color.BLACK else Color.WHITE
                val pureHeader = if (dark) Color.rgb(20, 20, 23) else Color.rgb(243, 244, 247)
                val pureFg = if (dark) Color.WHITE else Color.rgb(17, 17, 19)
                val muted = if (dark) Color.rgb(155, 155, 162) else Color.rgb(100, 102, 110)
                WidgetPalette(
                    bodyBg = applyAlpha(pureBg, alpha),
                    headerBg = applyAlpha(pureHeader, alpha),
                    hasDistinctHeaderBand = true,
                    overlappingFab = true,
                    headerTitle = pureFg,
                    headerIcon = pureFg,
                    menuButtonBg = null,
                    weekdayText = muted,
                    weekendText = primary,
                    dayText = pureFg,
                    adjacentDayText = ColorUtils.setAlphaComponent(muted, 110),
                    weekNumberText = ColorUtils.setAlphaComponent(muted, 145),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = primary,
                    fabIcon = onPrimary,
                    giftColor = tertiary,
                    dynamicDotColors = dynamicDots,
                    borderColor = ColorUtils.setAlphaComponent(outlineVariant, 70),
                )
            }

            WidgetThemeStyle.TONAL_ACCENT -> {
                val tonalBody = ColorUtils.blendARGB(surfaceContainer, primaryContainer, if (dark) 0.28f else 0.36f)
                val tonalHeader = ColorUtils.blendARGB(primaryContainer, tertiaryContainer, 0.22f)
                WidgetPalette(
                    bodyBg = applyAlpha(tonalBody, alpha),
                    headerBg = applyAlpha(tonalHeader, alpha),
                    hasDistinctHeaderBand = true,
                    overlappingFab = false,
                    headerTitle = onPrimaryContainer,
                    headerIcon = onPrimaryContainer,
                    menuButtonBg = null,
                    weekdayText = onSurfaceVariant,
                    weekendText = primary,
                    dayText = onSurface,
                    adjacentDayText = ColorUtils.setAlphaComponent(onSurfaceVariant, 105),
                    weekNumberText = ColorUtils.setAlphaComponent(onSurfaceVariant, 145),
                    todayBg = primary,
                    todayText = onPrimary,
                    fabBg = primary,
                    fabIcon = onPrimary,
                    giftColor = tertiary,
                    dynamicDotColors = dynamicDots,
                    borderColor = null,
                )
            }
        }
    }

    private fun applyAlpha(argb: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0.15f, 1f) * 255f).toInt().coerceIn(0, 255)
        return ColorUtils.setAlphaComponent(argb, a)
    }
}
