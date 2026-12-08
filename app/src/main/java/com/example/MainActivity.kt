package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TimetableSessionEntity
import com.example.notifications.NotificationHelper
import com.example.ui.components.AddEditSessionSheet
import com.example.ui.components.AddEditTaskSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiPlannerScreen
import com.example.ui.screens.CalendarTimetableScreen
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ProfileAnalyticsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.state.StudyFlowViewModel
import com.example.ui.theme.StudyFlowTheme
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val PLANNER = "planner"
    const val CALENDAR = "calendar"
    const val PROFILE = "profile"
    const val ASSISTANT = "assistant"
    const val TIMER = "timer"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(Routes.TASKS, R.string.nav_tasks, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_tasks"),
    BottomNavTab(Routes.PLANNER, R.string.nav_planner, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_planner"),
    BottomNavTab(Routes.CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    BottomNavTab(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudyFlowViewModel = viewModel(factory = StudyFlowViewModel.Factory)
            val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()

            StudyFlowTheme(themeMode = userPrefs.themeMode) {
                StudyFlowAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StudyFlowAppShell(viewModel: StudyFlowViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val savedPlans by viewModel.savedPlans.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDayOfWeek.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val plannerState by viewModel.plannerState.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTaskEntity?>(null) }

    var showSessionSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<TimetableSessionEntity?>(null) }
    var sessionSheetIsBreak by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomChrome = currentRoute in bottomTabs.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openFocusTimer(subject: String, title: String) {
        viewModel.setTimerContext(subject, title)
        navController.navigate(Routes.TIMER)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomChrome) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBottomChrome) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.ASSISTANT) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("floating_ai_assistant_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = stringResource(R.string.ai_assistant_fab_desc)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeDashboardScreen(
                    userPrefs = userPrefs,
                    metrics = metrics,
                    tasks = tasks,
                    onToggleTask = { viewModel.toggleTaskCompleted(it) },
                    onOpenTasks = { navigateTopLevel(Routes.TASKS) },
                    onOpenAddTask = {
                        editingTask = null
                        showTaskSheet = true
                    },
                    onOpenPlanner = { navigateTopLevel(Routes.PLANNER) },
                    onOpenTimer = { subj, title -> openFocusTimer(subj, title) },
                    onOpenCalendar = { navigateTopLevel(Routes.CALENDAR) },
                    onOpenAnalytics = { navigateTopLevel(Routes.PROFILE) }
                )
            }

            composable(Routes.TASKS) {
                TasksScreen(
                    tasks = tasks,
                    onAddTaskClick = {
                        editingTask = null
                        showTaskSheet = true
                    },
                    onEditTaskClick = { task ->
                        editingTask = task
                        showTaskSheet = true
                    },
                    onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onStartFocus = { subj, title -> openFocusTimer(subj, title) }
                )
            }

            composable(Routes.PLANNER) {
                AiPlannerScreen(
                    plannerState = plannerState,
                    savedPlans = savedPlans,
                    defaultInstitution = userPrefs.institution,
                    onGeneratePlan = { viewModel.generateStudyPlan(it) },
                    onApplyToTimetable = { plan ->
                        viewModel.applyGeneratedPlanToTimetable(plan)
                        navigateTopLevel(Routes.CALENDAR)
                    },
                    onDeletePlan = { viewModel.deleteSavedPlan(it) }
                )
            }

            composable(Routes.CALENDAR) {
                CalendarTimetableScreen(
                    selectedDayOfWeek = selectedDay,
                    allSessions = sessions,
                    onSelectDay = { viewModel.selectDayOfWeek(it) },
                    onAddSessionClick = { isBreak ->
                        editingSession = null
                        sessionSheetIsBreak = isBreak
                        showSessionSheet = true
                    },
                    onEditSessionClick = { session ->
                        editingSession = session
                        sessionSheetIsBreak = session.isBreak
                        showSessionSheet = true
                    },
                    onDeleteSession = { viewModel.deleteSession(it) },
                    onMoveSession = { sessionId, moveUp ->
                        viewModel.moveSession(selectedDay, sessionId, moveUp)
                    },
                    onAutoOrganizeDay = { viewModel.autoOrganizeDay(selectedDay) },
                    onStartTimer = { subj, title -> openFocusTimer(subj, title) }
                )
            }

            composable(Routes.PROFILE) {
                ProfileAnalyticsScreen(
                    userPrefs = userPrefs,
                    metrics = metrics,
                    tasks = tasks,
                    focusSessions = focusSessions,
                    buildChartSeries = viewModel::buildChartSeries,
                    buildSubjectPerformance = viewModel::buildSubjectPerformance,
                    onUpdateProfile = { name, email, inst, goal, targetHrs ->
                        viewModel.updateProfile(name, email, inst, goal, targetHrs)
                    },
                    onUpdateTheme = { viewModel.updateThemeMode(it) },
                    onUpdateReminders = { daily, hr, min, exam ->
                        viewModel.updateReminderSettings(daily, hr, min, exam)
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            composable(Routes.TIMER) {
                FocusTimerScreen(
                    timerState = timerState,
                    recentSessions = focusSessions,
                    onBack = { navController.popBackStack() },
                    onSelectMode = { mode, customMins -> viewModel.selectTimerMode(mode, customMins) },
                    onUpdateContext = { subj, title -> viewModel.setTimerContext(subj, title) },
                    onStartPause = {
                        viewModel.startOrPauseTimer { title, mins ->
                            NotificationHelper.showNotification(
                                context = context,
                                notificationId = 9010,
                                title = "Focus Session Complete!",
                                message = "Logged ${mins}m for \"$title\". Great work!"
                            )
                        }
                    },
                    onReset = { viewModel.resetTimer() },
                    onCompleteEarly = {
                        viewModel.completeTimerEarly { title, mins ->
                            NotificationHelper.showNotification(
                                context = context,
                                notificationId = 9011,
                                title = "Study Session Logged",
                                message = "Saved ${mins}m on \"$title\"."
                            )
                        }
                    }
                )
            }

            composable(Routes.ASSISTANT) {
                AiAssistantScreen(
                    messages = chatMessages,
                    assistantState = assistantState,
                    onBack = { navController.popBackStack() },
                    onSendMessage = { prompt, mode -> viewModel.sendAssistantMessage(prompt, mode) },
                    onClearChat = { viewModel.clearAssistantChat() }
                )
            }
        }
    }

    if (showTaskSheet) {
        AddEditTaskSheet(
            existingTask = editingTask,
            onDismiss = { showTaskSheet = false },
            onSave = { id, title, subject, desc, priority, deadline, estMins, reminder, isComp, compAt ->
                viewModel.saveTask(
                    id = id,
                    title = title,
                    subject = subject,
                    description = desc,
                    priority = priority,
                    deadlineMillis = deadline,
                    estimatedMinutes = estMins,
                    reminderEnabled = reminder,
                    isCompleted = isComp,
                    completedAtMillis = compAt
                )
                showTaskSheet = false
            }
        )
    }

    if (showSessionSheet) {
        AddEditSessionSheet(
            dayOfWeek = selectedDay,
            existingSession = editingSession,
            initialIsBreak = sessionSheetIsBreak,
            onDismiss = { showSessionSheet = false },
            onSave = { id, day, title, subject, start, end, isBreak, reminder ->
                viewModel.saveTimetableSession(
                    id = id,
                    dayOfWeek = day,
                    title = title,
                    subject = subject,
                    startMinutes = start,
                    endMinutes = end,
                    isBreak = isBreak,
                    reminderEnabled = reminder
                )
                showSessionSheet = false
            }
        )
    }
}
