package com.kyrylo.calendarwidget.m3.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.model.AppLanguage
import com.kyrylo.calendarwidget.m3.data.model.DayTapAction
import com.kyrylo.calendarwidget.m3.data.model.FirstDayOfWeekOption
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.MainUiState
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveBadgeShape
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveSectionCard
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveSwitchTile
import com.kyrylo.calendarwidget.m3.ui.components.formatWidgetDisplayName

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onUpdateConfig: ((WidgetConfig) -> WidgetConfig) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPreferredCalendarApp: (String) -> Unit,
    onRefreshAllWidgets: () -> Unit,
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

    var labelDraft by remember(uiState.selectedWidgetId) { mutableStateOf(config.customLabel) }
    LaunchedEffect(config.customLabel, uiState.selectedWidgetId) {
        if (labelDraft != config.customLabel) {
            labelDraft = config.customLabel
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Card 1: Grid & Calendar Display (per-widget)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_grid_layout),
                subtitle = ctx.getString(R.string.section_grid_layout_subtitle, activeWidgetName),
                icon = Icons.Rounded.GridView,
                badgeShape = ExpressiveBadgeShape.COOKIE,
                badgeContainerColor = cs.primaryContainer,
                badgeContentColor = cs.onPrimaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = ctx.getString(R.string.label_first_day_of_week),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    FirstDayOfWeekOption.SYSTEM to ctx.getString(R.string.first_day_system),
                                    FirstDayOfWeekOption.MONDAY to ctx.getString(R.string.first_day_monday),
                                    FirstDayOfWeekOption.SUNDAY to ctx.getString(R.string.first_day_sunday),
                                    FirstDayOfWeekOption.SATURDAY to ctx.getString(R.string.first_day_saturday),
                                ).forEach { (option, label) ->
                                    FilterChip(
                                        selected = config.firstDayOfWeek == option,
                                        onClick = { onUpdateConfig { it.copy(firstDayOfWeek = option) } },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }

                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_highlight_weekends),
                        checked = config.highlightWeekends,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(highlightWeekends = checked) } },
                    )
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_week_numbers),
                        checked = config.showWeekNumbers,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showWeekNumbers = checked) } },
                    )
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_adjacent_days),
                        checked = config.showAdjacentMonthDays,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showAdjacentMonthDays = checked) } },
                    )
                    if (config.showAdjacentMonthDays) {
                        ExpressiveSwitchTile(
                            title = ctx.getString(R.string.setting_adjacent_events),
                            checked = config.showAdjacentMonthEvents,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(showAdjacentMonthEvents = checked) } },
                        )
                    }
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_lunar_calendar),
                        checked = config.showLunarCalendar,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showLunarCalendar = checked) } },
                    )
                }
            }
        }

        // Card 2: Interaction, Header Buttons & Custom Section Name (per-widget)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_interaction),
                subtitle = ctx.getString(R.string.section_interaction_subtitle),
                icon = Icons.Rounded.TouchApp,
                badgeShape = ExpressiveBadgeShape.SQUIRCLE,
                badgeContainerColor = cs.secondaryContainer,
                badgeContentColor = cs.onSecondaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = ctx.getString(R.string.label_day_tap_action),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = config.dayTapAction == DayTapAction.AGENDA_POPUP,
                                    onClick = { onUpdateConfig { it.copy(dayTapAction = DayTapAction.AGENDA_POPUP) } },
                                    label = { Text(ctx.getString(R.string.tap_action_popup)) },
                                )
                                FilterChip(
                                    selected = config.dayTapAction == DayTapAction.OPEN_CALENDAR,
                                    onClick = { onUpdateConfig { it.copy(dayTapAction = DayTapAction.OPEN_CALENDAR) } },
                                    label = { Text(ctx.getString(R.string.tap_action_calendar)) },
                                )
                            }
                        }
                    }

                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_show_add_button),
                        checked = config.showAddButton,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showAddButton = checked) } },
                    )
                    ExpressiveSwitchTile(
                        title = ctx.getString(R.string.setting_show_menu_button),
                        checked = config.showMenuButton,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showMenuButton = checked) } },
                    )

                    if (uiState.placedWidgetIds.isNotEmpty()) {
                        OutlinedTextField(
                            value = labelDraft,
                            onValueChange = { next ->
                                labelDraft = next
                                onUpdateConfig { it.copy(customLabel = next) }
                            },
                            label = { Text(ctx.getString(R.string.label_custom_widget_name)) },
                            placeholder = { Text(ctx.getString(R.string.hint_custom_widget_name)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (config.displayedYearMonth != null) {
                        FilledTonalButton(
                            onClick = { onUpdateConfig { it.copy(displayedYearMonth = null) } },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ctx.getString(R.string.action_reset_to_current_month))
                        }
                    }
                }
            }
        }

        // Card 3: App & Widget Language (EN / UK)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_language),
                subtitle = ctx.getString(R.string.section_language_subtitle),
                icon = Icons.Rounded.Translate,
                badgeShape = ExpressiveBadgeShape.SOFT_BURST,
                badgeContainerColor = cs.tertiaryContainer,
                badgeContentColor = cs.onTertiaryContainer,
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppLanguage.SYSTEM to ctx.getString(R.string.lang_system),
                        AppLanguage.UKRAINIAN to ctx.getString(R.string.lang_ukrainian),
                        AppLanguage.ENGLISH to ctx.getString(R.string.lang_english),
                    ).forEach { (lang, label) ->
                        FilterChip(
                            selected = uiState.globalSettings.language == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        // Card 4: Default Calendar App & Sync
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_calendar_app),
                subtitle = ctx.getString(R.string.section_calendar_app_subtitle),
                icon = Icons.Rounded.Apps,
                badgeShape = ExpressiveBadgeShape.CLOVER,
                badgeContainerColor = cs.primaryContainer,
                badgeContentColor = cs.onPrimaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.globalSettings.preferredCalendarPackage.isBlank(),
                            onClick = { onSelectPreferredCalendarApp("") },
                            label = { Text(ctx.getString(R.string.preferred_calendar_auto)) },
                        )
                        uiState.installedCalendarApps.forEach { app ->
                            FilterChip(
                                selected = uiState.globalSettings.preferredCalendarPackage == app.packageName,
                                onClick = { onSelectPreferredCalendarApp(app.packageName) },
                                label = { Text(app.label) },
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onRefreshAllWidgets,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(ctx.getString(R.string.action_refresh_all_widgets))
                    }
                }
            }
        }

        // Card 5: Made in Ukraine + Donation Links
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_ukraine_title),
                subtitle = ctx.getString(R.string.section_ukraine_subtitle),
                icon = Icons.Rounded.Favorite,
                badgeShape = ExpressiveBadgeShape.COOKIE,
                badgeContainerColor = cs.tertiaryContainer,
                badgeContentColor = cs.onTertiaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = ctx.getString(R.string.section_ukraine_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )

                    Button(
                        onClick = { openExternalUrl(ctx, URL_UNITED24) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(ctx.getString(R.string.donate_u24_label))
                    }

                    FilledTonalButton(
                        onClick = { openExternalUrl(ctx, URL_COME_BACK_ALIVE) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(ctx.getString(R.string.donate_savelife_label))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

private const val URL_UNITED24 = "https://u24.gov.ua/donate"
private const val URL_COME_BACK_ALIVE = "https://savelife.in.ua/en/donate-en/"

private fun openExternalUrl(context: android.content.Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
