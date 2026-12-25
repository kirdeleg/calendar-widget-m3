package com.kyrylo.calendarwidget.m3

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyrylo.calendarwidget.m3.data.LocaleHelper
import com.kyrylo.calendarwidget.m3.data.model.AppLanguage
import com.kyrylo.calendarwidget.m3.data.model.WidgetConfig
import com.kyrylo.calendarwidget.m3.ui.MainUiState
import com.kyrylo.calendarwidget.m3.ui.MainViewModel
import com.kyrylo.calendarwidget.m3.ui.components.CompactWidgetSwitcherStrip
import com.kyrylo.calendarwidget.m3.ui.screens.CalendarsScreen
import com.kyrylo.calendarwidget.m3.ui.screens.SettingsScreen
import com.kyrylo.calendarwidget.m3.ui.screens.WidgetThemesScreen
import com.kyrylo.calendarwidget.m3.ui.theme.CalendarM3ExpressiveTheme
import com.kyrylo.calendarwidget.m3.widget.CalendarWidgetReceiver
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var configureWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureFlow: Boolean = false

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshEnvironment()
        viewModel.refreshAllWidgets()
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshEnvironment()
        viewModel.refreshAllWidgets()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val localizedCtx = remember(uiState.globalSettings.language) {
                LocaleHelper.localizedContext(this, uiState.globalSettings.language)
            }

            CompositionLocalProvider(LocalContext provides localizedCtx) {
                CalendarM3ExpressiveTheme {
                    CalendarCompanionScaffold(
                        uiState = uiState,
                        isConfigureFlow = isConfigureFlow,
                        onFinishConfigure = { finishConfigureSuccess() },
                        onSelectWidget = { viewModel.selectWidgetId(it) },
                        onPinWidget = { requestPinCalendarWidget(localizedCtx) },
                        onUpdateConfig = { viewModel.updateActiveWidget(it) },
                        onRequestCalendarPermission = {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onToggleCalendar = { id, enabled ->
                            viewModel.toggleCalendarForActiveWidget(id, enabled)
                        },
                        onSelectLanguage = { lang -> viewModel.setAppLanguage(lang) },
                        onSelectPreferredCalendarApp = { pkg -> viewModel.setPreferredCalendarPackage(pkg) },
                        onRefreshAllWidgets = { viewModel.refreshAllWidgets() },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        val focusId = configureWidgetId.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID && it > 0 }
        viewModel.refreshEnvironment(focusWidgetId = focusId)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val incomingId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureFlow = intent?.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE &&
            incomingId != AppWidgetManager.INVALID_APPWIDGET_ID

        if (incomingId != AppWidgetManager.INVALID_APPWIDGET_ID && incomingId > 0) {
            configureWidgetId = incomingId
            if (isConfigureFlow) {
                setResult(
                    RESULT_OK,
                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, incomingId),
                )
            }
            viewModel.refreshEnvironment(focusWidgetId = incomingId)
        }
    }

    private fun finishConfigureSuccess() {
        if (configureWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, configureWidgetId),
            )
        }
        viewModel.refreshAllWidgets()
        finish()
    }

    private fun requestPinCalendarWidget(localizedCtx: android.content.Context): String {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            return localizedCtx.getString(R.string.pin_widget_unsupported)
        }
        val provider = ComponentName(this, CalendarWidgetReceiver::class.java)
        manager.requestPinAppWidget(provider, null, null)
        return localizedCtx.getString(R.string.pin_widget_sent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarCompanionScaffold(
    uiState: MainUiState,
    isConfigureFlow: Boolean,
    onFinishConfigure: () -> Unit,
    onSelectWidget: (Int) -> Unit,
    onPinWidget: () -> String,
    onUpdateConfig: ((WidgetConfig) -> WidgetConfig) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onToggleCalendar: (Long, Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPreferredCalendarApp: (String) -> Unit,
    onRefreshAllWidgets: () -> Unit,
) {
    val ctx = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val title = when (selectedTab) {
        0 -> ctx.getString(R.string.app_name)
        1 -> ctx.getString(R.string.tab_calendars)
        else -> ctx.getString(R.string.tab_settings)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = title) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (isConfigureFlow) {
                ExtendedFloatingActionButton(
                    onClick = onFinishConfigure,
                    icon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                    text = { Text(ctx.getString(R.string.configure_done)) },
                )
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_widget)) },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_calendars)) },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_settings)) },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Compact pinned per-widget section selector (one chip per placed widget)
            CompactWidgetSwitcherStrip(
                uiState = uiState,
                onSelectWidget = onSelectWidget,
                onPinWidget = {
                    val msg = onPinWidget()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
            )

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> WidgetThemesScreen(
                        uiState = uiState,
                        onPinWidget = {
                            val msg = onPinWidget()
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onRefreshWidgets = {
                            onRefreshAllWidgets()
                            scope.launch {
                                snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_widgets_refreshed))
                            }
                        },
                        onUpdateConfig = onUpdateConfig,
                    )

                    1 -> CalendarsScreen(
                        uiState = uiState,
                        onRequestCalendarPermission = onRequestCalendarPermission,
                        onRequestContactsPermission = onRequestContactsPermission,
                        onToggleCalendar = onToggleCalendar,
                        onUpdateConfig = onUpdateConfig,
                    )

                    else -> SettingsScreen(
                        uiState = uiState,
                        onUpdateConfig = onUpdateConfig,
                        onSelectLanguage = onSelectLanguage,
                        onSelectPreferredCalendarApp = onSelectPreferredCalendarApp,
                        onRefreshAllWidgets = {
                            onRefreshAllWidgets()
                            scope.launch {
                                snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_widgets_refreshed))
                            }
                        },
                    )
                }
            }
        }
    }
}
