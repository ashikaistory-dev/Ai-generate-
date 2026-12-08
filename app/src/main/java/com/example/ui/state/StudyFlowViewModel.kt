package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.StudyFlowApplication
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyPlanEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.ThemeMode
import com.example.data.local.TimetableSessionEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserProfilePrefs
import com.example.data.repository.AiStudyRepository
import com.example.data.repository.AssistantMode
import com.example.data.repository.GeneratedStudyPlan
import com.example.data.repository.StudyPlanRequest
import com.example.data.repository.StudyRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class TimerMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15),
    CUSTOM("Custom", 45)
}

enum class AnalyticsRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class ChartBarPoint(
    val label: String,
    val minutes: Int
)

data class SubjectPerformance(
    val subject: String,
    val completedTasks: Int,
    val totalTasks: Int,
    val focusMinutes: Int
)

data class TimerUiState(
    val mode: TimerMode = TimerMode.FOCUS,
    val subject: String = "General Study",
    val taskTitle: String = "Deep Focus Block",
    val customMinutes: Int = 45,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedJustNow: Boolean = false
)

sealed interface PlannerUiState {
    data object Idle : PlannerUiState
    data object Loading : PlannerUiState
    data class Generated(val plan: GeneratedStudyPlan) : PlannerUiState
    data class Error(val message: String) : PlannerUiState
}

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

data class DashboardMetrics(
    val todayTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val pendingTasksCount: Int = 0,
    val dailyProgressPercent: Int = 0,
    val totalStudyHours: Float = 0f,
    val todayFocusMinutes: Int = 0,
    val streakDays: Int = 0,
    val todaySessions: List<TimetableSessionEntity> = emptyList()
)

