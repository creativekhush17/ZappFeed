package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppPreferences
import com.example.data.local.DayScheduleEntity
import com.example.domain.SleepEvaluator
import java.util.Calendar

/**
 * Schedules real local bedtime wind-down notifications using AlarmManager.
 * Uses setAndAllowWhileIdle so no restricted SCHEDULE_EXACT_ALARM permission is needed on Play Store.
 */
object SleepReminderScheduler {

    private const val REQUEST_CODE_BEDTIME = 4102
    const val EXTRA_BEDTIME_FORMATTED = "extra_bedtime_formatted"
    const val EXTRA_BUFFER_MINUTES = "extra_buffer_minutes"

    fun sync(
        context: Context,
        prefs: AppPreferences,
        schedules: List<DayScheduleEntity>
    ) {
        if (!prefs.sleepModeEnabled || !prefs.sleepReminderEnabled) {
            cancel(context)
            return
        }

        val triggerAtMillis = computeNextTriggerMillis(prefs, schedules) ?: run {
            cancel(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra(EXTRA_BEDTIME_FORMATTED, SleepEvaluator.formatTime12h(prefs.defaultBedtimeMinutes))
            putExtra(EXTRA_BUFFER_MINUTES, prefs.sleepBufferMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BEDTIME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if OEM restricts alarm scheduling
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, SleepReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BEDTIME,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun computeNextTriggerMillis(
        prefs: AppPreferences,
        schedules: List<DayScheduleEntity>
    ): Long? {
        val now = Calendar.getInstance()
        val nowMs = now.timeInMillis

        for (dayOffset in 0..7) {
            val candidate = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dow = calendarDayToIso(candidate.get(Calendar.DAY_OF_WEEK))
            val sched = schedules.firstOrNull { it.dayOfWeek == dow }
            val enabled = sched?.enabled ?: true
            if (!enabled) continue

            val bedtimeMins = if (sched?.useCustomTime == true) {
                sched.bedtimeMinutes
            } else {
                prefs.defaultBedtimeMinutes
            }
            val reminderMins = ((bedtimeMins - prefs.sleepBufferMinutes) % 1440 + 1440) % 1440
            candidate.set(Calendar.HOUR_OF_DAY, reminderMins / 60)
            candidate.set(Calendar.MINUTE, reminderMins % 60)
            candidate.set(Calendar.SECOND, 0)
            candidate.set(Calendar.MILLISECOND, 0)

            // Require at least 30 seconds in the future so re-scheduling right after firing picks tomorrow
            if (candidate.timeInMillis > nowMs + 30_000L) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    private fun calendarDayToIso(calendarDow: Int): Int = when (calendarDow) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> 7
    }
}
