package com.example.ui.navigation

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.util.SimpleDate
import com.example.domain.ReminderPlanEngine
import com.example.ui.components.AutoAlarmConsentDialog
import com.example.ui.model.AppRoute
import com.example.ui.model.ScheduleTab
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NextWeekOverviewScreen
import com.example.ui.screens.OcrImportScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.ClassWakeUiState
import com.example.ui.viewmodel.ClassWakeViewModel

const val ROUTE_OCR_IMPORT = "ocr_import"
const val ROUTE_NEXT_WEEK_OVERVIEW = "next_week_overview"

private data class NavTabItem(
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavTabItem(AppRoute.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(AppRoute.SCHEDULE, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavTabItem(AppRoute.ALARMS, Icons.Filled.Alarm, Icons.Outlined.Alarm),
    NavTabItem(AppRoute.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun ClassWakeApp(
    uiState: ClassWakeUiState,
    viewModel: ClassWakeViewModel,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    var showImportPermissions by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndSync(silent = true)
    }

    val openNotificationSettings: () -> Unit = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    val navigateToTab: (AppRoute) -> Unit = { target ->
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(uiState.pendingReminderNav) {
        val request = uiState.pendingReminderNav ?: return@LaunchedEffect
        when (request.target) {
            ReminderPlanEngine.TARGET_IMPORT -> navController.navigate(ROUTE_OCR_IMPORT) { launchSingleTop = true }
            ReminderPlanEngine.TARGET_TOMORROW -> {
                val targetDate = request.dateIso?.let { SimpleDate.parseIso(it) }
                    ?: uiState.today.plusDays(1)
                viewModel.selectDate(targetDate)
                viewModel.selectScheduleTab(ScheduleTab.DAY)
                navigateToTab(AppRoute.SCHEDULE)
            }
            ReminderPlanEngine.TARGET_NEXT_WEEK -> {
                navController.navigate(ROUTE_NEXT_WEEK_OVERVIEW) {
                    launchSingleTop = true
                }
            }
        }
        viewModel.consumeReminderNav()
    }

    val isFullScreenSubRoute = currentDestination?.route == ROUTE_OCR_IMPORT ||
        currentDestination?.route == ROUTE_NEXT_WEEK_OVERVIEW

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail && !isFullScreenSubRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 3.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.route.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.route.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.route.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && !isFullScreenSubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 12.dp)
                                    .size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = stringResource(R.string.cd_brand_logo),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        },
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.route.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.route.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("rail_tab_${item.route.route}"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.HOME.route,
                    enterTransition = { fadeIn(animationSpec = tween(220)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppRoute.HOME.route) {
                        HomeScreen(
                            uiState = uiState,
                            onNavigateToSchedule = { navigateToTab(AppRoute.SCHEDULE) },
                            onNavigateToAlarms = { navigateToTab(AppRoute.ALARMS) },
                            onNavigateToSettings = { navigateToTab(AppRoute.SETTINGS) },
                            onLoadSampleTimetable = viewModel::loadSampleTimetable,
                        )
                    }
                    composable(AppRoute.SCHEDULE.route) {
                        ScheduleScreen(
                            uiState = uiState,
                            onSelectDate = viewModel::selectDate,
                            onShiftWeek = viewModel::shiftWeek,
                            onJumpToToday = viewModel::jumpToToday,
                            onSelectTab = viewModel::selectScheduleTab,
                            onSaveClass = viewModel::saveClass,
                            onDeleteClass = viewModel::deleteClass,
                            onSaveHoliday = viewModel::saveHoliday,
                            onDeleteHoliday = viewModel::deleteHoliday,
                            onSaveMakeup = viewModel::saveMakeup,
                            onSetMakeupConfirmed = viewModel::setMakeupConfirmed,
                            onDeleteMakeup = viewModel::deleteMakeup,
                            onLoadSampleTimetable = viewModel::loadSampleTimetable,
                            onOpenOcrImport = { navController.navigate(ROUTE_OCR_IMPORT) },
                        )
                    }
                    composable(ROUTE_OCR_IMPORT) {
                        OcrImportScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onConfirmImport = { drafts, start, end ->
                                viewModel.confirmOcrImport(drafts, start, end) {
                                    navController.popBackStack()
                                    showImportPermissions = !uiState.hasExactAlarmPermission ||
                                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission)
                                }
                            },
                        )
                    }
                    composable(AppRoute.ALARMS.route) {
                        AlarmsScreen(
                            uiState = uiState,
                            onToggleAutoAlarm = viewModel::setAutoAlarmEnabled,
                            onRefreshPermissions = { viewModel.refreshPermissionsAndSync(silent = true) },
                            onSaveOverride = viewModel::saveAlarmOverride,
                            onResetOverride = viewModel::resetAlarmOverride,
                            onSuppressAlarm = viewModel::suppressAlarm,
                            onUnsuppressAlarm = viewModel::unsuppressAlarm,
                            onLoadSampleTimetable = viewModel::loadSampleTimetable,
                            onNavigateToSchedule = { navigateToTab(AppRoute.SCHEDULE) },
                        )
                    }
                    composable(ROUTE_NEXT_WEEK_OVERVIEW) {
                        val overview = uiState.nextWeekOverview ?: remember(
                            uiState.today,
                            uiState.semesterConfig,
                            uiState.campuses,
                            uiState.classes,
                            uiState.holidays,
                            uiState.makeupClasses,
                            uiState.wakeProfile,
                        ) {
                            ReminderPlanEngine.buildNextWeekOverview(
                                fromDate = uiState.today,
                                semester = uiState.semesterConfig,
                                campuses = uiState.campuses,
                                classes = uiState.classes,
                                holidays = uiState.holidays,
                                makeups = uiState.makeupClasses,
                                wakeProfile = uiState.wakeProfile,
                            )
                        }
                        NextWeekOverviewScreen(
                            overview = overview,
                            onBack = { navController.popBackStack() },
                            onOpenDaySchedule = { date ->
                                viewModel.selectDate(date)
                                viewModel.selectScheduleTab(ScheduleTab.DAY)
                                navigateToTab(AppRoute.SCHEDULE)
                            },
                            onEditClasses = {
                                viewModel.selectScheduleTab(ScheduleTab.CLASSES)
                                navigateToTab(AppRoute.SCHEDULE)
                            },
                            onImport = { navController.navigate(ROUTE_OCR_IMPORT) },
                            onEditEvents = {
                                viewModel.selectScheduleTab(ScheduleTab.EVENTS)
                                navigateToTab(AppRoute.SCHEDULE)
                            },
                        )
                    }
                    composable(AppRoute.SETTINGS.route) {
                        SettingsScreen(
                            uiState = uiState,
                            onSelectTheme = viewModel::setThemeMode,
                            onToggleAutoAlarm = viewModel::setAutoAlarmEnabled,
                            onToggleMathChallenge = viewModel::setMathChallengeEnabled,
                            onToggleEveningReminder = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setEveningReminderEnabled(enabled)
                            },
                            onChangeEveningTime = viewModel::setEveningReminderTime,
                            onToggleWeeklyReminder = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setWeeklyReminderEnabled(enabled)
                            },
                            onChangeWeeklyTime = viewModel::setWeeklyReminderTime,
                            onSaveChecklist = viewModel::saveSubjectChecklist,
                            onDeleteChecklist = viewModel::deleteSubjectChecklist,
                            onBuildEveningPreview = viewModel::buildEveningPreview,
                            onOpenNextWeekOverview = {
                                navController.navigate(ROUTE_NEXT_WEEK_OVERVIEW) {
                                    launchSingleTop = true
                                }
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openNotificationSettings()
                                }
                            },
                            onOpenNotificationSettings = openNotificationSettings,
                            onSaveSemester = viewModel::saveSemesterConfig,
                            onSaveCampus = viewModel::saveCampus,
                            onDeleteCampus = viewModel::deleteCampus,
                            onAdjustPrepMinutes = viewModel::adjustPrepMinutes,
                            onAdjustDefaultCommuteMinutes = viewModel::adjustDefaultCommuteMinutes,
                            onAdjustSafetyBufferMinutes = viewModel::adjustSafetyBufferMinutes,
                            onLoadSampleTimetable = viewModel::loadSampleTimetable,
                            onClearAllTimetable = viewModel::clearAllTimetable,
                        )
                    }
                }
            }
        }
    }

    if (showImportPermissions) {
        val needsNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission
        if (!needsNotifications && uiState.hasExactAlarmPermission) {
            LaunchedEffect(Unit) { showImportPermissions = false }
        } else {
            AlertDialog(
                onDismissRequest = { showImportPermissions = false },
                title = { Text(stringResource(R.string.import_permission_title)) },
                text = { Text(stringResource(R.string.import_permission_desc)) },
                confirmButton = {
                    TextButton(onClick = {
                        if (needsNotifications) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(com.example.alarm.AlarmPermissionHelper.buildExactAlarmSettingsIntent(context))
                        }
                    }) { Text(stringResource(R.string.action_grant_permission)) }
                },
                dismissButton = {
                    TextButton(onClick = { showImportPermissions = false }) { Text(stringResource(R.string.action_later)) }
                },
            )
        }
    }

    if (uiState.showConsentDialog) {
        AutoAlarmConsentDialog(
            upcomingAlarms = uiState.plannedAlarms.filter { !it.isSuppressed },
            hasExactAlarmPermission = uiState.hasExactAlarmPermission,
            onDismiss = viewModel::dismissConsentDialog,
            onEnableAutoAlarm = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.setAutoAlarmEnabled(true)
            },
        )
    }
}
