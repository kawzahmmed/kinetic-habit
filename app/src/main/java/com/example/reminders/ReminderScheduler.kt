package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Habit
import com.example.data.WeekdayCode
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class ScheduledReminder(
    val habitId: String,
    val title: String,
    val cue: String,
    val hour: Int,
    val minute: Int,
    val targetDays: List<String>,
)

object ReminderScheduler {
    const val CHANNEL_ID = "cadence_habit_reminders"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_CUE = "extra_cue"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_DAYS = "extra_days"

    private const val PREFS_NAME = "cadence_reminders_mirror"
    private const val KEY_REMINDERS = "scheduled_reminders_json"
    private const val TAG = "ReminderScheduler"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.reminder_channel_description)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun syncHabits(context: Context, habits: List<Habit>) {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val previous = loadMirror(appContext)
        val activeReminders = habits
            .filter { !it.archived && it.reminderEnabled && it.id.isNotBlank() }
            .map { habit ->
                ScheduledReminder(
                    habitId = habit.id,
                    title = habit.title,
                    cue = habit.cue,
                    hour = habit.reminderHourInt,
                    minute = habit.reminderMinuteInt,
                    targetDays = habit.targetDays,
                )
            }

        val activeIds = activeReminders.map { it.habitId }.toSet()
        previous.filter { it.habitId !in activeIds }.forEach { removed ->
            cancelAlarm(appContext, removed.habitId)
        }

        saveMirror(appContext, activeReminders)
        activeReminders.forEach { scheduleNextAlarm(appContext, it) }
    }

    fun clearAllReminders(context: Context) {
        val appContext = context.applicationContext
        loadMirror(appContext).forEach { cancelAlarm(appContext, it.habitId) }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun rescheduleAllFromMirror(context: Context) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        loadMirror(appContext).forEach { scheduleNextAlarm(appContext, it) }
    }

    fun scheduleNextAlarm(context: Context, reminder: ScheduledReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = computeNextTriggerMillis(
            hour = reminder.hour,
            minute = reminder.minute,
            targetDays = reminder.targetDays,
        ) ?: return

        val pendingIntent = buildPendingIntent(context, reminder)
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to schedule reminder alarm: ${e.message}")
        }
    }

    fun cancelAlarm(context: Context, habitId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied: ${e.message}")
            false
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        return showNotification(
            context = context,
            notificationId = 9001,
            title = "Cadence",
            body = "Time for a quiet check-in. Keep your streak unbroken today.",
        )
    }

    private fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        targetDays: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long? {
        val allowed = if (targetDays.isEmpty()) WeekdayCode.allCodes.toSet() else targetDays.toSet()
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val candidate = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val code = WeekdayCode.fromCalendarDay(candidate.get(Calendar.DAY_OF_WEEK)).name
            if (code in allowed && candidate.timeInMillis > nowMillis + 5_000L) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    private fun buildPendingIntent(context: Context, reminder: ScheduledReminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, reminder.habitId)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_CUE, reminder.cue)
            putExtra(EXTRA_HOUR, reminder.hour)
            putExtra(EXTRA_MINUTE, reminder.minute)
            putStringArrayListExtra(EXTRA_DAYS, ArrayList(reminder.targetDays))
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminder.habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun requestCodeFor(habitId: String): Int = habitId.hashCode() and 0x7FFFFFFF

    private fun saveMirror(context: Context, reminders: List<ScheduledReminder>) {
        val array = JSONArray()
        reminders.forEach { r ->
            val obj = JSONObject().apply {
                put("habitId", r.habitId)
                put("title", r.title)
                put("cue", r.cue)
                put("hour", r.hour)
                put("minute", r.minute)
                put("targetDays", JSONArray(r.targetDays))
            }
            array.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS, array.toString())
            .apply()
    }

    private fun loadMirror(context: Context): List<ScheduledReminder> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_REMINDERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val daysArray = obj.optJSONArray("targetDays")
                    val days = buildList {
                        if (daysArray != null) {
                            for (j in 0 until daysArray.length()) {
                                add(daysArray.getString(j))
                            }
                        }
                    }
                    add(
                        ScheduledReminder(
                            habitId = obj.getString("habitId"),
                            title = obj.getString("title"),
                            cue = obj.optString("cue", ""),
                            hour = obj.optInt("hour", 8),
                            minute = obj.optInt("minute", 0),
                            targetDays = if (days.isEmpty()) WeekdayCode.allCodes else days,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
