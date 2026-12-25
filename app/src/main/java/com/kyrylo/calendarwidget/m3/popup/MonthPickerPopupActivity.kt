package com.kyrylo.calendarwidget.m3.popup

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kyrylo.calendarwidget.m3.CalendarWidgetApp
import com.kyrylo.calendarwidget.m3.MainActivity
import com.kyrylo.calendarwidget.m3.R
import com.kyrylo.calendarwidget.m3.data.CalendarIntents
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.model.GlobalSettings
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.theme.CalendarM3ExpressiveTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * Translucent M3 Expressive Month/Year switcher opened by tapping the month name on the widget.
 * Keeps the widget header completely clean (zero arrows on the widget itself).
 */
class MonthPickerPopupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = applicationContext as CalendarWidgetApp
        val repo = app.container.repository
        val widgetId = intent.getIntExtra(CalendarIntents.EXTRA_WIDGET_ID, WidgetConfig.DEFAULT_TEMPLATE_ID)

        setContent {
            val today = remember { LocalDate.now() }
            val currentYearMonth = remember { YearMonth.from(today) }
            var globalSettings by remember { mutableStateOf(GlobalSettings()) }
            var selectedMonth by remember { mutableStateOf(currentYearMonth) }
            var pickerYear by remember { mutableIntStateOf(currentYearMonth.year) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                val snapshot = repo.preferencesStore.getSnapshot()
                globalSettings = snapshot.globalSettings
                val cfg = repo.preferencesStore.getWidgetConfig(widgetId)
                selectedMonth = cfg.resolveDisplayedMonth(today)
                pickerYear = selectedMonth.year
            }

            val localizedCtx = remember(globalSettings.language) {
                LocaleHelper.localizedContext(this, globalSettings.language)
            }
            val locale = remember(globalSettings.language) {
                LocaleHelper.resolveLocale(globalSettings.language)
            }

            CompositionLocalProvider(LocalContext provides localizedCtx) {
                CalendarM3ExpressiveTheme {
                    MonthPickerDialogContent(
                        pickerYear = pickerYear,
                        selectedMonth = selectedMonth,
                        actualCurrentMonth = currentYearMonth,
                        locale = locale,
                        onPrevYear = { pickerYear -= 1 },
                        onNextYear = { pickerYear += 1 },
                        onSelectMonth = { target ->
                            scope.launch {
                                val storedValue = if (target == currentYearMonth) null else target.toString()
                                repo.updateWidgetConfigAndRefresh(widgetId) { cfg ->
                                    cfg.copy(displayedYearMonth = storedValue)
                                }
                                finish()
                            }
                        },
                        onJumpToday = {
                            scope.launch {
                                repo.updateWidgetConfigAndRefresh(widgetId) { cfg ->
                                    cfg.copy(displayedYearMonth = null)
                                }
                                finish()
                            }
                        },
                        onOpenSettings = {
                            val intent = Intent(this, MainActivity::class.java).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            }
                            startActivity(intent)
                            finish()
                        },
                        onDismiss = { finish() },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthPickerDialogContent(
    pickerYear: Int,
    selectedMonth: YearMonth,
    actualCurrentMonth: YearMonth,
    locale: Locale,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onJumpToday: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp),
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
                // Year stepper header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalIconButton(onClick = onPrevYear) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = ctx.getString(R.string.cd_prev_year))
                    }
                    Text(
                        text = pickerYear.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    FilledTonalIconButton(onClick = onNextYear) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = ctx.getString(R.string.cd_next_year))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 4 rows x 3 months expressive pill grid
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (col in 0 until 3) {
                            val monthNum = row * 3 + col + 1
                            val candidate = YearMonth.of(pickerYear, monthNum)
                            val isSelected = candidate == selectedMonth
                            val isActualNow = candidate == actualCurrentMonth

                            Surface(
                                onClick = { onSelectMonth(candidate) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isActualNow -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (isActualNow && !isSelected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                            ) {
                                Text(
                                    text = LocaleHelper.formatMonthShortName(monthNum, locale),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isActualNow -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                )
                            }
                        }
                    }
                    if (row < 3) Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onJumpToday,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(ctx.getString(R.string.rel_today))
                    }
                    FilledTonalIconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = ctx.getString(R.string.cd_open_settings),
                        )
                    }
                }
            }
        }
    }
}
