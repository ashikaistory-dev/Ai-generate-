package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TaskPriority

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskSheet(
    existingTask: StudyTaskEntity?,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        title: String,
        subject: String,
        description: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        reminderEnabled: Boolean,
        isCompleted: Boolean,
        completedAtMillis: Long?
    ) -> Unit
) {
    var title by remember(existingTask) { mutableStateOf(existingTask?.title ?: "") }
    var subject by remember(existingTask) { mutableStateOf(existingTask?.subject ?: "") }
    var description by remember(existingTask) { mutableStateOf(existingTask?.description ?: "") }
    var priority by remember(existingTask) {
        mutableStateOf(
            TaskPriority.entries.firstOrNull { it.name == existingTask?.priority } ?: TaskPriority.MEDIUM
        )
    }
    var deadlineOffsetDays by remember(existingTask) { mutableIntStateOf(1) }
    var deadlineMillis by remember(existingTask) {
        mutableLongStateOf(
            existingTask?.deadlineMillis ?: (System.currentTimeMillis() + 24 * 60 * 60 * 1000L)
        )
    }
    var estimatedMinutes by remember(existingTask) {
        mutableIntStateOf(existingTask?.estimatedMinutes ?: 45)
    }
    var reminderEnabled by remember(existingTask) {
        mutableStateOf(existingTask?.reminderEnabled ?: true)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingTask == null) "New Study Task" else "Edit Study Task",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Task Title *") },
                placeholder = { Text("e.g., Solve Chapter 4 Calculus Exercises") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                placeholder = { Text("e.g., Mathematics, Physics, Biology") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_subject_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes / Chapters (Optional)") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input")
            )

            Text("Priority", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { level ->
                    FilterChip(
                        selected = priority == level,
                        onClick = { priority = level },
                        label = { Text(level.label) },
                        modifier = Modifier.testTag("priority_${level.name.lowercase()}")
                    )
                }
            }

            Text("Deadline Quick Select", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today" to 0, "Tomorrow" to 1, "+3 Days" to 3, "+7 Days" to 7).forEach { (label, days) ->
                    FilterChip(
                        selected = deadlineOffsetDays == days && existingTask == null,
                        onClick = {
                            deadlineOffsetDays = days
                            val base = System.currentTimeMillis()
                            deadlineMillis = if (days == 0) {
                                base + 4 * 60 * 60 * 1000L
                            } else {
                                base + days * 24 * 60 * 60 * 1000L
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
            Text(
                text = "Due: ${formatDeadlineDate(deadlineMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Text("Estimated Duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = estimatedMinutes == mins,
                        onClick = { estimatedMinutes = mins },
                        label = { Text("${mins}m") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Deadline Alert", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Notify 1 hour before due time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it },
                    modifier = Modifier.testTag("task_reminder_switch")
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            validationError = "Task title cannot be empty."
                        } else {
                            onSave(
                                existingTask?.id ?: 0L,
                                title,
                                subject,
                                description,
                                priority,
                                deadlineMillis,
                                estimatedMinutes,
                                reminderEnabled,
                                existingTask?.isCompleted ?: false,
                                existingTask?.completedAtMillis
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_task_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (existingTask == null) "Add Task" else "Save Changes")
                }
            }
        }
    }
}
