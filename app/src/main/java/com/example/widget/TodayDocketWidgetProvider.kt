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
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Android Home Screen Widget displaying Today's Hearings count, Pending Reminders count,
 * next scheduled hearing, and next alarm reminder right on the advocate's home screen.
 */
class TodayDocketWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val component = ComponentName(appCtx, TodayDocketWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateWidget(appCtx, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = LocalUserDataStore(context.applicationContext).loadWidgetDocketSnapshot()
            val todayFormatted = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM"))

            val views = RemoteViews(context.packageName, R.layout.widget_today_docket).apply {
                setTextViewText(R.id.widget_date_label, todayFormatted)
                setTextViewText(R.id.widget_hearings_count, snapshot.todaysHearingsCount.toString())
                setTextViewText(R.id.widget_reminders_count, snapshot.pendingRemindersCount.toString())

                val hearingLine = snapshot.nextHearingTitle.ifBlank {
                    "No hearings scheduled today"
                }
                val hearingSub = snapshot.nextHearingSubtitle.ifBlank {
                    "Tap to open Calendar & My Cases (${snapshot.totalSavedCasesCount} saved)"
                }
                setTextViewText(R.id.widget_next_hearing_title, hearingLine)
                setTextViewText(R.id.widget_next_hearing_sub, hearingSub)

                val reminderLine = if (snapshot.nextReminderTitle.isNotBlank()) {
                    "⏰ ${snapshot.nextReminderTimeLabel.ifBlank { "Upcoming" }} — ${snapshot.nextReminderTitle}"
                } else {
                    "⏰ No pending reminder alarms"
                }
                setTextViewText(R.id.widget_next_reminder_line, reminderLine)

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    4020,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
