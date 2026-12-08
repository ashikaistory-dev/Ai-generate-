package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleTaskReminder(taskId: Long, title: String, deadlineMillis: Long) {
        val triggerAt = (deadlineMillis - 60 * 60 * 1000L).coerceAtLeast(System.currentTimeMillis() + 60_000L)
        if (deadlineMillis <= System.currentTimeMillis()) return
        val reqCode = (10_000 + (taskId % 50_000)).toInt()
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, "Task Deadline Soon")
            putExtra(StudyReminderReceiver.EXTRA_MESSAGE, "\"$title\" is due in 1 hour.")
            putExtra(StudyReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    fun cancelTaskReminder(taskId: Long) {
        val reqCode = (10_000 + (taskId % 50_000)).toInt()
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
        }
    }

    fun scheduleSessionReminder(sessionId: Long, title: String, dayOfWeek: Int, startMinutes: Int) {
        val reqCode = (70_000 + (sessionId % 50_000)).toInt()
        val cal = Calendar.getInstance().apply {
            val targetCalendarDay = when (dayOfWeek) {
                1 -> Calendar.MONDAY
                2 -> Calendar.TUESDAY
                3 -> Calendar.WEDNESDAY
                4 -> Calendar.THURSDAY
                5 -> Calendar.FRIDAY
                6 -> Calendar.SATURDAY
                else -> Calendar.SUNDAY
            }
            set(Calendar.HOUR_OF_DAY, (startMinutes / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (startMinutes % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            while (get(Calendar.DAY_OF_WEEK) != targetCalendarDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, "Study Session Starting")
            putExtra(StudyReminderReceiver.EXTRA_MESSAGE, "Time to begin: $title")
            putExtra(StudyReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }

    fun cancelSessionReminder(sessionId: Long) {
        val reqCode = (70_000 + (sessionId % 50_000)).toInt()
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
        }
    }

    fun scheduleDailyStudyReminder(hour: Int, minute: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, "Daily Study Flow Check-in")
            putExtra(StudyReminderReceiver.EXTRA_MESSAGE, "Ready to hit today's study target? Open your timetable and start a focus block.")
            putExtra(StudyReminderReceiver.EXTRA_NOTIFICATION_ID, DAILY_REMINDER_ID)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_REMINDER_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun cancelDailyStudyReminder() {
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_REMINDER_ID,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
        }
    }

    fun scheduleExamReminder(examTitle: String, examDateMillis: Long) {
        if (examDateMillis <= System.currentTimeMillis()) return
        val triggerAt = (examDateMillis - 24 * 60 * 60 * 1000L).coerceAtLeast(System.currentTimeMillis() + 60_000L)
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, "Exam Alert: $examTitle")
            putExtra(StudyReminderReceiver.EXTRA_MESSAGE, "Your exam \"$examTitle\" is coming up tomorrow. Review your revision notes!")
            putExtra(StudyReminderReceiver.EXTRA_NOTIFICATION_ID, EXAM_REMINDER_ID)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            EXAM_REMINDER_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    companion object {
        private const val DAILY_REMINDER_ID = 2001
        private const val EXAM_REMINDER_ID = 2002
    }
}
