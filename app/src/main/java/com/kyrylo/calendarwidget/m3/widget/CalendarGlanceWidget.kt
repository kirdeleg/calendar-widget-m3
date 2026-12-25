package com.kyrylo.calendarwidget.m3.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kyrylo.calendarwidget.m3.CalendarWidgetApp
import com.kyrylo.calendarwidget.m3.MainActivity
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.CalendarIntents
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.model.DayCell
import com.kyrylo.calendarwidget.m3.data.model.DayTapAction
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.MonthGridData
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.popup.DayAgendaPopupActivity
import com.kyrylo.calendarwidget.m3.popup.MonthPickerPopupActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

private val PARAM_WIDGET_ID = ActionParameters.Key<Int>("widget_id")
private val PARAM_EPOCH_DAY = ActionParameters.Key<Long>("epoch_day")

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarGlanceWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            -> {
                val app = context.applicationContext as? CalendarWidgetApp ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.repository.refreshAllWidgets()
                        CalendarSyncWorker.scheduleAll(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext as? CalendarWidgetApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.preferencesStore.removeWidgets(appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        CalendarSyncWorker.scheduleAll(context.applicationContext)
    }
}

class OpenWidgetSettingsAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val widgetId = parameters[PARAM_WIDGET_ID]
            ?: runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrDefault(0)
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }
}

class OpenMonthPickerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val widgetId = parameters[PARAM_WIDGET_ID]
            ?: runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrDefault(0)
        val intent = Intent(context, MonthPickerPopupActivity::class.java).apply {
            putExtra(CalendarIntents.EXTRA_WIDGET_ID, widgetId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        context.startActivity(intent)
    }
}

class AddEventAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? CalendarWidgetApp
        val global = app?.container?.preferencesStore?.getSnapshot()?.globalSettings ?: GlobalSettings()
        val intent = CalendarIntents.createNewEventIntent(
            date = LocalDate.now(),
            preferredPackage = global.preferredCalendarPackage,
        )
        CalendarIntents.launchSafely(context, intent)
    }
}

class DayCellClickAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val epochDay = parameters[PARAM_EPOCH_DAY] ?: LocalDate.now().toEpochDay()
        val widgetId = parameters[PARAM_WIDGET_ID]
            ?: runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrDefault(0)
        val app = context.applicationContext as? CalendarWidgetApp
        val prefs = app?.container?.preferencesStore
        val config = prefs?.getWidgetConfig(widgetId) ?: WidgetConfig(appWidgetId = widgetId)
        val global = prefs?.getSnapshot()?.globalSettings ?: GlobalSettings()

        if (config.dayTapAction == DayTapAction.OPEN_CALENDAR) {
            val date = LocalDate.ofEpochDay(epochDay)
            CalendarIntents.launchSafely(
                context,
                CalendarIntents.openDayInCalendarIntent(date, global.preferredCalendarPackage),
            )
        } else {
            val intent = Intent(context, DayAgendaPopupActivity::class.java).apply {
                putExtra(CalendarIntents.EXTRA_WIDGET_ID, widgetId)
                putExtra(CalendarIntents.EXTRA_EPOCH_DAY, epochDay)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(intent)
        }
    }
}

class CalendarGlanceWidget : GlanceAppWidget() {

    /**
     * SizeMode.Exact gives us Pixel Launcher's true dp dimensions (e.g. ~350dp x 380dp for 4x3)
     * so header heights, FAB placement, and grid padding are ALWAYS 1:1 with zero stretching.
     */
    override val sizeMode: SizeMode = SizeMode.Exact

