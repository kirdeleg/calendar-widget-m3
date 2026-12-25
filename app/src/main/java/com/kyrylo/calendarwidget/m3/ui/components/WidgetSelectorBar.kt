package com.kyrylo.calendarwidget.m3.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.MainUiState

fun formatWidgetDisplayName(
    context: android.content.Context,
    widgetId: Int,
    placedIds: List<Int>,
    configs: Map<Int, WidgetConfig>,
): String {
    if (widgetId == WidgetConfig.DEFAULT_TEMPLATE_ID || placedIds.isEmpty()) {
        return context.getString(R.string.widget_template_name)
    }
    val custom = configs[widgetId]?.customLabel?.trim()
    if (!custom.isNullOrEmpty()) return custom
    val index = placedIds.indexOf(widgetId).takeIf { it >= 0 }?.plus(1) ?: widgetId
    return context.getString(R.string.widget_slot_name, index)
}

/**
 * Compact, non-intrusive single-row pill strip shown under the TopAppBar whenever 1+ widgets
 * are placed on the home screen — one independent section chip per placed widget.
 */
@Composable
fun CompactWidgetSwitcherStrip(
    uiState: MainUiState,
    onSelectWidget: (Int) -> Unit,
    onPinWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val placed = uiState.placedWidgetIds
    if (placed.isEmpty()) return

    val ctx = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        placed.forEachIndexed { idx, id ->
            val selected = uiState.selectedWidgetId == id
            val label = uiState.widgetConfigs[id]?.customLabel?.takeIf { it.isNotBlank() }
                ?: ctx.getString(R.string.widget_slot_name, idx + 1)
            FilterChip(
                selected = selected,
                onClick = { onSelectWidget(id) },
                label = { Text(label) },
                leadingIcon = {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Widgets,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
        AssistChip(
            onClick = onPinWidget,
            label = { Text(ctx.getString(R.string.action_to_home_screen)) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
    }
}
