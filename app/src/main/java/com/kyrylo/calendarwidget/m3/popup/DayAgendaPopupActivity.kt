package com.kyrylo.calendarwidget.m3.popup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.CalendarWidgetApp
import com.kyrylo.calendarwidget.m3.MainActivity
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.CalendarIntents
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.calendar.LunarCalendar
import com.kyrylo.calendarwidget.m3.data.model.CalendarEventItem
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.theme.CalendarM3ExpressiveTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class DayAgendaPopupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = applicationContext as CalendarWidgetApp
        val repo = app.container.repository
        val widgetId = intent.getIntExtra(CalendarIntents.EXTRA_WIDGET_ID, WidgetConfig.DEFAULT_TEMPLATE_ID)
        val initialDate = intent.getLongExtra(CalendarIntents.EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay())
            .let { LocalDate.ofEpochDay(it) }

        setContent {
            var currentDate by remember { mutableStateOf(initialDate) }
            var globalSettings by remember { mutableStateOf(GlobalSettings()) }
            var widgetConfig by remember { mutableStateOf(WidgetConfig(appWidgetId = widgetId)) }
            var events by remember { mutableStateOf<List<CalendarEventItem>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }
            val hasPermission = remember { repo.hasCalendarPermission() }

            LaunchedEffect(currentDate) {
                isLoading = true
                val snapshot = repo.preferencesStore.getSnapshot()
                globalSettings = snapshot.globalSettings
                widgetConfig = repo.preferencesStore.getWidgetConfig(widgetId)
                events = repo.loadEventsForSingleDay(
                    date = currentDate,
                    config = widgetConfig,
                    globalSettings = globalSettings,
                )
                isLoading = false
            }

            val localizedCtx = remember(globalSettings.language) {
                LocaleHelper.localizedContext(this, globalSettings.language)
            }
            val locale = remember(globalSettings.language) {
                LocaleHelper.resolveLocale(globalSettings.language)
            }

            CompositionLocalProvider(LocalContext provides localizedCtx) {
                CalendarM3ExpressiveTheme {
                    DayAgendaDialogContent(
                        date = currentDate,
                        events = events,
                        isLoading = isLoading,
                        hasCalendarPermission = hasPermission,
                        showLunar = widgetConfig.showLunarCalendar,
                        locale = locale,
                        onPrevDay = { currentDate = currentDate.minusDays(1) },
                        onNextDay = { currentDate = currentDate.plusDays(1) },
                        onDismiss = { finish() },
                        onGrantPermission = {
                            startActivity(Intent(this, MainActivity::class.java))
                            finish()
                        },
                        onAddEvent = {
                            CalendarIntents.launchSafely(
                                this,
                                CalendarIntents.createNewEventIntent(currentDate, globalSettings.preferredCalendarPackage),
                            )
                            finish()
                        },
                        onOpenDayInCalendar = {
                            CalendarIntents.launchSafely(
                                this,
                                CalendarIntents.openDayInCalendarIntent(currentDate, globalSettings.preferredCalendarPackage),
                            )
                            finish()
                        },
                        onOpenEvent = { item ->
                            if (item.isFromContacts && !item.contactLookupUri.isNullOrBlank()) {
                                CalendarIntents.launchSafely(this, CalendarIntents.openContactIntent(item.contactLookupUri))
                            } else if (!item.isFromContacts) {
                                CalendarIntents.launchSafely(
                                    this,
                                    CalendarIntents.openEventIntent(
                                        eventId = item.id,
                                        startMillis = item.startMillis,
                                        endMillis = item.endMillis,
                                        preferredPackage = globalSettings.preferredCalendarPackage,
                                    ),
                                )
                            }
                            finish()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayAgendaDialogContent(
    date: LocalDate,
    events: List<CalendarEventItem>,
    isLoading: Boolean,
    hasCalendarPermission: Boolean,
    showLunar: Boolean,
    locale: Locale,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onDismiss: () -> Unit,
    onGrantPermission: () -> Unit,
    onAddEvent: () -> Unit,
    onOpenDayInCalendar: () -> Unit,
    onOpenEvent: (CalendarEventItem) -> Unit,
) {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val relativeLabel = formatRelativeDay(ctx, date, today)
    val fullDateTitle = LocaleHelper.formatFullDateHeader(date, locale)
    val lunarLabel = if (showLunar) LunarCalendar.formatCompactLabel(date) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 20.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Top header: relative pill + day stepper + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (date == today) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = relativeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (date == today) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (lunarLabel != null) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = lunarLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalIconButton(
                        onClick = onPrevDay,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = ctx.getString(R.string.cd_prev_day),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    FilledTonalIconButton(
                        onClick = onNextDay,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = ctx.getString(R.string.cd_next_day),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = ctx.getString(R.string.cd_close),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = fullDateTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(14.dp))

                if (!hasCalendarPermission) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = ctx.getString(R.string.permission_calendar_needed_popup),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            FilledTonalButton(onClick = onGrantPermission) {
                                Text(ctx.getString(R.string.action_open_app_settings))
                            }
                        }
                    }
                } else if (!isLoading && events.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = ctx.getString(R.string.popup_no_events),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(events, key = { "${it.calendarId}_${it.id}_${it.startMillis}" }) { item ->
                            EventAgendaCard(
                                item = item,
                                onClick = { onOpenEvent(item) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenDayInCalendar,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(0.86f),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = ctx.getString(R.string.action_open_calendar),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Button(
                        onClick = onAddEvent,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.14f),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = ctx.getString(R.string.action_add_event),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventAgendaCard(
    item: CalendarEventItem,
    onClick: () -> Unit,
) {
    val ctx = LocalContext.current
    val timeText = remember(item) { formatEventTime(ctx, item) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.isBirthday) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(item.color)),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.birthdayAge != null) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = ctx.getString(R.string.birthday_age_badge, item.birthdayAge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = buildString {
                        append(timeText)
                        if (item.calendarName.isNotBlank()) {
                            append(" · ")
                            append(item.calendarName)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (item.location.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = item.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun formatEventTime(context: android.content.Context, item: CalendarEventItem): String {
    if (item.isBirthday) return context.getString(R.string.label_birthday)
    if (item.allDay) return context.getString(R.string.label_all_day)
    val zone = ZoneId.systemDefault()
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    val start = Instant.ofEpochMilli(item.startMillis).atZone(zone).format(formatter)
    val end = Instant.ofEpochMilli(item.endMillis).atZone(zone).format(formatter)
    return if (end == start) start else "$start – $end"
}

private fun formatRelativeDay(
    context: android.content.Context,
    date: LocalDate,
    today: LocalDate,
): String {
    val diff = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        diff == 0 -> context.getString(R.string.rel_today)
        diff == 1 -> context.getString(R.string.rel_tomorrow)
        diff == -1 -> context.getString(R.string.rel_yesterday)
        diff > 1 -> context.getString(R.string.rel_in_days, diff)
        else -> context.getString(R.string.rel_days_ago, -diff)
    }
}
