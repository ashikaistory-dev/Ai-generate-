package com.example

import android.app.Application
import com.example.data.local.StudyFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.AiStudyRepository
import com.example.data.repository.PlaceholderAiStudyRepository
import com.example.data.repository.StudyRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler

class AppContainer(application: Application) {
    private val database: StudyFlowDatabase by lazy {
        StudyFlowDatabase.getInstance(application)
    }
    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(application)
    }
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }
    val studyRepository: StudyRepository by lazy {
        StudyRepository(
            dao = database.studyFlowDao(),
            reminderScheduler = reminderScheduler
        )
    }
    val aiStudyRepository: AiStudyRepository by lazy {
        PlaceholderAiStudyRepository()
    }
}

class StudyFlowApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        container = AppContainer(this)
    }
}
