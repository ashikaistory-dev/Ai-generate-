package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusSessionEntity
import com.example.ui.components.formatDeadlineDate
import com.example.ui.state.TimerMode
import com.example.ui.state.TimerUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessMint
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerScreen(
    timerState: TimerUiState,
    recentSessions: List<FocusSessionEntity>,
    onBack: () -> Unit,
    onSelectMode: (TimerMode, Int) -> Unit,
    onUpdateContext: (subject: String, title: String) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteEarly: () -> Unit
) {
    val progress = if (timerState.totalSeconds > 0) {
        timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
    } else {
        0f
    }
    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val formattedClock = String.format(Locale.US, "%02d:%02d", mins, secs)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Pomodoro Focus Timer") },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Mode Chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TimerMode.entries.forEach { mode ->
                            FilterChip(
                                selected = timerState.mode == mode,
                                onClick = { onSelectMode(mode, timerState.customMinutes) },
                                label = { Text(mode.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("timer_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                // Custom duration slider
                if (timerState.mode == TimerMode.CUSTOM) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Custom Duration: ${timerState.customMinutes} minutes",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Slider(
                                value = timerState.customMinutes.toFloat(),
                                onValueChange = {
                                    val snapped = ((it / 5f).roundToInt() * 5).coerceIn(5, 120)
                                    onSelectMode(TimerMode.CUSTOM, snapped)
                                },
                                valueRange = 5f..120f
                            )
                        }
                    }
                }

                // Countdown Ring
                item {
                    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .size(230.dp)
                    ) {
                        Canvas(modifier = Modifier.size(230.dp)) {
                            val strokePx = 14.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(primary, secondary, primary)),
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formattedClock,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = MonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = timerState.mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Subject & Session Context
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = timerState.subject,
                            onValueChange = { onUpdateContext(it, timerState.taskTitle) },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = timerState.taskTitle,
                            onValueChange = { onUpdateContext(timerState.subject, it) },
                            label = { Text("Focus Task") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartPause,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("timer_start_pause_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (timerState.isRunning) "Pause" else "Start")
                        }

                        OutlinedButton(
                            onClick = onReset,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("timer_reset_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }

                        if (timerState.mode == TimerMode.FOCUS || timerState.mode == TimerMode.CUSTOM) {
                            FilledTonalButton(
                                onClick = onCompleteEarly,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("timer_log_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Log focus session")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log")
                            }
                        }
                    }
                }

                if (timerState.completedJustNow) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = SuccessMint.copy(alpha = 0.16f)
                            ),
                            border = BorderStroke(1.dp, SuccessMint.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Focus session logged! Your study hours and streak have been updated.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SuccessMint,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "Recent Focus Logs (${recentSessions.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(recentSessions.take(8), key = { it.id }) { session ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.taskTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${session.subject} • ${formatDeadlineDate(session.completedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${session.durationMinutes}m",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
