package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SleepReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = FocusPreferences(appContext).preferencesFlow.first()
                val schedules = FocusDatabase.getInstance(appContext)
                    .focusDao()
                    .observeAllDaySchedules()
                    .first()

                if (prefs.sleepModeEnabled && prefs.sleepReminderEnabled) {
                    showNotification(
                        context = appContext,
                        bedtimeLabel = intent?.getStringExtra(SleepReminderScheduler.EXTRA_BEDTIME_FORMATTED).orEmpty(),
                        bufferMinutes = intent?.getIntExtra(SleepReminderScheduler.EXTRA_BUFFER_MINUTES, prefs.sleepBufferMinutes)
                            ?: prefs.sleepBufferMinutes
                    )
                    SleepReminderScheduler.sync(appContext, prefs, schedules)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(
        context: Context,
        bedtimeLabel: String,
        bufferMinutes: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bedtime Wind-Down",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle reminders before After Hours locks distracting feeds"
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = when {
            bufferMinutes > 0 && bedtimeLabel.isNotBlank() ->
                "Wind-down active · feeds lock until morning (bedtime $bedtimeLabel)."
            bedtimeLabel.isNotBlank() ->
                "After Hours started at $bedtimeLabel. Put the phone down & rest well."
            else ->
                "After Hours is active. Your feeds are resting until morning."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Time to log off")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "zappfeed_sleep_reminders"
        private const val NOTIFICATION_ID = 4102
    }
}
