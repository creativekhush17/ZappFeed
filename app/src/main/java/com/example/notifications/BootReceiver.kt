package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = FocusPreferences(appContext).preferencesFlow.first()
                val schedules = FocusDatabase.getInstance(appContext)
                    .focusDao()
                    .observeAllDaySchedules()
                    .first()
                SleepReminderScheduler.sync(appContext, prefs, schedules)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
