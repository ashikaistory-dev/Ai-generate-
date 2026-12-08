package com.example.data.repository

import com.example.data.local.ChatMessageEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyFlowDao
import com.example.data.local.StudyPlanEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TimetableSessionEntity
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow

class StudyRepository(
    private val dao: StudyFlowDao,
    private val reminderScheduler: ReminderScheduler
) {
    val allTasks: Flow<List<StudyTaskEntity>> = dao.observeAllTasks()
    val allSessions: Flow<List<TimetableSessionEntity>> = dao.observeAllSessions()
    val allPlans: Flow<List<StudyPlanEntity>> = dao.observeAllPlans()
    val allFocusSessions: Flow<List<FocusSessionEntity>> = dao.observeAllFocusSessions()
    val allChatMessages: Flow<List<ChatMessageEntity>> = dao.observeAllMessages()

    suspend fun saveTask(task: StudyTaskEntity): Long {
        val id = dao.insertTask(task)
        val effectiveId = if (task.id == 0L) id else task.id
        if (task.reminderEnabled && !task.isCompleted) {
            reminderScheduler.scheduleTaskReminder(effectiveId, task.title, task.deadlineMillis)
        } else {
            reminderScheduler.cancelTaskReminder(effectiveId)
        }
        return effectiveId
    }

    suspend fun toggleTaskCompletion(task: StudyTaskEntity) {
        val newCompleted = !task.isCompleted
        val completedAt = if (newCompleted) System.currentTimeMillis() else null
        dao.setTaskCompleted(task.id, newCompleted, completedAt)
        if (newCompleted) {
            reminderScheduler.cancelTaskReminder(task.id)
        } else if (task.reminderEnabled) {
            reminderScheduler.scheduleTaskReminder(task.id, task.title, task.deadlineMillis)
        }
    }

    suspend fun deleteTask(taskId: Long) {
        reminderScheduler.cancelTaskReminder(taskId)
        dao.deleteTaskById(taskId)
    }

    suspend fun saveSession(session: TimetableSessionEntity): Long {
        val existingDaySessions = dao.getSessionsForDay(session.dayOfWeek)
        val sortOrder = if (session.id == 0L) existingDaySessions.size else session.sortOrder
        val id = dao.insertSession(session.copy(sortOrder = sortOrder))
        val effectiveId = if (session.id == 0L) id else session.id
        if (session.reminderEnabled && !session.isBreak) {
            reminderScheduler.scheduleSessionReminder(
                effectiveId,
                session.title,
                session.dayOfWeek,
                session.startMinutes
            )
        } else {
            reminderScheduler.cancelSessionReminder(effectiveId)
        }
        return effectiveId
    }

    suspend fun deleteSession(sessionId: Long) {
        reminderScheduler.cancelSessionReminder(sessionId)
        dao.deleteSessionById(sessionId)
    }

    suspend fun moveSession(dayOfWeek: Int, sessionId: Long, moveUp: Boolean) {
        val sessions = dao.getSessionsForDay(dayOfWeek).toMutableList()
        val index = sessions.indexOfFirst { it.id == sessionId }
        if (index < 0) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in sessions.indices) return

        val current = sessions[index]
        val swapWith = sessions[targetIndex]
        sessions[index] = swapWith
        sessions[targetIndex] = current

        val updated = sessions.mapIndexed { idx, item -> item.copy(sortOrder = idx) }
        dao.updateSessions(updated)
    }

    suspend fun autoOrganizeDay(dayOfWeek: Int) {
        val sessions = dao.getSessionsForDay(dayOfWeek)
        if (sessions.isEmpty()) return
        // Sort by study blocks first vs breaks alternating, preserving durations sequentially from 09:00 or earliest start
        var cursor = sessions.minOf { it.startMinutes }.coerceIn(6 * 60, 18 * 60)
        val ordered = sessions.sortedBy { it.startMinutes }
        val updated = ordered.mapIndexed { idx, item ->
            val duration = (item.endMinutes - item.startMinutes).coerceAtLeast(15)
            val newStart = cursor.coerceAtMost(23 * 60)
            val newEnd = (newStart + duration).coerceAtMost(23 * 60 + 55)
            cursor = (newEnd + 5).coerceAtMost(23 * 60)
            item.copy(
                startMinutes = newStart,
                endMinutes = newEnd,
                sortOrder = idx
            )
        }
        dao.updateSessions(updated)
    }

    suspend fun applyPlanBlocksToTimetable(blocks: List<GeneratedSessionBlock>) {
        val entities = blocks.mapIndexed { idx, b ->
            TimetableSessionEntity(
                dayOfWeek = b.dayOfWeek,
                title = b.title,
                subject = b.subject,
                startMinutes = b.startMinutes,
                endMinutes = b.endMinutes,
                isBreak = b.isBreak,
                sortOrder = idx,
                reminderEnabled = !b.isBreak
            )
        }
        dao.insertSessions(entities)
    }

    suspend fun saveStudyPlan(plan: StudyPlanEntity): Long = dao.insertPlan(plan)

    suspend fun deleteStudyPlan(planId: Long) = dao.deletePlanById(planId)

    suspend fun logFocusSession(session: FocusSessionEntity): Long = dao.insertFocusSession(session)

    suspend fun saveChatMessage(message: ChatMessageEntity): Long = dao.insertMessage(message)

    suspend fun clearChat() = dao.clearMessages()
}