    private data class GlanceRenderPayload(
        val config: WidgetConfig,
        val global: GlobalSettings,
        val grid: MonthGridData,
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CalendarWidgetApp
        val container = app.container
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(WidgetConfig.DEFAULT_TEMPLATE_ID)

        container.preferencesStore.registerWidgetIfNeeded(appWidgetId)
        val initialSnapshot = container.preferencesStore.getSnapshot()
        val initialConfig = container.preferencesStore.getWidgetConfig(appWidgetId)
        val initialGlobal = initialSnapshot.globalSettings
        val initialPayload = GlanceRenderPayload(
            config = initialConfig,
            global = initialGlobal,
            grid = container.repository.loadMonthGrid(
                config = initialConfig,
                globalSettings = initialGlobal,
            ),
        )

        val liveFlow = combine(
            container.preferencesStore.stateFlow,
            container.repository.refreshVersion,
        ) { stored, _ ->
            val cfg = stored.widgetConfigs[appWidgetId]
                ?: stored.defaultTemplate.copy(appWidgetId = appWidgetId)
            cfg to stored.globalSettings
        }.map { (cfg, global) ->
            GlanceRenderPayload(
                config = cfg,
                global = global,
                grid = container.repository.loadMonthGrid(
                    config = cfg,
                    globalSettings = global,
                ),
            )
        }

        provideContent {
            val payload by liveFlow.collectAsState(initial = initialPayload)
            GlanceTheme {
                CalendarWidgetRoot(
                    appWidgetId = appWidgetId,
                    config = payload.config,
                    global = payload.global,
                    grid = payload.grid,
                )
            }
        }
    }
}

private enum class CalendarSizeBucket {
    COMPACT_4X2,
    STANDARD_4X3,
    TALL_4X4_PLUS,
}