class StudyFlowViewModel(
    private val studyRepository: StudyRepository,
    private val aiRepository: AiStudyRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val tasks: StateFlow<List<StudyTaskEntity>> = studyRepository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<TimetableSessionEntity>> = studyRepository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPlans: StateFlow<List<StudyPlanEntity>> = studyRepository.allPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = studyRepository.allFocusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = studyRepository.allChatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPrefs: StateFlow<UserProfilePrefs> = userPreferencesRepository.userPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfilePrefs())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        tasks,
        sessions,
        focusSessions
    ) { taskList, sessionList, focusList ->
        computeDashboardMetrics(taskList, sessionList, focusList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _selectedDayOfWeek = MutableStateFlow(currentDayOfWeek1To7())
    val selectedDayOfWeek: StateFlow<Int> = _selectedDayOfWeek.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _plannerState = MutableStateFlow<PlannerUiState>(PlannerUiState.Idle)
    val plannerState: StateFlow<PlannerUiState> = _plannerState.asStateFlow()

    private val _assistantState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val assistantState: StateFlow<AssistantUiState> = _assistantState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var timerJob: Job? = null

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // --- Task Actions ---
    fun saveTask(
        id: Long = 0,
        title: String,
        subject: String,
        description: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        reminderEnabled: Boolean,
        isCompleted: Boolean = false,
        completedAtMillis: Long? = null
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Please enter a task title."
            return
        }
        viewModelScope.launch {
            studyRepository.saveTask(
                StudyTaskEntity(
                    id = id,
                    title = title.trim(),
                    subject = subject.trim().ifEmpty { "General" },
                    description = description.trim(),
                    priority = priority.name,
                    deadlineMillis = deadlineMillis,
                    estimatedMinutes = estimatedMinutes.coerceIn(5, 480),
                    isCompleted = isCompleted,
                    completedAtMillis = completedAtMillis,
                    reminderEnabled = reminderEnabled
                )
            )
            _statusMessage.value = if (id == 0L) "Task saved" else "Task updated"
        }
    }

    fun toggleTaskCompleted(task: StudyTaskEntity) {
        viewModelScope.launch {
            studyRepository.toggleTaskCompletion(task)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            studyRepository.deleteTask(taskId)
            _statusMessage.value = "Task deleted"
        }
    }

    // --- Timetable Actions ---
    fun selectDayOfWeek(day: Int) {
        _selectedDayOfWeek.value = day.coerceIn(1, 7)
    }

    fun saveTimetableSession(
        id: Long = 0,
        dayOfWeek: Int,
        title: String,
        subject: String,
        startMinutes: Int,
        endMinutes: Int,
        isBreak: Boolean,
        reminderEnabled: Boolean
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Session title is required."
            return
        }
        if (endMinutes <= startMinutes) {
            _statusMessage.value = "End time must be after start time."
            return
        }
        viewModelScope.launch {
            studyRepository.saveSession(
                TimetableSessionEntity(
                    id = id,
                    dayOfWeek = dayOfWeek,
                    title = title.trim(),
                    subject = if (isBreak) "Break" else subject.trim().ifEmpty { "Study" },
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    isBreak = isBreak,
                    reminderEnabled = reminderEnabled
                )
            )
            _statusMessage.value = "Timetable updated"
        }
    }

    fun moveSession(dayOfWeek: Int, sessionId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            studyRepository.moveSession(dayOfWeek, sessionId, moveUp)
        }
    }

    fun autoOrganizeDay(dayOfWeek: Int) {
        viewModelScope.launch {
            studyRepository.autoOrganizeDay(dayOfWeek)
            _statusMessage.value = "Timetable auto-organized"
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            studyRepository.deleteSession(sessionId)
            _statusMessage.value = "Session removed"
        }
    }

    // --- AI Planner Actions ---
    fun generateStudyPlan(request: StudyPlanRequest) {
        if (request.institutionLevel.isBlank() || request.subjectsAndChapters.isBlank()) {
            _plannerState.value = PlannerUiState.Error("Please fill in your Class/Level and Subjects.")
            return
        }
        if (request.availableHoursPerDay <= 0f) {
            _plannerState.value = PlannerUiState.Error("Please choose at least 1 study hour per day.")
            return
        }
        viewModelScope.launch {
            _plannerState.value = PlannerUiState.Loading
            val result = aiRepository.generateStudyPlan(request)
            result.onSuccess { generated ->
                _plannerState.value = PlannerUiState.Generated(generated)
                studyRepository.saveStudyPlan(
                    StudyPlanEntity(
                        institutionLevel = request.institutionLevel.trim(),
                        subjectsSummary = request.subjectsAndChapters.trim(),
                        examDateMillis = request.examDateMillis,
                        dailyHours = request.availableHoursPerDay,
                        weakSubjects = request.weakSubjects.trim(),
                        strongSubjects = request.strongSubjects.trim(),
                        studyGoal = request.studyGoal.trim(),
                        planTitle = generated.planTitle,
                        dailyAllocationText = generated.dailyAllocationText,
                        weeklyScheduleText = generated.weeklyScheduleText,
                        chapterRevisionText = generated.chapterRevisionText,
                        examStrategyText = generated.examStrategyText,
                        breakPlanText = generated.breakPlanText,
                        isSamplePreview = generated.isSamplePreview
                    )
                )
                if (userPrefs.value.examAlertEnabled) {
                    userPreferencesRepository.updateNextExam(
                        title = "${request.institutionLevel.trim()} Exam",
                        dateMillis = request.examDateMillis
                    )
                    reminderScheduler.scheduleExamReminder(
                        examTitle = "${request.institutionLevel.trim()} Exam",
                        examDateMillis = request.examDateMillis
                    )
                }
            }.onFailure { err ->
                _plannerState.value = PlannerUiState.Error(err.localizedMessage ?: "Failed to generate plan.")
            }
        }
    }

    fun applyGeneratedPlanToTimetable(plan: GeneratedStudyPlan) {
        viewModelScope.launch {
            studyRepository.applyPlanBlocksToTimetable(plan.suggestedTimetableBlocks)
            _statusMessage.value = "Added ${plan.suggestedTimetableBlocks.size} sessions to Calendar"
        }
    }

    fun deleteSavedPlan(planId: Long) {
        viewModelScope.launch {
            studyRepository.deleteStudyPlan(planId)
        }
    }

    // --- AI Study Assistant Actions ---
    fun sendAssistantMessage(prompt: String, mode: AssistantMode) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _assistantState.value = AssistantUiState.Loading
            studyRepository.saveChatMessage(
                ChatMessageEntity(
                    isFromUser = true,
                    content = trimmed,
                    actionTag = mode.label
                )
            )
            val contextSummary = "${userPrefs.value.institution}; ${tasks.value.count { !it.isCompleted }} pending tasks"
            val result = aiRepository.askStudyAssistant(trimmed, mode, contextSummary)
            result.onSuccess { reply ->
                studyRepository.saveChatMessage(
                    ChatMessageEntity(
                        isFromUser = false,
                        content = reply.content,
                        actionTag = mode.label
                    )
                )
                _assistantState.value = AssistantUiState.Idle
            }.onFailure { err ->
                _assistantState.value = AssistantUiState.Error(err.localizedMessage ?: "Assistant unavailable")
            }
        }
    }

    fun clearAssistantChat() {
        viewModelScope.launch {
            studyRepository.clearChat()
        }
    }

    // --- Timer Actions ---
    fun selectTimerMode(mode: TimerMode, customMins: Int = _timerState.value.customMinutes) {
        timerJob?.cancel()
        val mins = if (mode == TimerMode.CUSTOM) customMins.coerceIn(5, 180) else mode.defaultMinutes
        _timerState.update {
            it.copy(
                mode = mode,
                customMinutes = mins,
                totalSeconds = mins * 60,
                remainingSeconds = mins * 60,
                isRunning = false,
                completedJustNow = false
            )
        }
    }

    fun setTimerContext(subject: String, taskTitle: String) {
        _timerState.update {
            it.copy(
                subject = subject.ifBlank { "General Study" },
                taskTitle = taskTitle.ifBlank { "Deep Focus Block" }
            )
        }
    }

    fun startOrPauseTimer(onSessionFinished: (String, Int) -> Unit) {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
            return
        }
        _timerState.update { it.copy(isRunning = true, completedJustNow = false) }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.remainingSeconds > 0 && _timerState.value.isRunning) {
                delay(1000L)
                _timerState.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(remainingSeconds = next)
                }
            }
            if (_timerState.value.remainingSeconds == 0 && _timerState.value.isRunning) {
                completeCurrentTimerSession(onSessionFinished)
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                completedJustNow = false
            )
        }
    }

    fun completeTimerEarly(onSessionFinished: (String, Int) -> Unit) {
        timerJob?.cancel()
        val elapsedMinutes = ((_timerState.value.totalSeconds - _timerState.value.remainingSeconds) / 60)
            .coerceAtLeast(1)
        viewModelScope.launch {
            val state = _timerState.value
            if (state.mode == TimerMode.FOCUS || state.mode == TimerMode.CUSTOM) {
                studyRepository.logFocusSession(
                    FocusSessionEntity(
                        subject = state.subject,
                        taskTitle = state.taskTitle,
                        durationMinutes = elapsedMinutes,
                        mode = state.mode.name
                    )
                )
            }
            _timerState.update {
                it.copy(
                    isRunning = false,
                    remainingSeconds = it.totalSeconds,
                    completedJustNow = true
                )
            }
            onSessionFinished(state.taskTitle, elapsedMinutes)
        }
    }

    private suspend fun completeCurrentTimerSession(onSessionFinished: (String, Int) -> Unit) {
        val state = _timerState.value
        val mins = (state.totalSeconds / 60).coerceAtLeast(1)
        if (state.mode == TimerMode.FOCUS || state.mode == TimerMode.CUSTOM) {
            studyRepository.logFocusSession(
                FocusSessionEntity(
                    subject = state.subject,
                    taskTitle = state.taskTitle,
                    durationMinutes = mins,
                    mode = state.mode.name
                )
            )
        }
        _timerState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.totalSeconds,
                completedJustNow = true
            )
        }
        onSessionFinished(state.taskTitle, mins)
    }

    // --- Profile, Theme & Reminder Settings ---
    fun updateProfile(
        displayName: String,
        email: String,
        institution: String,
        studyGoal: String,
        dailyTargetHours: Int
    ) {
        viewModelScope.launch {
            userPreferencesRepository.updateProfile(
                displayName = displayName,
                email = email,
                institution = institution,
                studyGoal = studyGoal,
                dailyTargetHours = dailyTargetHours
            )
            _statusMessage.value = "Profile saved locally"
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.updateThemeMode(themeMode)
        }
    }

    fun updateReminderSettings(
        dailyEnabled: Boolean,
        hour: Int,
        minute: Int,
        examAlertEnabled: Boolean
    ) {
        viewModelScope.launch {
            userPreferencesRepository.updateReminderSettings(dailyEnabled, hour, minute, examAlertEnabled)
            if (dailyEnabled) {
                reminderScheduler.scheduleDailyStudyReminder(hour, minute)
            } else {
                reminderScheduler.cancelDailyStudyReminder()
            }
            val prefs = userPrefs.value
            if (examAlertEnabled && prefs.nextExamDateMillis > System.currentTimeMillis()) {
                reminderScheduler.scheduleExamReminder(
                    prefs.nextExamTitle.ifEmpty { "Upcoming Exam" },
                    prefs.nextExamDateMillis
                )
            }
            _statusMessage.value = "Reminder preferences saved"
        }
    }

    // --- Analytics Computation ---
    fun buildChartSeries(range: AnalyticsRange, sessions: List<FocusSessionEntity>): List<ChartBarPoint> {
        val now = Calendar.getInstance()
        return when (range) {
            AnalyticsRange.DAILY -> {
                val fmt = SimpleDateFormat("EEE", Locale.getDefault())
                (6 downTo 0).map { daysAgo ->
                    val cal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
                    val start = dayStartMillis(cal)
                    val end = start + 24 * 60 * 60 * 1000L
                    val mins = sessions.filter { it.completedAtMillis in start until end }
                        .sumOf { it.durationMinutes }
                    ChartBarPoint(fmt.format(cal.time), mins)
                }
            }
            AnalyticsRange.WEEKLY -> {
                (3 downTo 0).map { weeksAgo ->
                    val calEnd = (now.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -weeksAgo) }
                    val end = dayStartMillis(calEnd) + 24 * 60 * 60 * 1000L
                    val start = end - 7 * 24 * 60 * 60 * 1000L
                    val mins = sessions.filter { it.completedAtMillis in start until end }
                        .sumOf { it.durationMinutes }
                    val label = if (weeksAgo == 0) "This Wk" else "W-${weeksAgo}"
                    ChartBarPoint(label, mins)
                }
            }
            AnalyticsRange.MONTHLY -> {
                val fmt = SimpleDateFormat("MMM", Locale.getDefault())
                (3 downTo 0).map { monthsAgo ->
                    val cal = (now.clone() as Calendar).apply { add(Calendar.MONTH, -monthsAgo) }
                    val targetMonth = cal.get(Calendar.MONTH)
                    val targetYear = cal.get(Calendar.YEAR)
                    val mins = sessions.filter { s ->
                        val sc = Calendar.getInstance().apply { timeInMillis = s.completedAtMillis }
                        sc.get(Calendar.MONTH) == targetMonth && sc.get(Calendar.YEAR) == targetYear
                    }.sumOf { it.durationMinutes }
                    ChartBarPoint(fmt.format(cal.time), mins)
                }
            }
        }
    }

    fun buildSubjectPerformance(
        tasks: List<StudyTaskEntity>,
        focusSessions: List<FocusSessionEntity>
    ): List<SubjectPerformance> {
        val subjects = (tasks.map { it.subject } + focusSessions.map { it.subject })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return subjects.map { subj ->
            val subjTasks = tasks.filter { it.subject.equals(subj, ignoreCase = true) }
            val completed = subjTasks.count { it.isCompleted }
            val focusMins = focusSessions
                .filter { it.subject.equals(subj, ignoreCase = true) }
                .sumOf { it.durationMinutes }
            SubjectPerformance(
                subject = subj,
                completedTasks = completed,
                totalTasks = subjTasks.size,
                focusMinutes = focusMins
            )
        }.sortedByDescending { it.focusMinutes + it.totalTasks * 15 }
    }

    private fun computeDashboardMetrics(
        tasks: List<StudyTaskEntity>,
        sessions: List<TimetableSessionEntity>,
        focusSessions: List<FocusSessionEntity>
    ): DashboardMetrics {
        val todayStart = dayStartMillis(Calendar.getInstance())
        val todayEnd = todayStart + 24 * 60 * 60 * 1000L
        val todayTasks = tasks.filter {
            it.deadlineMillis in todayStart until todayEnd || !it.isCompleted
        }
        val completed = tasks.count { it.isCompleted }
        val pending = tasks.count { !it.isCompleted }
        val total = tasks.size
        val pct = if (total == 0) 0 else ((completed.toFloat() / total.toFloat()) * 100f).roundToInt()

        val totalMinutes = focusSessions.sumOf { it.durationMinutes }
        val todayMinutes = focusSessions
            .filter { it.completedAtMillis in todayStart until todayEnd }
            .sumOf { it.durationMinutes }

        val activeDaySet = buildSet {
            focusSessions.forEach { add(dayKey(it.completedAtMillis)) }
            tasks.filter { it.isCompleted && it.completedAtMillis != null }
                .forEach { add(dayKey(it.completedAtMillis!!)) }
        }
        var streak = 0
        val cursor = Calendar.getInstance()
        while (activeDaySet.contains(dayKey(cursor.timeInMillis))) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }

        val todayDow = currentDayOfWeek1To7()
        val todaySessions = sessions.filter { it.dayOfWeek == todayDow }
            .sortedWith(compareBy({ it.sortOrder }, { it.startMinutes }))

        return DashboardMetrics(
            todayTasksCount = todayTasks.size,
            completedTasksCount = completed,
            pendingTasksCount = pending,
            dailyProgressPercent = pct,
            totalStudyHours = (totalMinutes / 60f * 10f).roundToInt() / 10f,
            todayFocusMinutes = todayMinutes,
            streakDays = streak,
            todaySessions = todaySessions
        )
    }

    private fun dayStartMillis(cal: Calendar): Long {
        val c = cal.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun dayKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        fun currentDayOfWeek1To7(): Int {
            return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                else -> 7
            }
        }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as StudyFlowApplication
                StudyFlowViewModel(
                    studyRepository = app.container.studyRepository,
                    aiRepository = app.container.aiStudyRepository,
                    userPreferencesRepository = app.container.userPreferencesRepository,
                    reminderScheduler = app.container.reminderScheduler
                )
            }
        }
    }
}
