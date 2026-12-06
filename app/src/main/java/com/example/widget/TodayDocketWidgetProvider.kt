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
            val store = LocalUserDataStore(context.applicationContext)
            val snapshot = store.loadWidgetDocketSnapshot()
            val today = LocalDate.now()
            val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val todayFormatted = today.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))

            val isSnapshotCurrentDay = snapshot.updatedDateIso == todayIso
            val todaysHearings = snapshot.upcomingHearings.filter { it.nextHearingDateIso == todayIso }
            val nextUpcomingHearing = snapshot.upcomingHearings
                .filter { it.nextHearingDateIso >= todayIso }
                .minByOrNull { it.nextHearingDateIso }

            val effectiveTodaysCount = if (isSnapshotCurrentDay) {
                snapshot.todaysHearingsCount
            } else {
                todaysHearings.size
            }

            val allPendingReminders = store.loadAllStoredReminders()
                .filter { !it.isCompleted && it.dateIso >= todayIso }
                .sortedWith(compareBy({ it.dateIso }, { it.timeText }))
            val effectivePendingRemindersCount = if (isSnapshotCurrentDay) {
                snapshot.pendingRemindersCount
            } else {
                allPendingReminders.size
            }

            val hearingLine = if (isSnapshotCurrentDay && snapshot.nextHearingTitle.isNotBlank()) {
                snapshot.nextHearingTitle
            } else {
                val target = todaysHearings.firstOrNull() ?: nextUpcomingHearing
                if (target != null) {
                    "${target.caseNumber.ifBlank { target.title }} — ${target.title}".take(80)
                } else {
                    "No hearings scheduled today"
                }
            }
            val hearingSub = if (isSnapshotCurrentDay && snapshot.nextHearingSubtitle.isNotBlank()) {
                snapshot.nextHearingSubtitle
            } else {
                val target = todaysHearings.firstOrNull() ?: nextUpcomingHearing
                if (target != null) {
                    val dateLabel = if (target.nextHearingDateIso == todayIso) "Today" else target.nextHearingDateIso
                    listOf(dateLabel, target.courtHall, target.stage).filter { it.isNotBlank() }.joinToString(" • ")
                } else {
                    "Tap to open Calendar & My Cases (${snapshot.totalSavedCasesCount} saved)"
                }
            }

            val nextRem = allPendingReminders.firstOrNull()
            val reminderLine = when {
                isSnapshotCurrentDay && snapshot.nextReminderTitle.isNotBlank() ->
                    "⏰ ${snapshot.nextReminderTimeLabel.ifBlank { "Upcoming" }} — ${snapshot.nextReminderTitle}"
                nextRem != null ->
                    "⏰ ${if (nextRem.dateIso == todayIso) nextRem.formattedTime12h else "${nextRem.dateIso} ${nextRem.formattedTime12h}"} — ${nextRem.title}"
                else ->
                    "⏰ No pending reminder alarms"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_today_docket).apply {
                setTextViewText(R.id.widget_date_label, todayFormatted)
                setTextViewText(R.id.widget_hearings_count, effectiveTodaysCount.toString())
                setTextViewText(R.id.widget_reminders_count, effectivePendingRemindersCount.toString())
                setTextViewText(R.id.widget_next_hearing_title, hearingLine)
                setTextViewText(R.id.widget_next_hearing_sub, hearingSub)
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
