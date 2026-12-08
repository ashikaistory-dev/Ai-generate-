package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TimetableSessionEntity
import com.example.ui.components.EmptyStudyStateCard
import com.example.ui.components.GradientPillHeader
import com.example.ui.components.dayOfWeekFullLabel
import com.example.ui.components.dayOfWeekShortLabel
import com.example.ui.components.formatMinutesAsTime

@Composable
fun CalendarTimetableScreen(
    selectedDayOfWeek: Int,
    allSessions: List<TimetableSessionEntity>,
    onSelectDay: (Int) -> Unit,
    onAddSessionClick: (isBreak: Boolean) -> Unit,
    onEditSessionClick: (TimetableSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onMoveSession: (sessionId: Long, moveUp: Boolean) -> Unit,
    onAutoOrganizeDay: () -> Unit,
    onStartTimer: (subject: String, title: String) -> Unit
) {
    val daySessions = allSessions
        .filter { it.dayOfWeek == selectedDayOfWeek }
        .sortedWith(compareBy({ it.sortOrder }, { it.startMinutes }))

    val totalStudyMins = daySessions.filter { !it.isBreak }
        .sumOf { (it.endMinutes - it.startMinutes).coerceAtLeast(0) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            GradientPillHeader(
                title = "Smart Timetable",
                subtitle = "${dayOfWeekFullLabel(selectedDayOfWeek)} • ${daySessions.size} blocks • ${totalStudyMins}m study"
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Weekly Day Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = selectedDayOfWeek == day,
                        onClick = { onSelectDay(day) },
                        label = { Text(dayOfWeekShortLabel(day)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("day_chip_$day")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons: Add Study, Add Break, Auto-Organize
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddSessionClick(false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_study_session_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Study")
                }
                FilledTonalButton(
                    onClick = { onAddSessionClick(true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_break_session_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Break")
                }
                FilledTonalButton(
                    onClick = onAutoOrganizeDay,
                    enabled = daySessions.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auto_organize_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (daySessions.isEmpty()) {
                EmptyStudyStateCard(
                    title = "Free Day on ${dayOfWeekFullLabel(selectedDayOfWeek)}",
                    subtitle = "Add study blocks, breaks, or apply an AI Study Plan to populate your timetable.",
                    actionLabel = "Add Study Block",
                    testTag = "calendar_empty_add_button",
                    onActionClick = { onAddSessionClick(false) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(daySessions, key = { _, item -> item.id }) { index, session ->
                        TimetableSessionCard(
                            session = session,
                            canMoveUp = index > 0,
                            canMoveDown = index < daySessions.lastIndex,
                            onMoveUp = { onMoveSession(session.id, true) },
                            onMoveDown = { onMoveSession(session.id, false) },
                            onEdit = { onEditSessionClick(session) },
                            onDelete = { onDeleteSession(session.id) },
                            onStartTimer = { onStartTimer(session.subject, session.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableSessionCard(
    session: TimetableSessionEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStartTimer: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (session.isBreak) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatMinutesAsTime(session.startMinutes)} – ${formatMinutesAsTime(session.endMinutes)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (session.isBreak) "Break & Recovery" else session.subject,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move session up")
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move session down")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (!session.isBreak) {
                    IconButton(
                        onClick = onStartTimer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Start focus timer",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit session")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete session",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
