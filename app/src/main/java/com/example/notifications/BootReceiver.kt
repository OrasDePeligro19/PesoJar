package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.UserPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesStore(appContext).getPreferencesOnce()
                if (prefs.reminderEnabled) {
                    ReminderScheduler.scheduleDailyReminder(
                        appContext,
                        prefs.reminderHour,
                        prefs.reminderMinute
                    )
                }
                if (prefs.weeklyRecapEnabled) {
                    ReminderScheduler.scheduleWeeklyRecap(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
