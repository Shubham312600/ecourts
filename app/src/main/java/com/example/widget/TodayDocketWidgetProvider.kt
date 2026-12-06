package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Widget 1 — Upgraded Scrollable Today's Courtroom Docket (4×3 / 4×4).
 * Displays live Today / Alarms / Saved Cases counters, a scrollable ListView of all upcoming hearings
 * with tap-to-open Case History deep links, 1-tap Morning Brief, and instant Refresh.
 */
class TodayDocketWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        if (intent?.action == ACTION_REFRESH_DOCKET) {
            WidgetUpdateHub.updateAllWidgets(context.applicationContext)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
        WidgetMidnightRefreshReceiver.scheduleNextMidnightRefresh(context)
    }

    companion object {
        const val ACTION_REFRESH_DOCKET = "com.example.widget.ACTION_REFRESH_DOCKET"

        @Suppress("DEPRECATION")
        fun updateAllWidgets(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val component = ComponentName(appCtx, TodayDocketWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return
                ids.forEach { id ->
                    updateWidget(appCtx, manager, id)
                }
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_docket_list)
            }
        }

        @Suppress("DEPRECATION")
        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val store = LocalUserDataStore(context.applicationContext)
            val snapshot = store.loadWidgetDocketSnapshot()
            val today = LocalDate.now()
            val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val todayFormatted = today.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))

            val isSnapshotCurrentDay = snapshot.updatedDateIso == todayIso
            val todaysHearings = snapshot.upcomingHearings.filter { it.nextHearingDateIso == todayIso }
            val effectiveTodaysCount = if (isSnapshotCurrentDay) {
                snapshot.todaysHearingsCount
            } else {
                todaysHearings.size
            }

            val allPendingReminders = store.loadAllStoredReminders()
                .filter { !it.isCompleted && it.dateIso >= todayIso }
                .sortedWith(compareBy({ it.dateIso }, { it.timeText }))
            val effectivePendingRemindersCount = allPendingReminders.size

            val nextRem = allPendingReminders.firstOrNull()
            val reminderLine = when {
                nextRem != null ->
                    "⏰ ${if (nextRem.dateIso == todayIso) nextRem.formattedTime12h else "${nextRem.dateIso} ${nextRem.formattedTime12h}"} — ${nextRem.title}"
                isSnapshotCurrentDay && snapshot.nextReminderTitle.isNotBlank() ->
                    "⏰ ${snapshot.nextReminderTimeLabel.ifBlank { "Upcoming" }} — ${snapshot.nextReminderTitle}"
                else ->
                    "⏰ No pending reminder alarms"
            }

            val serviceIntent = Intent(context, DocketWidgetRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }

            val refreshIntent = Intent(context, TodayDocketWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_DOCKET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                4101 + appWidgetId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Explicit mutable template required on Android 14+ for ListView row fill-in intents
            val itemTemplateIntent = Intent(context, MainActivity::class.java).apply {
                action = "com.example.widget.DOCKET_ITEM_CLICK"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val itemTemplatePending = PendingIntent.getActivity(
                context,
                4150 + appWidgetId,
                itemTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            val calendarPending = WidgetDeepLink.buildLaunchPendingIntent(
                context = context,
                requestCode = 4110 + appWidgetId,
                action = WidgetDeepLink.ACTION_OPEN_CALENDAR
            )
            val briefPending = WidgetDeepLink.buildLaunchPendingIntent(
                context = context,
                requestCode = 4120 + appWidgetId,
                action = WidgetDeepLink.ACTION_RUN_MORNING_BRIEF
            )
            val addReminderPending = WidgetDeepLink.buildLaunchPendingIntent(
                context = context,
                requestCode = 4130 + appWidgetId,
                action = WidgetDeepLink.ACTION_OPEN_ADD_REMINDER
            )

            val views = RemoteViews(context.packageName, R.layout.widget_today_docket).apply {
                setTextViewText(R.id.widget_date_label, todayFormatted)
                setTextViewText(R.id.widget_hearings_count, effectiveTodaysCount.toString())
                setTextViewText(R.id.widget_reminders_count, effectivePendingRemindersCount.toString())
                setTextViewText(R.id.widget_saved_count, snapshot.totalSavedCasesCount.toString())
                setTextViewText(R.id.widget_next_reminder_line, reminderLine)
                setTextViewText(
                    R.id.widget_empty_sub,
                    "Tap to open Calendar & My Cases (${snapshot.totalSavedCasesCount} saved)"
                )

                setRemoteAdapter(R.id.widget_docket_list, serviceIntent)
                setEmptyView(R.id.widget_docket_list, R.id.widget_docket_empty)
                setPendingIntentTemplate(R.id.widget_docket_list, itemTemplatePending)

                setOnClickPendingIntent(R.id.widget_docket_header, calendarPending)
                setOnClickPendingIntent(R.id.widget_stat_today, calendarPending)
                setOnClickPendingIntent(R.id.widget_stat_saved, calendarPending)
                setOnClickPendingIntent(R.id.widget_docket_empty, calendarPending)
                setOnClickPendingIntent(R.id.widget_stat_reminders, addReminderPending)
                setOnClickPendingIntent(R.id.widget_next_reminder_line, addReminderPending)
                setOnClickPendingIntent(R.id.widget_btn_brief, briefPending)
                setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