@Composable
private fun CalendarWidgetRoot(
    appWidgetId: Int,
    config: WidgetConfig,
    global: GlobalSettings,
    grid: MonthGridData,
) {
    val baseContext = LocalContext.current
    val localizedCtx = LocaleHelper.localizedContext(baseContext, global.language)
    val locale = LocaleHelper.resolveLocale(global.language)
    val size = LocalSize.current

    val bucket = when {
        size.height < 235.dp -> CalendarSizeBucket.COMPACT_4X2
        size.height < 420.dp -> CalendarSizeBucket.STANDARD_4X3
        else -> CalendarSizeBucket.TALL_4X4_PLUS
    }

    val palette = CalendarWidgetPaletteResolver.resolve(baseContext, config)

    // Proportions tuned directly to the Month 4x3 reference:
    // generous airy header band (~68dp), wide 20dp horizontal inset, 32dp breathing room below header.
    val headerHeightDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 46f
        CalendarSizeBucket.STANDARD_4X3 -> if (palette.hasDistinctHeaderBand) 66f else 60f
        CalendarSizeBucket.TALL_4X4_PLUS -> if (palette.hasDistinctHeaderBand) 72f else 64f
    }
    val horizontalPad = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 14.dp
        CalendarSizeBucket.STANDARD_4X3 -> 20.dp
        CalendarSizeBucket.TALL_4X4_PLUS -> 22.dp
    }
    val topGridPad = when {
        bucket == CalendarSizeBucket.COMPACT_4X2 -> if (palette.overlappingFab && config.showAddButton) 14.dp else 6.dp
        palette.overlappingFab && config.showAddButton -> 30.dp
        palette.hasDistinctHeaderBand -> 16.dp
        else -> 8.dp
    }
    val bottomGridPad = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 8.dp
        CalendarSizeBucket.STANDARD_4X3 -> 14.dp
        CalendarSizeBucket.TALL_4X4_PLUS -> 18.dp
    }

    val monthTitle = LocaleHelper.formatMonthHeader(
        month = grid.displayedMonth,
        today = grid.today,
        locale = locale,
    )

    // Pure Glance surface + native header band background -> ZERO bitmap stretching seam!
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(ColorProvider(Color(palette.bodyBg))),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            WidgetHeaderBar(
                context = baseContext,
                localizedContext = localizedCtx,
                appWidgetId = appWidgetId,
                monthTitle = monthTitle,
                isNonCurrentMonth = !grid.isShowingCurrentMonth,
                headerHeightDp = headerHeightDp,
                horizontalPadDp = horizontalPad.value,
                bucket = bucket,
                config = config,
                palette = palette,
            )

            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .padding(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = topGridPad,
                        bottom = bottomGridPad,
                    ),
            ) {
                WeekdayLabelsRow(
                    grid = grid,
                    config = config,
                    palette = palette,
                    locale = locale,
                    bucket = bucket,
                )

                Spacer(GlanceModifier.height(if (bucket == CalendarSizeBucket.COMPACT_4X2) 4.dp else 8.dp))

                grid.weeks.forEach { week ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (config.showWeekNumbers) {
                            Box(
                                modifier = GlanceModifier.width(22.dp).fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = week.weekNumber.toString(),
                                    style = TextStyle(
                                        color = ColorProvider(Color(palette.weekNumberText)),
                                        fontSize = if (bucket == CalendarSizeBucket.COMPACT_4X2) 9.sp else 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }

                        week.days.forEach { cell ->
                            DayCellView(
                                context = baseContext,
                                appWidgetId = appWidgetId,
                                cell = cell,
                                config = config,
                                palette = palette,
                                bucket = bucket,
                                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }

        // Iconic Month '+' FAB straddling the exact boundary between header band and body
        if (config.showAddButton && palette.overlappingFab) {
            val fabSizeDp = when (bucket) {
                CalendarSizeBucket.COMPACT_4X2 -> 40f
                CalendarSizeBucket.STANDARD_4X3 -> 54f
                CalendarSizeBucket.TALL_4X4_PLUS -> 58f
            }
            val topOffset = (headerHeightDp - fabSizeDp * 0.50f).coerceAtLeast(8f).dp
            val fabBitmap = CalendarWidgetRenderer.renderAddFab(
                context = baseContext,
                sizeDp = fabSizeDp,
                bgColor = palette.fabBg,
                iconColor = palette.fabIcon,
                circular = true,
                withShadow = true,
            )
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(top = topOffset, end = 18.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                Image(
                    provider = ImageProvider(fabBitmap),
                    contentDescription = localizedCtx.getString(R.string.cd_add_event),
                    modifier = GlanceModifier
                        .size(fabSizeDp.dp)
                        .clickable(actionRunCallback<AddEventAction>()),
                )
            }
        }
    }
}

@Composable
private fun WidgetHeaderBar(
    context: Context,
    localizedContext: Context,
    appWidgetId: Int,
    monthTitle: String,
    isNonCurrentMonth: Boolean,
    headerHeightDp: Float,
    horizontalPadDp: Float,
    bucket: CalendarSizeBucket,
    config: WidgetConfig,
    palette: WidgetPalette,
) {
    val menuSizeDp = when {
        bucket == CalendarSizeBucket.COMPACT_4X2 -> 28f
        palette.menuButtonBg != null -> 38f
        else -> 28f
    }
    val inlineFabSizeDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 34f
        CalendarSizeBucket.STANDARD_4X3 -> 42f
        CalendarSizeBucket.TALL_4X4_PLUS -> 44f
    }
    val titleFontSize = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 18.sp
        CalendarSizeBucket.STANDARD_4X3 -> 22.sp
        CalendarSizeBucket.TALL_4X4_PLUS -> 24.sp
    }

    val headerModifier = GlanceModifier
        .fillMaxWidth()
        .height(headerHeightDp.dp)
        .let { base ->
            if (palette.hasDistinctHeaderBand) {
                base.background(ColorProvider(Color(palette.headerBg)))
            } else {
                base
            }
        }
        .padding(
            start = horizontalPadDp.dp,
            end = horizontalPadDp.dp,
            top = if (palette.hasDistinctHeaderBand) 4.dp else 8.dp,
        )

    Row(
        modifier = headerModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (config.showMenuButton) {
            val menuBitmap = CalendarWidgetRenderer.renderMenuButton(
                context = context,
                sizeDp = menuSizeDp,
                iconColor = palette.headerIcon,
                containerColor = palette.menuButtonBg,
            )
            Image(
                provider = ImageProvider(menuBitmap),
                contentDescription = localizedContext.getString(R.string.cd_open_settings),
                modifier = GlanceModifier
                    .size(menuSizeDp.dp)
                    .clickable(
                        actionRunCallback<OpenWidgetSettingsAction>(
                            actionParametersOf(PARAM_WIDGET_ID to appWidgetId)
                        )
                    ),
            )
            Spacer(GlanceModifier.width(if (palette.menuButtonBg != null) 14.dp else 18.dp))
        }

        // Month title (tapping opens Month/Year Switcher Popup — zero arrows on widget)
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .clickable(
                    actionRunCallback<OpenMonthPickerAction>(
                        actionParametersOf(PARAM_WIDGET_ID to appWidgetId)
                    )
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = monthTitle,
                style = TextStyle(
                    color = ColorProvider(Color(palette.headerTitle)),
                    fontSize = titleFontSize,
                    fontWeight = if (palette.overlappingFab) FontWeight.Normal else FontWeight.Medium,
                ),
                maxLines = 1,
            )
            if (isNonCurrentMonth) {
                Spacer(GlanceModifier.width(7.dp))
                Text(
                    text = "•",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.todayBg)),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        if (config.showAddButton && !palette.overlappingFab) {
            val fabBitmap = CalendarWidgetRenderer.renderAddFab(
                context = context,
                sizeDp = inlineFabSizeDp,
                bgColor = palette.fabBg,
                iconColor = palette.fabIcon,
                circular = false,
                withShadow = false,
            )
            Image(
                provider = ImageProvider(fabBitmap),
                contentDescription = localizedContext.getString(R.string.cd_add_event),
                modifier = GlanceModifier
                    .size(inlineFabSizeDp.dp)
                    .clickable(actionRunCallback<AddEventAction>()),
            )
        } else if (config.showAddButton && palette.overlappingFab) {
            Spacer(GlanceModifier.width(56.dp))
        }
    }
}

@Composable
private fun WeekdayLabelsRow(
    grid: MonthGridData,
    config: WidgetConfig,
    palette: WidgetPalette,
    locale: Locale,
    bucket: CalendarSizeBucket,
) {
    val labelSize = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 10.sp
        CalendarSizeBucket.STANDARD_4X3 -> 12.sp
        CalendarSizeBucket.TALL_4X4_PLUS -> 13.sp
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (config.showWeekNumbers) {
            Spacer(GlanceModifier.width(22.dp))
        }
        grid.weekdayOrder.forEach { dayOfWeek ->
            val isWeekend = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
            val textColor = if (config.highlightWeekends && isWeekend) {
                palette.weekendText
            } else {
                palette.weekdayText
            }
            Box(
                modifier = GlanceModifier.defaultWeight(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = LocaleHelper.formatWeekdayShort(dayOfWeek, locale),
                    style = TextStyle(
                        color = ColorProvider(Color(textColor)),
                        fontSize = labelSize,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DayCellView(
    context: Context,
    appWidgetId: Int,
    cell: DayCell,
    config: WidgetConfig,
    palette: WidgetPalette,
    bucket: CalendarSizeBucket,
    modifier: GlanceModifier,
) {
    val hideCell = !cell.isCurrentMonth && !config.showAdjacentMonthDays
    if (hideCell) {
        Spacer(modifier = modifier)
        return
    }

    val dayFontSize = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 12.sp
        CalendarSizeBucket.STANDARD_4X3 -> 16.sp
        CalendarSizeBucket.TALL_4X4_PLUS -> 17.sp
    }
    val numberBoxHeightDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 17.dp
        CalendarSizeBucket.STANDARD_4X3 -> 22.dp
        CalendarSizeBucket.TALL_4X4_PLUS -> 24.dp
    }
    val indicatorHeightDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 7.dp
        CalendarSizeBucket.STANDARD_4X3 -> 9.dp
        CalendarSizeBucket.TALL_4X4_PLUS -> 10.dp
    }
    val hasSubContent = cell.hasBirthday || cell.eventColors.isNotEmpty() || (cell.lunarDayLabel != null && bucket != CalendarSizeBucket.COMPACT_4X2)
    // Large 42dp Today badge centered on the full cell cleanly encloses both the date digits AND
    // the gift icon / event dots with generous margin inside Circle, Squircle, and Cookie shapes.
    val todayBadgeSizeDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 30f
        CalendarSizeBucket.STANDARD_4X3 -> if (hasSubContent) 42f else 38f
        CalendarSizeBucket.TALL_4X4_PLUS -> if (hasSubContent) 45f else 40f
    }
    val todayCanvasHeightDp = when (bucket) {
        CalendarSizeBucket.COMPACT_4X2 -> 32f
        CalendarSizeBucket.STANDARD_4X3 -> 43f
        CalendarSizeBucket.TALL_4X4_PLUS -> 47f
    }
    // When Today has events/birthdays, center the badge around the combined (number + indicators) block;
    // when Today has no events, shift slightly upward so it centers cleanly behind the digits alone.
    val todayCenterYOffsetDp = if (hasSubContent) 0f else -(indicatorHeightDp.value / 2f)

    val numberColor = when {
        cell.isToday -> palette.todayText
        !cell.isCurrentMonth -> palette.adjacentDayText
        config.highlightWeekends && cell.isWeekend -> palette.weekendText
        else -> palette.dayText
    }

    val indicatorBitmap = CalendarWidgetRenderer.renderDayIndicators(
        context = context,
        hasBirthday = cell.hasBirthday,
        eventColors = cell.eventColors,
        indicatorStyle = config.indicatorStyle,
        colorMode = config.indicatorColorMode,
        palette = palette,
        dimmed = !cell.isCurrentMonth,
        isToday = cell.isToday,
    )

    val clickAction = actionRunCallback<DayCellClickAction>(
        actionParametersOf(
            PARAM_WIDGET_ID to appWidgetId,
            PARAM_EPOCH_DAY to cell.date.toEpochDay(),
        )
    )

    // Layer 1: Generous 36dp Today badge centered behind the date digits.
    // Layer 2: Tight 22dp number slot + 9dp indicator strip directly underneath so dots & 🎁 hug the number.
    Box(
        modifier = modifier.clickable(clickAction),
        contentAlignment = Alignment.Center,
    ) {
        if (cell.isToday) {
            val badge = CalendarWidgetRenderer.renderTodayBadge(
                context = context,
                sizeDp = todayBadgeSizeDp,
                shape = config.todayMarkerShape,
                fillColor = palette.todayBg,
                canvasHeightDp = todayCanvasHeightDp,
                centerYOffsetDp = todayCenterYOffsetDp,
            )
            Image(
                provider = ImageProvider(badge),
                contentDescription = null,
                modifier = GlanceModifier
                    .width(todayBadgeSizeDp.dp)
                    .height(todayCanvasHeightDp.dp),
            )
        }

        Column(
            modifier = GlanceModifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier.height(numberBoxHeightDp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cell.date.dayOfMonth.toString(),
                    style = TextStyle(
                        color = ColorProvider(Color(numberColor)),
                        fontSize = dayFontSize,
                        fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }

            if (indicatorBitmap != null) {
                Image(
                    provider = ImageProvider(indicatorBitmap),
                    contentDescription = null,
                    modifier = GlanceModifier
                        .width(34.dp)
                        .height(indicatorHeightDp),
                    contentScale = ContentScale.Fit,
                )
            } else if (cell.lunarDayLabel != null && bucket != CalendarSizeBucket.COMPACT_4X2) {
                Text(
                    text = cell.lunarDayLabel,
                    style = TextStyle(
                        color = ColorProvider(Color(if (cell.isToday) palette.todayText else palette.adjacentDayText)),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            } else {
                Spacer(GlanceModifier.height(indicatorHeightDp))
            }
        }
    }
}
