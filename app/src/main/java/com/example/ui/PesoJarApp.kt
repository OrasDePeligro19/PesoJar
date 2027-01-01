package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.domain.CalendarDayItem
import com.example.domain.CalendarMath
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CatchUpHelperSheet
import com.example.ui.screens.DayDetailSheet
import com.example.ui.screens.DepositHistorySheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JarsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShufflePoolSheet
import com.example.ui.screens.SmartMatchSheet
import com.example.ui.screens.WelcomeLandingScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(AppTab.CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    NavDestination(AppTab.INSIGHTS, R.string.nav_insights, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_insights"),
    NavDestination(AppTab.JARS, R.string.nav_jars, Icons.Rounded.Savings, Icons.Outlined.Savings, "nav_jars"),
    NavDestination(AppTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun PesoJarApp(viewModel: PesoJarViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val confettiBurstKey by viewModel.confettiBurstKey.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showWelcome by rememberSaveable { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(AppTab.CALENDAR) }
    var selectedDayForSheet by remember { mutableStateOf<CalendarDayItem?>(null) }
    var showCatchUpSheet by remember { mutableStateOf(false) }
    var showSmartMatchSheet by remember { mutableStateOf(false) }
    var showShuffleSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    BackHandler(enabled = !showWelcome && currentTab != AppTab.CALENDAR) {
        currentTab = AppTab.CALENDAR
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiSnackbarEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiSnackbarEvent.RankUp -> {
                    snackbarHostState.showSnackbar(
                        message = "Rank Up! You reached ${event.newRank.title}!",
                        duration = SnackbarDuration.Long
                    )
                }
                is UiSnackbarEvent.DayRemoved -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Unmarked ${event.dateLabel}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoRemove(event.checkIn)
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = showWelcome,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "welcome_transition"
        ) { showingWelcome ->
            val readyState = uiState as? PesoJarUiState.Ready
            if (showingWelcome && readyState != null) {
                WelcomeLandingScreen(
                    state = readyState,
                    onEnterApp = { showWelcome = false },
                    onSaveTodayAndEnter = {
                        viewModel.toggleDay(
                            jar = readyState.activeJar,
                            dayOfYear = readyState.today.dayOfYear,
                            dateLabel = readyState.today.shortLabel
                        )
                        showWelcome = false
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navDestinations.forEach { dest ->
                                        val selected = currentTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = dest.tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        when (val current = uiState) {
                            is PesoJarUiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            is PesoJarUiState.Ready -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useRail) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                        ) {
                                            Spacer(Modifier.weight(1f))
                                            navDestinations.forEach { dest ->
                                                val selected = currentTab == dest.tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { currentTab = dest.tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = stringResource(dest.labelRes)
                                                        )
                                                    },
                                                    label = { Text(stringResource(dest.labelRes)) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                                    ),
                                                    modifier = Modifier.testTag(dest.testTag)
                                                )
                                            }
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        Crossfade(
                                            targetState = currentTab,
                                            label = "tab_crossfade"
                                        ) { tab ->
                                            when (tab) {
                                                AppTab.CALENDAR -> CalendarScreen(
                                                    state = current,
                                                    onSelectJar = viewModel::selectJar,
                                                    onOpenJarsTab = { currentTab = AppTab.JARS },
                                                    onShiftMonth = viewModel::shiftMonth,
                                                    onJumpToToday = viewModel::jumpToToday,
                                                    onQuickSaveToday = {
                                                        viewModel.toggleDay(
                                                            jar = current.activeJar,
                                                            dayOfYear = current.today.dayOfYear,
                                                            dateLabel = current.today.shortLabel
                                                        )
                                                    },
                                                    onToggleDay = { item ->
                                                        viewModel.toggleDay(
                                                            jar = current.activeJar,
                                                            dayOfYear = item.dayOfYear,
                                                            dateLabel = item.date.shortLabel
                                                        )
                                                    },
                                                    onEditDay = { item -> selectedDayForSheet = item },
                                                    onOpenCatchUp = { showCatchUpSheet = true },
                                                    onOpenSmartMatch = { showSmartMatchSheet = true },
                                                    onOpenShuffleBoard = { showShuffleSheet = true },
                                                    onOpenHistory = { showHistorySheet = true },
                                                    onShareCard = { viewModel.shareMilestoneCard(current.analytics) },
                                                    contentPadding = innerPadding
                                                )

                                                AppTab.INSIGHTS -> InsightsScreen(
                                                    state = current,
                                                    onShareCard = { viewModel.shareMilestoneCard(current.analytics) },
                                                    onOpenHistory = { showHistorySheet = true },
                                                    contentPadding = innerPadding
                                                )

                                                AppTab.JARS -> JarsScreen(
                                                    state = current,
                                                    onSelectJar = { jarId ->
                                                        viewModel.selectJar(jarId)
                                                        currentTab = AppTab.CALENDAR
                                                    },
                                                    onCreateJar = viewModel::createJar,
                                                    onUpdateJar = viewModel::updateJar,
                                                    onDeleteJar = viewModel::deleteJar,
                                                    contentPadding = innerPadding
                                                )

                                                AppTab.SETTINGS -> SettingsScreen(
                                                    state = current,
                                                    onToggleReminder = { enabled ->
                                                        viewModel.setReminderEnabled(
                                                            enabled = enabled,
                                                            hour = current.preferences.reminderHour,
                                                            minute = current.preferences.reminderMinute
                                                        )
                                                    },
                                                    onChangeReminderTime = { h, m ->
                                                        viewModel.setReminderTime(
                                                            hour = h,
                                                            minute = m,
                                                            currentlyEnabled = current.preferences.reminderEnabled
                                                        )
                                                    },
                                                    onChangeReminderMode = viewModel::setReminderMode,
                                                    onSendTestNotification = viewModel::sendTestNotification,
                                                    onToggleWeeklyRecap = viewModel::setWeeklyRecapEnabled,
                                                    onSendWeeklyRecapPreview = viewModel::sendWeeklyRecapPreview,
                                                    onChangeThemeMode = viewModel::setThemeMode,
                                                    isCheckingUpdate = isCheckingUpdate,
                                                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                                    contentPadding = innerPadding
                                                )
                                            }
                                        }
                                    }
                                }

                                val sheetDay = selectedDayForSheet
                                if (sheetDay != null) {
                                    DayDetailSheet(
                                        item = sheetDay,
                                        totalDaysInYear = current.analytics.totalDaysInYear,
                                        availableFreezes = current.analytics.freezeStatus.availableTokens,
                                        onDismiss = { selectedDayForSheet = null },
                                        onSave = { amount, note ->
                                            viewModel.saveCustomDay(
                                                jar = current.activeJar,
                                                dayOfYear = sheetDay.dayOfYear,
                                                dateLabel = sheetDay.date.shortLabel,
                                                amount = amount,
                                                note = note
                                            )
                                        },
                                        onRemove = {
                                            viewModel.removeDay(
                                                jar = current.activeJar,
                                                dayOfYear = sheetDay.dayOfYear,
                                                dateLabel = sheetDay.date.shortLabel
                                            )
                                        },
                                        onApplyFreeze = {
                                            viewModel.applyStreakFreeze(
                                                jarId = current.activeJar.id,
                                                dayOfYear = sheetDay.dayOfYear,
                                                dateLabel = sheetDay.date.shortLabel
                                            )
                                        },
                                        onRemoveFreeze = {
                                            viewModel.removeStreakFreeze(
                                                jarId = current.activeJar.id,
                                                dayOfYear = sheetDay.dayOfYear,
                                                dateLabel = sheetDay.date.shortLabel
                                            )
                                        }
                                    )
                                }

                                if (showCatchUpSheet) {
                                    CatchUpHelperSheet(
                                        plan = current.analytics.catchUpPlan,
                                        freezeStatus = current.analytics.freezeStatus,
                                        onDismiss = { showCatchUpSheet = false },
                                        onCatchUpSelected = { days ->
                                            viewModel.catchUpDays(current.activeJar, days)
                                        },
                                        onFreezeDay = { dayOfYear, label ->
                                            viewModel.applyStreakFreeze(current.activeJar.id, dayOfYear, label)
                                        }
                                    )
                                }

                                if (showSmartMatchSheet) {
                                    SmartMatchSheet(
                                        candidates = current.analytics.matchCandidates,
                                        onDismiss = { showSmartMatchSheet = false },
                                        onApplyMatch = { days ->
                                            viewModel.catchUpDays(current.activeJar, days, note = "Smart match")
                                        }
                                    )
                                }

                                if (showShuffleSheet) {
                                    ShufflePoolSheet(
                                        jar = current.activeJar,
                                        savedDays = current.savedDayNumbers,
                                        onToggleDayNumber = { dayNum ->
                                            val date = CalendarMath.fromDayOfYear(current.activeJar.year, dayNum)
                                            viewModel.toggleDay(current.activeJar, dayNum, date.shortLabel)
                                        },
                                        onDismiss = { showShuffleSheet = false }
                                    )
                                }

                                if (showHistorySheet) {
                                    DepositHistorySheet(
                                        jarYear = current.activeJar.year,
                                        checkIns = current.activeCheckIns,
                                        onEditEntry = { item -> selectedDayForSheet = item },
                                        onDismiss = { showHistorySheet = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global confetti coin burst on deposits, smart matches, catch-ups & rank ups!
        ConfettiOverlay(burstKey = confettiBurstKey)

        // Show update pop-up once inside the app so Pip's landing greeting stays clean
        val updateInfo = availableUpdate
        if (!showWelcome && updateInfo != null) {
            UpdateAvailableDialog(
                currentVersionName = BuildConfig.VERSION_NAME,
                updateInfo = updateInfo,
                onUpdateNow = { viewModel.openUpdateDownload(updateInfo) },
                onDismiss = viewModel::dismissUpdatePopup
            )
        }
    }
}
