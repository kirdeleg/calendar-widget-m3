package com.kyrylo.calendarwidget.m3.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.model.IndicatorColorMode
import com.kyrylo.calendarwidget.m3.data.model.IndicatorStyle
import com.kyrylo.calendarwidget.m3.data.model.TodayMarkerShape
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.data.model.WidgetThemeStyle
import com.kyrylo.calendarwidget.m3.ui.MainUiState
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveBadgeShape
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveOrganicBadge
import com.kyrylo.calendarwidget.m3.ui.components.ExpressiveSectionCard
import com.kyrylo.calendarwidget.m3.ui.components.WidgetLivePreview4x3
import com.kyrylo.calendarwidget.m3.ui.components.formatWidgetDisplayName
import com.kyrylo.calendarwidget.m3.widget.CalendarWidgetPaletteResolver
import kotlin.math.roundToInt

@Composable
fun WidgetThemesScreen(
    uiState: MainUiState,
    onPinWidget: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onUpdateConfig: ((WidgetConfig) -> WidgetConfig) -> Unit,
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val config = uiState.activeConfig
    val activeName = formatWidgetDisplayName(
        context = ctx,
        widgetId = uiState.selectedWidgetId,
        placedIds = uiState.placedWidgetIds,
        configs = uiState.widgetConfigs,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. M3 Expressive Hero Card (mirrors battery_widget_m3's polished hero card)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = cs.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveOrganicBadge(
                            shapeKind = ExpressiveBadgeShape.COOKIE,
                            icon = Icons.Rounded.CalendarMonth,
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                            size = 44.dp,
                            iconSize = 22.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ctx.getString(R.string.hero_active_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Text(
                                text = activeName,
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = if (uiState.placedWidgetIds.isEmpty()) {
                            ctx.getString(R.string.hero_no_widgets_desc)
                        } else {
                            ctx.getString(R.string.hero_placed_widgets_desc, uiState.placedWidgetIds.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onPrimaryContainer,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onRefreshWidgets,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(ctx.getString(R.string.action_refresh))
                        }
                        FilledTonalButton(
                            onClick = onPinWidget,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(ctx.getString(R.string.action_to_home_screen))
                        }
                    }
                }
            }
        }

        // 2. Live 4x3 Preview Frame (exact home-screen proportions)
        uiState.previewGrid?.let { grid ->
            item {
                WidgetLivePreview4x3(
                    badgeLabel = ctx.getString(R.string.preview_size_badge),
                    subtitle = if (uiState.isPreviewSampleData) {
                        ctx.getString(R.string.preview_demo_subtitle)
                    } else {
                        ctx.getString(R.string.preview_live_subtitle)
                    },
                    config = config,
                    global = uiState.globalSettings,
                    grid = grid,
                )
            }
        }

        // 3. 2-Column Visual M3 Theme Gallery (Month Classic M3 & M3 Expressive side by side!)
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_themes),
                subtitle = ctx.getString(R.string.section_themes_subtitle),
                icon = Icons.Rounded.Palette,
                badgeShape = ExpressiveBadgeShape.SOFT_BURST,
                badgeContainerColor = cs.secondaryContainer,
                badgeContentColor = cs.onSecondaryContainer,
            ) {
                val themes = listOf(
                    Triple(
                        WidgetThemeStyle.MONTH_CLASSIC_M3,
                        ctx.getString(R.string.theme_month_classic),
                        ctx.getString(R.string.theme_month_classic_short),
                    ),
                    Triple(
                        WidgetThemeStyle.M3_EXPRESSIVE,
                        ctx.getString(R.string.theme_m3_expressive),
                        ctx.getString(R.string.theme_m3_expressive_short),
                    ),
                    Triple(
                        WidgetThemeStyle.SURFACE_MINIMAL,
                        ctx.getString(R.string.theme_surface_minimal),
                        ctx.getString(R.string.theme_surface_minimal_short),
                    ),
                    Triple(
                        WidgetThemeStyle.TRANSLUCENT_GLASS,
                        ctx.getString(R.string.theme_translucent_glass),
                        ctx.getString(R.string.theme_translucent_glass_short),
                    ),
                    Triple(
                        WidgetThemeStyle.AMOLED_CONTRAST,
                        ctx.getString(R.string.theme_amoled_contrast),
                        ctx.getString(R.string.theme_amoled_contrast_short),
                    ),
                    Triple(
                        WidgetThemeStyle.TONAL_ACCENT,
                        ctx.getString(R.string.theme_tonal_accent),
                        ctx.getString(R.string.theme_tonal_accent_short),
                    ),
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    themes.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { (style, name, shortDesc) ->
                                ThemeGridTile(
                                    style = style,
                                    title = name,
                                    subtitle = shortDesc,
                                    selected = config.themeStyle == style,
                                    onClick = {
                                        onUpdateConfig { cur ->
                                            val nextAlpha = when {
                                                style == WidgetThemeStyle.TRANSLUCENT_GLASS && cur.backgroundAlphaPercent == 100 -> 68
                                                style != WidgetThemeStyle.TRANSLUCENT_GLASS && cur.themeStyle == WidgetThemeStyle.TRANSLUCENT_GLASS -> 100
                                                else -> cur.backgroundAlphaPercent
                                            }
                                            cur.copy(themeStyle = style, backgroundAlphaPercent = nextAlpha)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Appearance & Indicators Card
        item {
            ExpressiveSectionCard(
                title = ctx.getString(R.string.section_appearance),
                subtitle = ctx.getString(R.string.section_appearance_subtitle),
                icon = Icons.Rounded.Tune,
                badgeShape = ExpressiveBadgeShape.SQUIRCLE,
                badgeContainerColor = cs.tertiaryContainer,
                badgeContentColor = cs.onTertiaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Today marker shape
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
                                text = ctx.getString(R.string.label_today_shape),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    TodayMarkerShape.CIRCLE to ctx.getString(R.string.shape_circle),
                                    TodayMarkerShape.SQUIRCLE to ctx.getString(R.string.shape_squircle),
                                    TodayMarkerShape.COOKIE to ctx.getString(R.string.shape_cookie),
                                ).forEach { (shape, label) ->
                                    FilterChip(
                                        selected = config.todayMarkerShape == shape,
                                        onClick = { onUpdateConfig { it.copy(todayMarkerShape = shape) } },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }

                    // Indicator style & color mode
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = ctx.getString(R.string.label_indicator_style),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = config.indicatorStyle == IndicatorStyle.DOTS,
                                    onClick = { onUpdateConfig { it.copy(indicatorStyle = IndicatorStyle.DOTS) } },
                                    label = { Text(ctx.getString(R.string.indicator_dots)) },
                                )
                                FilterChip(
                                    selected = config.indicatorStyle == IndicatorStyle.BARS,
                                    onClick = { onUpdateConfig { it.copy(indicatorStyle = IndicatorStyle.BARS) } },
                                    label = { Text(ctx.getString(R.string.indicator_bars)) },
                                )
                            }

                            Text(
                                text = ctx.getString(R.string.label_indicator_colors),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = config.indicatorColorMode == IndicatorColorMode.CALENDAR_COLORS,
                                    onClick = {
                                        onUpdateConfig { it.copy(indicatorColorMode = IndicatorColorMode.CALENDAR_COLORS) }
                                    },
                                    label = { Text(ctx.getString(R.string.color_mode_calendar)) },
                                )
                                FilterChip(
                                    selected = config.indicatorColorMode == IndicatorColorMode.DYNAMIC_M3,
                                    onClick = {
                                        onUpdateConfig { it.copy(indicatorColorMode = IndicatorColorMode.DYNAMIC_M3) }
                                    },
                                    label = { Text(ctx.getString(R.string.color_mode_dynamic)) },
                                )
                            }
                        }
                    }

                    // Opacity slider pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            val effectivePercent = (config.effectiveAlpha() * 100f).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ctx.getString(R.string.label_bg_opacity),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = cs.secondaryContainer,
                                ) {
                                    Text(
                                        text = "$effectivePercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Slider(
                                value = effectivePercent.toFloat(),
                                onValueChange = { value ->
                                    val rounded = ((value / 5f).roundToInt() * 5).coerceIn(20, 100)
                                    onUpdateConfig { it.copy(backgroundAlphaPercent = rounded) }
                                },
                                valueRange = 20f..100f,
                                steps = 15,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ThemeGridTile(
    style: WidgetThemeStyle,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val p = remember(style, ctx.resources.configuration.uiMode) {
        CalendarWidgetPaletteResolver.resolve(
            ctx,
            WidgetConfig(
                themeStyle = style,
                backgroundAlphaPercent = if (style == WidgetThemeStyle.TRANSLUCENT_GLASS) 68 else 100,
            ),
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) cs.secondaryContainer else cs.surface,
        border = if (selected) BorderStroke(2.dp, cs.primary) else null,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Miniature visual calendar preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(p.bodyBg)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Mini header band
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .let { if (p.hasDistinctHeaderBand) it.background(Color(p.headerBg)) else it }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(p.headerTitle).copy(alpha = 0.85f)),
                        )
                        if (!p.overlappingFab) {
                            ExpressiveOrganicBadge(
                                shapeKind = ExpressiveBadgeShape.COOKIE,
                                icon = Icons.Rounded.Add,
                                containerColor = Color(p.fabBg),
                                contentColor = Color(p.fabIcon),
                                size = 14.dp,
                                iconSize = 9.dp,
                            )
                        }
                    }

                    // Mini grid dots + today accent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(5) { idx ->
                            val isTodayDot = idx == 2
                            Box(
                                modifier = Modifier
                                    .size(if (isTodayDot) 14.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isTodayDot) Color(p.todayBg)
                                        else Color(p.dayText).copy(alpha = 0.35f)
                                    ),
                            )
                        }
                    }
                }

                // Mini overlapping FAB indicator for Month Classic M3 / AMOLED
                if (p.overlappingFab) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 8.dp)
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(Color(p.fabBg)),
                    )
                }

                // Selected indicator badge placed cleanly in bottom-end of preview so full title fits
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(16.dp),
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) cs.onSecondaryContainer else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) cs.onSecondaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
