package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyFlowDao {

    // Tasks
    @Query("SELECT * FROM study_tasks ORDER BY isCompleted ASC, deadlineMillis ASC")
    fun observeAllTasks(): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: StudyTaskEntity): Long

    @Update
    suspend fun updateTask(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("UPDATE study_tasks SET isCompleted = :completed, completedAtMillis = :completedAt WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean, completedAt: Long?)

    // Timetable Sessions
    @Query("SELECT * FROM timetable_sessions ORDER BY dayOfWeek ASC, sortOrder ASC, startMinutes ASC")
    fun observeAllSessions(): Flow<List<TimetableSessionEntity>>

    @Query("SELECT * FROM timetable_sessions WHERE dayOfWeek = :dayOfWeek ORDER BY sortOrder ASC, startMinutes ASC")
    suspend fun getSessionsForDay(dayOfWeek: Int): List<TimetableSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TimetableSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<TimetableSessionEntity>)

    @Update
    suspend fun updateSession(session: TimetableSessionEntity)

    @Update
    suspend fun updateSessions(sessions: List<TimetableSessionEntity>)

    @Query("DELETE FROM timetable_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    // Study Plans
    @Query("SELECT * FROM study_plans ORDER BY createdAtMillis DESC")
    fun observeAllPlans(): Flow<List<StudyPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: StudyPlanEntity): Long

    @Query("DELETE FROM study_plans WHERE id = :planId")
    suspend fun deletePlanById(planId: Long)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeAllFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    // Chat Messages
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()
}
