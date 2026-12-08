package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserProfilePrefs
import com.example.notifications.NotificationHelper
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.StudyHoursBarChart
import com.example.ui.state.AnalyticsRange
import com.example.ui.state.ChartBarPoint
import com.example.ui.state.DashboardMetrics
import com.example.ui.state.SubjectPerformance
import java.util.Locale

@Composable
fun ProfileAnalyticsScreen(
    userPrefs: UserProfilePrefs,
    metrics: DashboardMetrics,
    tasks: List<StudyTaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    buildChartSeries: (AnalyticsRange, List<FocusSessionEntity>) -> List<ChartBarPoint>,
    buildSubjectPerformance: (List<StudyTaskEntity>, List<FocusSessionEntity>) -> List<SubjectPerformance>,
    onUpdateProfile: (name: String, email: String, institution: String, goal: String, targetHours: Int) -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateReminders: (dailyEnabled: Boolean, hour: Int, minute: Int, examAlertEnabled: Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var selectedRange by remember { mutableStateOf(AnalyticsRange.DAILY) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            NotificationHelper.showNotification(
                context = context,
                notificationId = 9001,
                title = "Study Flow AI Reminders Enabled",
                message = "You will now receive local alerts for deadlines, study blocks, and daily check-ins."
            )
            onShowMessage("Notification permission granted")
        } else {
            onShowMessage("Notifications denied — enable in Android Settings to get reminders")
        }
    }

    val chartPoints = remember(selectedRange, focusSessions) {
        buildChartSeries(selectedRange, focusSessions)
    }
    val subjectPerformance = remember(tasks, focusSessions) {
        buildSubjectPerformance(tasks, focusSessions)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "User avatar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userPrefs.displayName,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = userPrefs.institution,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (userPrefs.email.isNotBlank()) {
                                    Text(
                                        text = userPrefs.email,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile")
                            }
                        }

                        Text(
                            text = "Goal: ${userPrefs.studyGoal} • Target: ${userPrefs.dailyTargetHours}h/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FirebaseNoticeBanner(text = stringResource(R.string.firebase_sync_notice))
                    }
                }
            }

            // Progress Tracking & Analytics
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Progress & Study Analytics",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AnalyticsMetricPill("Total Focus", "${metrics.totalStudyHours}h")
                            AnalyticsMetricPill("Completion", "${metrics.dailyProgressPercent}%")
                            AnalyticsMetricPill("Streak", "${metrics.streakDays} days")
                        }

                        TabRow(selectedTabIndex = selectedRange.ordinal) {
                            AnalyticsRange.entries.forEach { range ->
                                Tab(
                                    selected = selectedRange == range,
                                    onClick = { selectedRange = range },
                                    text = { Text(range.label) },
                                    modifier = Modifier.testTag("analytics_tab_${range.name.lowercase()}")
                                )
                            }
                        }

                        StudyHoursBarChart(points = chartPoints)

                        if (subjectPerformance.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Subject-Wise Performance",
                                style = MaterialTheme.typography.titleSmall
                            )
                            subjectPerformance.take(5).forEach { subj ->
                                val ratio = if (subj.totalTasks > 0) {
                                    subj.completedTasks.toFloat() / subj.totalTasks.toFloat()
                                } else if (subj.focusMinutes > 0) {
                                    1f
                                } else {
                                    0f
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(subj.subject, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${subj.completedTasks}/${subj.totalTasks} tasks • ${subj.focusMinutes}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notifications & Reminders
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Notifications & Reminders",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Daily Study Reminder", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    String.format(
                                        Locale.US,
                                        "Scheduled at %02d:%02d",
                                        userPrefs.dailyReminderHour,
                                        userPrefs.dailyReminderMinute
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = userPrefs.dailyReminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateReminders(
                                        enabled,
                                        userPrefs.dailyReminderHour,
                                        userPrefs.dailyReminderMinute,
                                        userPrefs.examAlertEnabled
                                    )
                                },
                                modifier = Modifier.testTag("daily_reminder_switch")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("7 AM" to 7, "4 PM" to 16, "7 PM" to 19, "9 PM" to 21).forEach { (label, hr) ->
                                FilterChip(
                                    selected = userPrefs.dailyReminderHour == hr,
                                    onClick = {
                                        onUpdateReminders(
                                            true,
                                            hr,
                                            0,
                                            userPrefs.examAlertEnabled
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Exam Countdown Alerts", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Notify 24h before planned exam dates",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = userPrefs.examAlertEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateReminders(
                                        userPrefs.dailyReminderEnabled,
                                        userPrefs.dailyReminderHour,
                                        userPrefs.dailyReminderMinute,
                                        enabled
                                    )
                                },
                                modifier = Modifier.testTag("exam_alert_switch")
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val sent = NotificationHelper.showNotification(
                                        context = context,
                                        notificationId = 9002,
                                        title = "Study Flow AI Reminder",
                                        message = "Your local study notifications are working! Time for a quick 25m focus sprint."
                                    )
                                    onShowMessage(if (sent) "Test notification sent" else "Enable notifications in Android Settings")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_notification_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                if (hasNotificationPermission) {
                                    "Send Test Notification"
                                } else {
                                    "Enable & Test Notifications"
                                }
                            )
                        }
                    }
                }
            }

            // Theme Appearance Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Appearance", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = userPrefs.themeMode == mode,
                                    onClick = { onUpdateTheme(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            current = userPrefs,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, email, inst, goal, hrs ->
                onUpdateProfile(name, email, inst, goal, hrs)
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
private fun AnalyticsMetricPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditProfileDialog(
    current: UserProfilePrefs,
    onDismiss: () -> Unit,
    onSave: (name: String, email: String, institution: String, goal: String, targetHours: Int) -> Unit
) {
    var name by remember { mutableStateOf(current.displayName) }
    var email by remember { mutableStateOf(current.email) }
    var institution by remember { mutableStateOf(current.institution) }
    var goal by remember { mutableStateOf(current.studyGoal) }
    var targetHours by remember { mutableIntStateOf(current.dailyTargetHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Local)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("Class / University") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("Primary Study Goal") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Target: ${targetHours}h", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (targetHours > 1) targetHours-- }) { Text("-") }
                        OutlinedButton(onClick = { if (targetHours < 14) targetHours++ }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, email, institution, goal, targetHours) },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
