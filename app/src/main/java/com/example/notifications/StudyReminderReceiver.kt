package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Study Flow AI Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time for your scheduled study block!"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
        NotificationHelper.showNotification(
            context = context,
            notificationId = notificationId,
            title = title,
            message = message
        )
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
