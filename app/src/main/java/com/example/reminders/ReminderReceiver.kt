package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Cadence reminder"
        val cue = intent.getStringExtra(ReminderScheduler.EXTRA_CUE).orEmpty()
        val hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 8)
        val minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)
        val days = intent.getStringArrayListExtra(ReminderScheduler.EXTRA_DAYS) ?: arrayListOf()

        val body = if (cue.isNotBlank()) {
            "$cue · Tap to keep your streak alive."
        } else {
            "A quiet moment to check in and keep your streak alive."
        }

        ReminderScheduler.showNotification(
            context = context,
            notificationId = ReminderScheduler.requestCodeFor(habitId),
            title = title,
            body = body,
        )

        // Schedule next scheduled occurrence
        ReminderScheduler.scheduleNextAlarm(
            context = context,
            reminder = ScheduledReminder(
                habitId = habitId,
                title = title,
                cue = cue,
                hour = hour,
                minute = minute,
                targetDays = days,
            ),
        )
    }
}
