package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Play-Store-compliant local bedtime reminder scheduler.
 * Uses setAndAllowWhileIdle (no restricted SCHEDULE_EXACT_ALARM permission)
 * and persists settings in a lightweight SharedPreferences mirror so
 * BroadcastReceiver / BOOT_COMPLETED rescheduling stays synchronous and reliable.
 */
object BedtimeReminderScheduler {

    const val CHANNEL_ID = "zappfeed_bedtime_reminders"
    const val NOTIFICATION_ID = 4201
    const val ACTION_BEDTIME_REMINDER = "com.example.action.BEDTIME_REMINDER"

    private const val PREFS_NAME = "zappfeed_reminder_prefs"
    private const val KEY_SLEEP_ENABLED = "sleep_enabled"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_BEDTIME_MINS = "bedtime_mins"
    private const val KEY_BUFFER_MINS = "buffer_mins"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Bedtime Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Gentle reminders before your scheduled ZappFeed Sleep Mode begins."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncAndSchedule(
        context: Context,
        sleepModeEnabled: Boolean,
        reminderEnabled: Boolean,
        bedtimeMinutes: Int,
        bufferMinutes: Int
    ) {
        val appContext = context.applicationContext
        val safeBedtime = ((bedtimeMinutes % 1440) + 1440) % 1440
        val safeBuffer = bufferMinutes.coerceIn(0, 120)

        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SLEEP_ENABLED, sleepModeEnabled)
            .putBoolean(KEY_REMINDER_ENABLED, reminderEnabled)
            .putInt(KEY_BEDTIME_MINS, safeBedtime)
            .putInt(KEY_BUFFER_MINS, safeBuffer)
            .apply()

        if (sleepModeEnabled && reminderEnabled) {
            ensureChannel(appContext)
            scheduleNext(appContext, safeBedtime, safeBuffer)
        } else {
            cancel(appContext)
        }
    }

    fun rescheduleFromSaved(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sleepEnabled = prefs.getBoolean(KEY_SLEEP_ENABLED, false)
        val reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true)
        if (!sleepEnabled || !reminderEnabled) {
            cancel(appContext)
            return
        }
        val bedtime = prefs.getInt(KEY_BEDTIME_MINS, 45)
        val buffer = prefs.getInt(KEY_BUFFER_MINS, 30)
        ensureChannel(appContext)
        scheduleNext(appContext, bedtime, buffer)
    }

    fun savedReminderCopy(context: Context): Pair<Int, Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_BEDTIME_MINS, 45) to prefs.getInt(KEY_BUFFER_MINS, 30)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(reminderPendingIntent(context.applicationContext))
    }

    internal fun computeNextTriggerMillis(
        nowMillis: Long,
        bedtimeMinutes: Int,
        bufferMinutes: Int
    ): Long {
        val triggerMinutes = (((bedtimeMinutes - bufferMinutes) % 1440) + 1440) % 1440
        val hour = triggerMinutes / 60
        val minute = triggerMinutes % 60
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 30_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleNext(context: Context, bedtimeMinutes: Int, bufferMinutes: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = computeNextTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            bedtimeMinutes = bedtimeMinutes,
            bufferMinutes = bufferMinutes
        )
        val pendingIntent = reminderPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BedtimeReminderReceiver::class.java).apply {
            action = ACTION_BEDTIME_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
