package com.kyrylo.calendarwidget.m3.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.model.DayCell
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.MonthGridData
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.widget.CalendarWidgetPaletteResolver
import com.kyrylo.calendarwidget.m3.widget.CalendarWidgetRenderer
import com.kyrylo.calendarwidget.m3.widget.WidgetPalette
import java.time.DayOfWeek
import java.util.Locale

/**
 * 1:1 Compose preview frame matching both battery_widget_m3's preview aesthetic and
 * the exact Pixel Launcher 4×3 Calendar widget proportions (~368dp tall).
 */
@Composable
fun WidgetLivePreview4x3(
    badgeLabel: String,
    subtitle: String,
    config: WidgetConfig,
    global: GlobalSettings,
    grid: MonthGridData,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val locale = remember(global.language) { LocaleHelper.resolveLocale(global.language) }
    val palette = remember(config, context.resources.configuration.uiMode) {
        CalendarWidgetPaletteResolver.resolve(context, config)
    }

    val headerHeightDp = if (palette.hasDistinctHeaderBand) 66f else 60f
    val topGridPad = when {
        palette.overlappingFab && config.showAddButton -> 30.dp
        palette.hasDistinctHeaderBand -> 16.dp
        else -> 8.dp
    }

    val monthTitle = remember(grid.displayedMonth, grid.today, locale) {
        LocaleHelper.formatMonthHeader(grid.displayedMonth, grid.today, locale)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer,
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(cs.surfaceContainerHighest)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(368.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(palette.bodyBg)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PreviewHeader(
                        monthTitle = monthTitle,
                        isNonCurrentMonth = !grid.isShowingCurrentMonth,
                        headerHeightDp = headerHeightDp,
                        config = config,
                        palette = palette,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(start = 20.dp, end = 20.dp, top = topGridPad, bottom = 14.dp),
                    ) {
                        PreviewWeekdayRow(
                            grid = grid,
                            config = config,
                            palette = palette,
                            locale = locale,
                        )

                        Spacer(Modifier.height(8.dp))

                        grid.weeks.forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (config.showWeekNumbers) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = week.weekNumber.toString(),
                                            color = Color(palette.weekNumberText),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                                week.days.forEach { cell ->
                                    PreviewDayCell(
                                        cell = cell,
                                        config = config,
                                        palette = palette,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Iconic overlapping '+' FAB (54dp) straddling header/body edge
                if (config.showAddButton && palette.overlappingFab) {
                    val fabSize = 54f
                    val topOffset = (headerHeightDp - fabSize * 0.50f).dp
                    val fabBitmap = remember(palette) {
                        CalendarWidgetRenderer.renderAddFab(
                            context = context,
                            sizeDp = fabSize,
                            bgColor = palette.fabBg,
                            iconColor = palette.fabIcon,
                            circular = true,
                            withShadow = true,
                        ).asImageBitmap()
                    }
                    Image(
                        bitmap = fabBitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = topOffset, end = 18.dp)
                            .size(fabSize.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewHeader(
    monthTitle: String,
    isNonCurrentMonth: Boolean,
    headerHeightDp: Float,
    config: WidgetConfig,
    palette: WidgetPalette,
) {
    val context = LocalContext.current
    val menuSize = if (palette.menuButtonBg != null) 38f else 28f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeightDp.dp)
            .let { base ->
                if (palette.hasDistinctHeaderBand) base.background(Color(palette.headerBg)) else base
            }
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = if (palette.hasDistinctHeaderBand) 4.dp else 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (config.showMenuButton) {
            val menuBitmap = remember(palette, menuSize) {
                CalendarWidgetRenderer.renderMenuButton(
                    context = context,
                    sizeDp = menuSize,
                    iconColor = palette.headerIcon,
                    containerColor = palette.menuButtonBg,
                ).asImageBitmap()
            }
            Image(
                bitmap = menuBitmap,
                contentDescription = null,
                modifier = Modifier.size(menuSize.dp),
            )
            Spacer(Modifier.width(if (palette.menuButtonBg != null) 14.dp else 18.dp))
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = monthTitle,
                color = Color(palette.headerTitle),
                fontSize = 22.sp,
                fontWeight = if (palette.overlappingFab) FontWeight.Normal else FontWeight.Medium,
                maxLines = 1,
            )
            if (isNonCurrentMonth) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "•",
                    color = Color(palette.todayBg),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (config.showAddButton && !palette.overlappingFab) {
            val fabBitmap = remember(palette) {
                CalendarWidgetRenderer.renderAddFab(
                    context = context,
                    sizeDp = 42f,
                    bgColor = palette.fabBg,
                    iconColor = palette.fabIcon,
                    circular = false,
                    withShadow = false,
                ).asImageBitmap()
            }
            Image(
                bitmap = fabBitmap,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
            )
        } else if (config.showAddButton && palette.overlappingFab) {
            Spacer(Modifier.width(56.dp))
        }
    }
}

@Composable
private fun PreviewWeekdayRow(
    grid: MonthGridData,
    config: WidgetConfig,
    palette: WidgetPalette,
    locale: Locale,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (config.showWeekNumbers) {
            Spacer(Modifier.width(22.dp))
        }
        grid.weekdayOrder.forEach { dayOfWeek ->
            val isWeekend = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
            val color = if (config.highlightWeekends && isWeekend) palette.weekendText else palette.weekdayText
            Text(
                text = LocaleHelper.formatWeekdayShort(dayOfWeek, locale),
                color = Color(color),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PreviewDayCell(
    cell: DayCell,
    config: WidgetConfig,
    palette: WidgetPalette,
    modifier: Modifier,
) {
    if (!cell.isCurrentMonth && !config.showAdjacentMonthDays) {
        Spacer(modifier = modifier)
        return
    }
    val context = LocalContext.current
    val numberColor = when {
        cell.isToday -> palette.todayText
        !cell.isCurrentMonth -> palette.adjacentDayText
        config.highlightWeekends && cell.isWeekend -> palette.weekendText
        else -> palette.dayText
    }
    val hasSubContent = cell.hasBirthday || cell.eventColors.isNotEmpty() || cell.lunarDayLabel != null
    val todaySizeDp = if (hasSubContent) 42f else 38f
    val todayOffsetDp = if (hasSubContent) 0f else -4.5f
    val todayBitmap = if (cell.isToday) {
        remember(config.todayMarkerShape, palette.todayBg, todaySizeDp, todayOffsetDp) {
            CalendarWidgetRenderer.renderTodayBadge(
                context = context,
                sizeDp = todaySizeDp,
                shape = config.todayMarkerShape,
                fillColor = palette.todayBg,
                canvasHeightDp = 43f,
                centerYOffsetDp = todayOffsetDp,
            ).asImageBitmap()
        }
    } else {
        null
    }
    val indicatorBitmap = remember(
        cell.hasBirthday,
        cell.eventColors,
        config.indicatorStyle,
        config.indicatorColorMode,
        palette,
        cell.isCurrentMonth,
        cell.isToday,
    ) {
        CalendarWidgetRenderer.renderDayIndicators(
            context = context,
            hasBirthday = cell.hasBirthday,
            eventColors = cell.eventColors,
            indicatorStyle = config.indicatorStyle,
            colorMode = config.indicatorColorMode,
            palette = palette,
            dimmed = !cell.isCurrentMonth,
            isToday = cell.isToday,
        )?.asImageBitmap()
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (todayBitmap != null) {
            Image(
                bitmap = todayBitmap,
                contentDescription = null,
                modifier = Modifier
                    .width(todaySizeDp.dp)
                    .height(43.dp),
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cell.date.dayOfMonth.toString(),
                    color = Color(numberColor),
                    fontSize = 16.sp,
                    fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
            }

            if (indicatorBitmap != null) {
                Image(
                    bitmap = indicatorBitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .width(34.dp)
                        .height(9.dp),
                    contentScale = ContentScale.Fit,
                )
            } else if (cell.lunarDayLabel != null) {
                Text(
                    text = cell.lunarDayLabel,
                    color = Color(if (cell.isToday) palette.todayText else palette.adjacentDayText),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    maxLines = 1,
                )
            } else {
                Spacer(Modifier.height(9.dp))
            }
        }
    }
}
