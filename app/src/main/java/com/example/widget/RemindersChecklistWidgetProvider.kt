package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.R
import com.example.alarm.ReminderAlarmScheduler
import com.example.alarm.ReminderAlarmState
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Widget 3 — Reminders & Deadlines Interactive Checklist (4×2 / 4×3).
 * Shows all pending reminders with countdown badges and lets the user check off (✓)
 * reminders directly on the home screen (cancelling its AlarmManager alarm & syncing state).
 */
class RemindersChecklistWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        val appCtx = context.applicationContext
        if (intent?.action == ACTION_WIDGET_ITEM_CLICK) {
            val rowAction = intent.getStringExtra(EXTRA_ROW_ACTION).orEmpty()
            val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID).orEmpty()
            val userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty()
            val dateIso = intent.getStringExtra(WidgetDeepLink.EXTRA_DATE_ISO)
            if (rowAction == ROW_ACTION_COMPLETE && reminderId.isNotBlank()) {
                val store = LocalUserDataStore(appCtx)
                val changed = store.markReminderCompleted(userId, reminderId)
                ReminderAlarmScheduler.cancelReminderAlarm(appCtx, reminderId)
                if (changed) {
                    ReminderAlarmState.emitReminderCompleted(reminderId)
                }
                WidgetUpdateHub.updateAllWidgets(appCtx)
            } else {
                val launch = WidgetDeepLink.buildLaunchIntent(
                    context = appCtx,
                    action = WidgetDeepLink.ACTION_OPEN_CALENDAR,
                    dateIso = dateIso
                )
                runCatching { appCtx.startActivity(launch) }
            }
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
        const val ACTION_WIDGET_ITEM_CLICK = "com.example.widget.ACTION_REMINDER_ITEM_CLICK"
        const val EXTRA_ROW_ACTION = "extra_row_action"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_USER_ID = "extra_user_id"
        const val ROW_ACTION_COMPLETE = "complete"
        const val ROW_ACTION_OPEN = "open"

        @Suppress("DEPRECATION")
        fun updateAllWidgets(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val component = ComponentName(appCtx, RemindersChecklistWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return
                ids.forEach { id ->
                    updateWidget(appCtx, manager, id)
                }
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_reminders_list)
            }
        }

        @Suppress("DEPRECATION")
        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val store = LocalUserDataStore(context.applicationContext)
            val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val pending = store.loadAllStoredReminders().filter { !it.isCompleted }
            val overdueCount = pending.count { it.dateIso < todayIso }
            val subtitle = when {
                pending.isEmpty() -> "No pending reminders"
                overdueCount > 0 -> "${pending.size} pending • $overdueCount overdue"
                else -> "${pending.size} pending alarm${if (pending.size == 1) "" else "s"}"
            }

            val serviceIntent = Intent(context, RemindersWidgetRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }

            // Explicit mutable broadcast template for per-row Check-off and Open actions (Android 14+ safe)
            val templateIntent = Intent(context, RemindersChecklistWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_ITEM_CLICK
            }
            val templatePending = PendingIntent.getBroadcast(
                context,
                4350 + appWidgetId,
                templateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            val addPending = WidgetDeepLink.buildLaunchPendingIntent(
                context = context,
                requestCode = 4310 + appWidgetId,
                action = WidgetDeepLink.ACTION_OPEN_ADD_REMINDER
            )
            val openCalendarPending = WidgetDeepLink.buildLaunchPendingIntent(
                context = context,
                requestCode = 4320 + appWidgetId,
                action = WidgetDeepLink.ACTION_OPEN_CALENDAR
            )

            val views = RemoteViews(context.packageName, R.layout.widget_reminders_checklist).apply {
                setTextViewText(R.id.widget_reminders_subtitle, subtitle)
                setRemoteAdapter(R.id.widget_reminders_list, serviceIntent)
                setEmptyView(R.id.widget_reminders_list, R.id.widget_reminders_empty)
                setPendingIntentTemplate(R.id.widget_reminders_list, templatePending)
                setOnClickPendingIntent(R.id.widget_reminders_btn_add, addPending)
                setOnClickPendingIntent(R.id.widget_reminders_header, openCalendarPending)
                setOnClickPendingIntent(R.id.widget_reminders_empty, addPending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
