package com.kyrylo.calendarwidget.m3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.model.CalendarSource
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.MainUiState
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveBadgeShape
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveSectionCard
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveSwitchTile
import com.kyrylo.calendarwidget.m3.ui.components.formatWidgetDisplayName

@Composable
fun CalendarsScreen(
    uiState: MainUiState,
    onRequestCalendarPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onToggleCalendar: (Long, Boolean) -> Unit,
    onUpdateConfig: ((WidgetConfig) -> WidgetConfig) -> Unit,
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val config = uiState.activeConfig
    val activeWidgetName = formatWidgetDisplayName(
        context = ctx,
        widgetId = uiState.selectedWidgetId,
        placedIds = uiState.placedWidgetIds,
        configs = uiState.widgetConfigs,
    )
    val groupedCalendars = uiState.calendars.groupBy {
        it.accountName.takeIf { acc -> acc.isNotBlank() } ?: ctx.getString(R.string.calendar_local_account)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Permissions Card (mirrors battery_widget_m3's StatusLine card)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_permissions),
                subtitle = ctx.getString(R.string.section_permissions_subtitle),
                icon = Icons.Rounded.Shield,
                badgeShape = ExpressiveBadgeShape.COOKIE,
                badgeContainerColor = cs.primaryContainer,
                badgeContentColor = cs.onPrimaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PermissionStatusTile(
                        title = ctx.getString(R.string.perm_calendar_title),
                        subtitle = if (uiState.hasCalendarPermission) {
                            ctx.getString(R.string.perm_granted)
                        } else {
                            ctx.getString(R.string.perm_calendar_desc)
                        },
                        granted = uiState.hasCalendarPermission,
                        primary = true,
                        onGrant = onRequestCalendarPermission,
                    )
                    PermissionStatusTile(
                        title = ctx.getString(R.string.perm_contacts_title),
                        subtitle = if (uiState.hasContactsPermission) {
                            ctx.getString(R.string.perm_granted)
                        } else {
                            ctx.getString(R.string.perm_contacts_desc)
                        },
                        granted = uiState.hasContactsPermission,
                        primary = false,
                        onGrant = onRequestContactsPermission,
                    )
                }
            }
        }

        // 2. Birthdays Card (per-widget)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_birthdays),
                subtitle = ctx.getString(R.string.section_birthdays_subtitle, activeWidgetName),
                icon = Icons.Rounded.CardGiftcard,
                badgeShape = ExpressiveBadgeShape.SOFT_BURST,
                badgeContainerColor = cs.tertiaryContainer,
                badgeContentColor = cs.onTertiaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_show_gift_icon),
                        subtitle = ctx.getString(R.string.setting_show_gift_icon_desc),
                        checked = config.showBirthdayGiftIcon,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(showBirthdayGiftIcon = checked) }
                        },
                    )
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_contacts_birthdays),
                        subtitle = ctx.getString(R.string.setting_contacts_birthdays_desc),
                        checked = config.showContactsBirthdays,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(showContactsBirthdays = checked) }
                        },
                    )
                }
            }
        }

        // 3. Account-grouped calendars (independent per selected widget)
        if (groupedCalendars.isEmpty()) {
            item {
                ExpressiveSectionCard(
                    title = ctx.getString(R.string.section_calendars_for_widget, activeWidgetName),
                    icon = Icons.Rounded.CalendarMonth,
                    badgeShape = ExpressiveBadgeShape.SQUIRCLE,
                    badgeContainerColor = cs.secondaryContainer,
                    badgeContentColor = cs.onSecondaryContainer,
                ) {
                    Text(
                        text = ctx.getString(R.string.no_calendars_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        } else {
            groupedCalendars.forEach { (accountName, sources) ->
                item(key = "acc_$accountName") {
                    CalendarAccountSectionCard(
                        accountName = accountName,
                        activeWidgetName = activeWidgetName,
                        sources = sources,
                        config = config,
                        onToggleCalendar = onToggleCalendar,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionStatusTile(
    title: String,
    subtitle: String,
    granted: Boolean,
    primary: Boolean,
    onGrant: () -> Unit,
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (granted) cs.primaryContainer else cs.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (granted) cs.onPrimaryContainer else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (granted) cs.onPrimaryContainer.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                )
            }
            if (!granted) {
                Spacer(Modifier.width(10.dp))
                if (primary) {
                    Button(onClick = onGrant, shape = RoundedCornerShape(14.dp)) {
                        Text(ctx.getString(R.string.perm_grant))
                    }
                } else {
                    FilledTonalButton(onClick = onGrant, shape = RoundedCornerShape(14.dp)) {
                        Text(ctx.getString(R.string.perm_grant))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarAccountSectionCard(
    accountName: String,
    activeWidgetName: String,
    sources: List<CalendarSource>,
    config: WidgetConfig,
    onToggleCalendar: (Long, Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme

    ExpressiveSectionCard(
        title = accountName,
        subtitle = ctx.getString(R.string.section_calendars_for_widget, activeWidgetName),
        icon = Icons.Rounded.CalendarMonth,
        badgeShape = ExpressiveBadgeShape.CLOVER,
        badgeContainerColor = cs.secondaryContainer,
        badgeContentColor = cs.onSecondaryContainer,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sources.forEach { source ->
                val enabled = config.isCalendarEnabled(source.id)
                Surface(
                    onClick = { onToggleCalendar(source.id, !enabled) },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (source.isBirthdayCalendar) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(source.color).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color(source.color),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(source.color)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleCalendar(source.id, it) },
                        )
                    }
                }
            }
        }
    }
}
