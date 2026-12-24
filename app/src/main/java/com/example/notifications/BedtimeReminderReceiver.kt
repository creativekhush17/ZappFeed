package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Posts gentle local bedtime reminder notifications and reschedules after
 * boot, app update, or clock/timezone changes.
 */
class BedtimeReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == BedtimeReminderScheduler.ACTION_BEDTIME_REMINDER) {
            showNotification(context)
        }
        // Always schedule the next day's reminder (and recover on boot/time change)
        BedtimeReminderScheduler.rescheduleFromSaved(context)
    }

    private fun showNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        BedtimeReminderScheduler.ensureChannel(context)
        val (_, bufferMins) = BedtimeReminderScheduler.savedReminderCopy(context)
        val message = if (bufferMins > 0) {
            "Sleep Mode starts in $bufferMins min. Time to wrap up and wind down."
        } else {
            "Sleep Mode is starting now. Give your mind a quiet night."
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BedtimeReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Wind down with ZappFeed")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(BedtimeReminderScheduler.NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently — fail safely
        }
    }
}
