package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.SavingsRepository
import com.example.data.UserPreferencesStore
import com.example.domain.CalendarDate
import com.example.domain.ChallengeCalculator
import com.example.domain.ReminderMode
import com.example.domain.formatPeso
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "pesojar_daily_reminder"
    private const val DAILY_ALARM_REQUEST_CODE = 4001
    private const val WEEKLY_ALARM_REQUEST_CODE = 4002
    private const val DAILY_NOTIFICATION_ID = 4101
    private const val WEEKLY_NOTIFICATION_ID = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            nextTriggerMillis(hour, minute),
            AlarmManager.INTERVAL_DAY,
            buildDailyPendingIntent(context)
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildDailyPendingIntent(context))
    }

    fun scheduleWeeklyRecap(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            nextSundayEveningMillis(),
            AlarmManager.INTERVAL_DAY * 7L,
            buildWeeklyPendingIntent(context)
        )
    }

    fun cancelWeeklyRecap(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildWeeklyPendingIntent(context))
    }

    suspend fun postSmartNotification(context: Context, forceTest: Boolean = false) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val prefsStore = UserPreferencesStore(context)
        val prefs = prefsStore.getPreferencesOnce()
        val repo = SavingsRepository(
            AppDatabase.getInstance(context).savingsDao(),
            prefsStore
        )
        val (activeJar, checkIns, freezes) = repo.getActiveJarSnapshot()
        val today = CalendarDate.today()

        val title: String
        val body: String
        if (activeJar != null) {
            val analytics = ChallengeCalculator.buildAnalytics(activeJar, checkIns, freezes, today)
            if (!forceTest && analytics.isTodaySaved && activeJar.year == today.year) {
                return
            }
            val mode = ReminderMode.fromKey(prefs.reminderMode)
            val amountLabel = formatPeso(analytics.todayTargetAmount)
            if (forceTest) {
                title = "PesoJar reminder preview"
                body = "Your daily nudge is active! Today's target for ${activeJar.name} is $amountLabel."
            } else if (mode == ReminderMode.STREAK_GUARD && analytics.currentStreak > 0) {
                title = "Keep your ${analytics.currentStreak}-day streak alive"
                body = "Drop $amountLabel into ${activeJar.name} today (${today.shortLabel})."
            } else {
                title = "Day ${analytics.todayDayOfYear}: Save $amountLabel"
                body = "Tap to check off ${today.shortLabel} in ${activeJar.name}."
            }
        } else {
            title = if (forceTest) "PesoJar reminder preview" else "Time to save today"
            body = "Open PesoJar to log today's peso deposit."
        }

        postNotification(context, DAILY_NOTIFICATION_ID, title, body)
    }

    suspend fun postWeeklyRecapNotification(context: Context, forceTest: Boolean = false) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val prefsStore = UserPreferencesStore(context)
        val repo = SavingsRepository(
            AppDatabase.getInstance(context).savingsDao(),
            prefsStore
        )
        val (activeJar, checkIns, freezes) = repo.getActiveJarSnapshot()
        val today = CalendarDate.today()

        val sevenDaysAgoMillis = System.currentTimeMillis() - (7L * 24L * 60L * 60L * 1000L)
        val weekEntries = checkIns.filter { it.savedAt >= sevenDaysAgoMillis }
        val weekTotal = weekEntries.sumOf { it.savedAmount }

        val title: String
        val body: String
        if (activeJar != null) {
            val analytics = ChallengeCalculator.buildAnalytics(activeJar, checkIns, freezes, today)
            val prefix = if (forceTest) "Weekly Recap Preview: " else "Weekly Recap: "
            title = "$prefix${formatPeso(weekTotal)} saved!"
            body = if (weekEntries.isEmpty()) {
                "Fresh week ahead for ${activeJar.name}! Rank: ${analytics.rankInfo.current.title}. Tap to drop today's ${formatPeso(analytics.todayTargetAmount)}."
            } else {
                "You logged ${weekEntries.size} day${if (weekEntries.size == 1) "" else "s"} in the last 7 days · Total: ${formatPeso(analytics.savedTotal)} (${analytics.rankInfo.current.title})."
            }
        } else {
            title = "Your Weekly PesoJar Recap"
            body = "Open PesoJar to review your weekly progress."
        }

        postNotification(context, WEEKLY_NOTIFICATION_ID, title, body)
    }

    private fun postNotification(context: Context, id: Int, title: String, body: String) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_jar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    private fun buildDailyPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            DAILY_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildWeeklyPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WeeklyRecapReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            WEEKLY_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun nextSundayEveningMillis(): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 7)
        }
        return target.timeInMillis
    }
}
