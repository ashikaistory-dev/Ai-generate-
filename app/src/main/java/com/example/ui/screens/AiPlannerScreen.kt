package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StudyPlanEntity
import com.example.data.repository.GeneratedStudyPlan
import com.example.data.repository.StudyPlanRequest
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.state.PlannerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AiPlannerScreen(
    plannerState: PlannerUiState,
    savedPlans: List<StudyPlanEntity>,
    defaultInstitution: String,
    onGeneratePlan: (StudyPlanRequest) -> Unit,
    onApplyToTimetable: (GeneratedStudyPlan) -> Unit,
    onDeletePlan: (Long) -> Unit
) {
    var institution by remember(defaultInstitution) { mutableStateOf(defaultInstitution) }
    var subjects by remember { mutableStateOf("") }
    var examDaysOut by remember { mutableIntStateOf(21) }
    var dailyHours by remember { mutableFloatStateOf(4f) }
    var weakSubjects by remember { mutableStateOf("") }
    var strongSubjects by remember { mutableStateOf("") }
    var studyGoal by remember { mutableStateOf("") }

    val examDateMillis = remember(examDaysOut) {
        System.currentTimeMillis() + examDaysOut * 24 * 60 * 60 * 1000L
    }
    val formattedExamDate = remember(examDateMillis) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(examDateMillis))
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_planner_banner),
                    contentDescription = "AI Study Plan Generator",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
            }

            item {
                Text(
                    text = "AI Study Plan Generator",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                FirebaseNoticeBanner(text = stringResource(R.string.firebase_ai_notice))
            }

            // Input Form Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = institution,
                            onValueChange = { institution = it },
                            label = { Text("Class / College / University *") },
                            placeholder = { Text("e.g., B.Sc. Computer Science Year 2") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_institution_input")
                        )

                        OutlinedTextField(
                            value = subjects,
                            onValueChange = { subjects = it },
                            label = { Text("Subjects & Chapters *") },
                            placeholder = { Text("e.g., Calculus Ch 1-4, Physics Optics, Data Structures") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_subjects_input")
                        )

                        Text(
                            text = "Exam Target Date: $formattedExamDate ($examDaysOut days)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 14, 21, 45, 90).forEach { days ->
                                FilterChip(
                                    selected = examDaysOut == days,
                                    onClick = { examDaysOut = days },
                                    label = { Text("${days}d") }
                                )
                            }
                        }

                        Text(
                            text = "Available Study Hours / Day: ${((dailyHours * 2).roundToInt() / 2f)} hrs",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = dailyHours,
                            onValueChange = { dailyHours = (it * 2).roundToInt() / 2f },
                            valueRange = 1f..10f,
                            steps = 17
                        )

                        OutlinedTextField(
                            value = weakSubjects,
                            onValueChange = { weakSubjects = it },
                            label = { Text("Weak Subjects (Prioritized)") },
                            placeholder = { Text("e.g., Calculus, Organic Chemistry") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = strongSubjects,
                            onValueChange = { strongSubjects = it },
                            label = { Text("Strong Subjects (Revision)") },
                            placeholder = { Text("e.g., English, Programming") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = studyGoal,
                            onValueChange = { studyGoal = it },
                            label = { Text("Study Goal") },
                            placeholder = { Text("e.g., Score 90%+ and finish past papers") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onGeneratePlan(
                                    StudyPlanRequest(
                                        institutionLevel = institution,
                                        subjectsAndChapters = subjects,
                                        examDateMillis = examDateMillis,
                                        availableHoursPerDay = dailyHours,
                                        weakSubjects = weakSubjects,
                                        strongSubjects = strongSubjects,
                                        studyGoal = studyGoal
                                    )
                                )
                            },
                            enabled = plannerState !is PlannerUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_study_plan_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (plannerState is PlannerUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating Schedule...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Personalized Study Plan")
                            }
                        }
                    }
                }
            }

            if (plannerState is PlannerUiState.Error) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = plannerState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (plannerState is PlannerUiState.Generated) {
                item {
                    GeneratedPlanPreviewCard(
                        plan = plannerState.plan,
                        onApplyToTimetable = { onApplyToTimetable(plannerState.plan) }
                    )
                }
            }

            if (savedPlans.isNotEmpty()) {
                item {
                    Text(
                        text = "Saved Study Plans (${savedPlans.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(savedPlans, key = { it.id }) { plan ->
                    SavedPlanCard(
                        plan = plan,
                        onDelete = { onDeletePlan(plan.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratedPlanPreviewCard(
    plan: GeneratedStudyPlan,
    onApplyToTimetable: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generated_plan_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = plan.planTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            PlanSection("Subject Time Allocation", plan.dailyAllocationText)
            PlanSection("Weekly Study Schedule", plan.weeklyScheduleText)
            PlanSection("Chapter-Wise Revision", plan.chapterRevisionText)
            PlanSection("Exam Preparation Strategy", plan.examStrategyText)
            PlanSection("Break & Recovery Cadence", plan.breakPlanText)

            Button(
                onClick = onApplyToTimetable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_plan_to_timetable_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Sessions to Timetable")
            }
        }
    }
}

@Composable
private fun SavedPlanCard(
    plan: StudyPlanEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.planTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${plan.dailyHours}h/day • ${plan.subjectsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete saved plan",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            PlanSection("Daily Allocation", plan.dailyAllocationText)
            PlanSection("Weekly Schedule", plan.weeklyScheduleText)
        }
    }
}

@Composable
private fun PlanSection(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
