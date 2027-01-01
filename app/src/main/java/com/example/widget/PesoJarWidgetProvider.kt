package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.SavingsRepository
import com.example.data.UserPreferencesStore
import com.example.domain.CalendarDate
import com.example.domain.ChallengeCalculator
import com.example.domain.formatPeso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PesoJarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refreshAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TODAY) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = SavingsRepository(
                        AppDatabase.getInstance(appContext).savingsDao(),
                        UserPreferencesStore(appContext)
                    )
                    repo.ensureDefaultJarExists()
                    val (activeJar, _, _) = repo.getActiveJarSnapshot()
                    if (activeJar != null) {
                        val today = CalendarDate.today()
                        val doy = if (activeJar.year == today.year) today.dayOfYear else 1
                        repo.toggleDay(activeJar, doy)
                    }
                    refreshAllWidgets(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TODAY = "com.example.widget.ACTION_TOGGLE_TODAY"

        fun triggerRefresh(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                refreshAllWidgets(appContext)
            }
        }

        suspend fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PesoJarWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) return

            val repo = SavingsRepository(
                AppDatabase.getInstance(context).savingsDao(),
                UserPreferencesStore(context)
            )
            repo.ensureDefaultJarExists()
            val (activeJar, checkIns, freezes) = repo.getActiveJarSnapshot()
            val today = CalendarDate.today()

            val views = RemoteViews(context.packageName, R.layout.widget_pesojar)

            if (activeJar != null) {
                val analytics = ChallengeCalculator.buildAnalytics(activeJar, checkIns, freezes, today)
                views.setTextViewText(R.id.widget_jar_name, activeJar.name)
                views.setTextViewText(R.id.widget_total_saved, formatPeso(analytics.savedTotal))
                views.setTextViewText(
                    R.id.widget_subtitle,
                    "Day ${analytics.todayDayOfYear} · ${analytics.currentStreak}d streak · ${analytics.rankInfo.current.title}"
                )
                views.setTextViewText(
                    R.id.widget_save_button,
                    if (analytics.isTodaySaved) "Saved ✓" else "Save ${formatPeso(analytics.todayTargetAmount)}"
                )
            }

            // Clicking body opens app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                10,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            // Clicking button saves/toggles today straight from home screen
            val toggleIntent = Intent(context, PesoJarWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TODAY
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                11,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_save_button, togglePending)

            widgetIds.forEach { id ->
                manager.updateAppWidget(id, views)
            }
        }
    }
}
