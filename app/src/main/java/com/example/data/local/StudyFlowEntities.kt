package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TaskPriority(val label: String, val sortRank: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2)
}

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val deadlineMillis: Long,
    val estimatedMinutes: Int = 45,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val reminderEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "timetable_sessions")
data class TimetableSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val title: String,
    val subject: String,
    val startMinutes: Int, // minutes from midnight (0..1439)
    val endMinutes: Int,   // minutes from midnight (1..1440)
    val isBreak: Boolean = false,
    val sortOrder: Int = 0,
    val reminderEnabled: Boolean = true
)

@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionLevel: String,
    val subjectsSummary: String,
    val examDateMillis: Long,
    val dailyHours: Float,
    val weakSubjects: String,
    val strongSubjects: String,
    val studyGoal: String,
    val planTitle: String,
    val dailyAllocationText: String,
    val weeklyScheduleText: String,
    val chapterRevisionText: String,
    val examStrategyText: String,
    val breakPlanText: String,
    val isSamplePreview: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val taskTitle: String,
    val durationMinutes: Int,
    val mode: String, // FOCUS, SHORT_BREAK, LONG_BREAK, CUSTOM
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isFromUser: Boolean,
    val content: String,
    val actionTag: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)
