package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "study_flow_prefs")

enum class ThemeMode(val label: String) {
    DARK("Dark Navy"),
    LIGHT("Light Mode"),
    SYSTEM("System")
}

data class UserProfilePrefs(
    val displayName: String = "Alex Rivera",
    val email: String = "",
    val institution: String = "University / Semester 4",
    val studyGoal: String = "Master core subjects with consistent daily focus",
    val dailyTargetHours: Int = 4,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 19,
    val dailyReminderMinute: Int = 0,
    val examAlertEnabled: Boolean = true,
    val nextExamTitle: String = "",
    val nextExamDateMillis: Long = 0L,
    val isProfileConfigured: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val INSTITUTION = stringPreferencesKey("institution")
        val STUDY_GOAL = stringPreferencesKey("study_goal")
        val DAILY_TARGET_HOURS = intPreferencesKey("daily_target_hours")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val EXAM_ALERT_ENABLED = booleanPreferencesKey("exam_alert_enabled")
        val NEXT_EXAM_TITLE = stringPreferencesKey("next_exam_title")
        val NEXT_EXAM_DATE_MILLIS = longPreferencesKey("next_exam_date_millis")
        val PROFILE_CONFIGURED = booleanPreferencesKey("profile_configured")
    }

    val userPrefs: Flow<UserProfilePrefs> = context.studyFlowDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.DARK
        UserProfilePrefs(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Student",
            email = prefs[Keys.EMAIL] ?: "",
            institution = prefs[Keys.INSTITUTION] ?: "College / High School",
            studyGoal = prefs[Keys.STUDY_GOAL] ?: "Stay consistent and ace upcoming exams",
            dailyTargetHours = prefs[Keys.DAILY_TARGET_HOURS] ?: 4,
            themeMode = theme,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 19,
            dailyReminderMinute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0,
            examAlertEnabled = prefs[Keys.EXAM_ALERT_ENABLED] ?: true,
            nextExamTitle = prefs[Keys.NEXT_EXAM_TITLE] ?: "",
            nextExamDateMillis = prefs[Keys.NEXT_EXAM_DATE_MILLIS] ?: 0L,
            isProfileConfigured = prefs[Keys.PROFILE_CONFIGURED] ?: false
        )
    }

    suspend fun updateProfile(
        displayName: String,
        email: String,
        institution: String,
        studyGoal: String,
        dailyTargetHours: Int
    ) {
        context.studyFlowDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().ifEmpty { "Student" }
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.INSTITUTION] = institution.trim()
            prefs[Keys.STUDY_GOAL] = studyGoal.trim()
            prefs[Keys.DAILY_TARGET_HOURS] = dailyTargetHours.coerceIn(1, 16)
            prefs[Keys.PROFILE_CONFIGURED] = true
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.studyFlowDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateReminderSettings(
        dailyEnabled: Boolean,
        hour: Int,
        minute: Int,
        examAlertEnabled: Boolean
    ) {
        context.studyFlowDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = dailyEnabled
            prefs[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
            prefs[Keys.EXAM_ALERT_ENABLED] = examAlertEnabled
        }
    }

    suspend fun updateNextExam(title: String, dateMillis: Long) {
        context.studyFlowDataStore.edit { prefs ->
            prefs[Keys.NEXT_EXAM_TITLE] = title.trim()
            prefs[Keys.NEXT_EXAM_DATE_MILLIS] = dateMillis
        }
    }
}
