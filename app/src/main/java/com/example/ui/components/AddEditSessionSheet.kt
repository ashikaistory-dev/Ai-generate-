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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TimetableSessionEntity
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSessionSheet(
    dayOfWeek: Int,
    existingSession: TimetableSessionEntity?,
    initialIsBreak: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        dayOfWeek: Int,
        title: String,
        subject: String,
        startMinutes: Int,
        endMinutes: Int,
        isBreak: Boolean,
        reminderEnabled: Boolean
    ) -> Unit
) {
    var selectedDay by remember(dayOfWeek, existingSession) {
        mutableIntStateOf(existingSession?.dayOfWeek ?: dayOfWeek)
    }
    var isBreak by remember(existingSession, initialIsBreak) {
        mutableStateOf(existingSession?.isBreak ?: initialIsBreak)
    }
    var title by remember(existingSession, initialIsBreak) {
        mutableStateOf(
            existingSession?.title ?: if (initialIsBreak) "Short Recharge Break" else ""
        )
    }
    var subject by remember(existingSession) {
        mutableStateOf(existingSession?.subject ?: "")
    }
    var startMinutes by remember(existingSession) {
        mutableIntStateOf(existingSession?.startMinutes ?: (16 * 60))
    }
    var durationMinutes by remember(existingSession) {
        mutableIntStateOf(
            if (existingSession != null) {
                (existingSession.endMinutes - existingSession.startMinutes).coerceIn(15, 180)
            } else if (initialIsBreak) {
                15
            } else {
                50
            }
        )
    }
    var reminderEnabled by remember(existingSession) {
        mutableStateOf(existingSession?.reminderEnabled ?: !initialIsBreak)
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
                text = when {
                    existingSession != null -> "Edit Timetable Block"
                    isBreak -> "Add Study Break"
                    else -> "Add Study Session"
                },
                style = MaterialTheme.typography.headlineSmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Break Block", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = isBreak,
                    onCheckedChange = {
                        isBreak = it
                        if (it && title.isBlank()) title = "Recharge Break"
                    }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text(if (isBreak) "Break Label *" else "Session Title *") },
                placeholder = { Text(if (isBreak) "Walk & Hydrate" else "e.g., Organic Chemistry Practice") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_title_input")
            )

            if (!isBreak) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g., Chemistry") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_subject_input")
                )
            }

            Text("Day of Week", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { selectedDay = day },
                        label = { Text(dayOfWeekShortLabel(day).take(2)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Start Time: ${formatMinutesAsTime(startMinutes)}",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = startMinutes.toFloat(),
                onValueChange = {
                    // Snap to 15-minute increments
                    val snapped = ((it / 15f).roundToInt() * 15).coerceIn(6 * 60, 22 * 60)
                    startMinutes = snapped
                },
                valueRange = (6 * 60).toFloat()..(22 * 60).toFloat()
            )

            Text(
                text = "Duration: ${durationMinutes}m (Ends at ${formatMinutesAsTime((startMinutes + durationMinutes).coerceAtMost(23 * 60 + 55))})",
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = if (isBreak) listOf(10, 15, 20, 30) else listOf(25, 45, 60, 90)
                options.forEach { mins ->
                    FilterChip(
                        selected = durationMinutes == mins,
                        onClick = { durationMinutes = mins },
                        label = { Text("${mins}m") }
                    )
                }
            }

            if (!isBreak) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Session Start Reminder", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it }
                    )
                }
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
                            validationError = "Please enter a session title."
                        } else {
                            val end = (startMinutes + durationMinutes).coerceAtMost(23 * 60 + 55)
                            onSave(
                                existingSession?.id ?: 0L,
                                selectedDay,
                                title,
                                subject,
                                startMinutes,
                                end,
                                isBreak,
                                reminderEnabled
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_session_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (existingSession == null) "Save Block" else "Update")
                }
            }
        }
    }
}
