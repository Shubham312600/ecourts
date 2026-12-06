package com.example.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.CalendarReminder
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * RemoteViewsService backing Widget 3's interactive Reminders & Deadlines Checklist.
 */
class RemindersWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return RemindersRemoteViewsFactory(applicationContext)
    }
}

private class RemindersRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var reminders: List<CalendarReminder> = emptyList()

    override fun onCreate() {
        loadReminders()
    }

    override fun onDataSetChanged() {
        loadReminders()
    }

    private fun loadReminders() {
        val store = LocalUserDataStore(context)
        reminders = store.loadAllStoredReminders()
            .filter { !it.isCompleted }
            .sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }))
            .take(30)
    }

    override fun onDestroy() {
        reminders = emptyList()
    }

    override fun getCount(): Int = reminders.size

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_reminder_row_item)
        val reminder = reminders.getOrNull(position) ?: return row

        val today = LocalDate.now()
        val parsedDate = runCatching {
            LocalDate.parse(reminder.dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
        val diffDays = parsedDate?.let { ChronoUnit.DAYS.between(today, it) }

        val badgeText = when {
            diffDays == null -> reminder.dateIso
            diffDays < 0L -> "OVERDUE"
            diffDays == 0L -> "TODAY"
            diffDays == 1L -> "TOMORROW"
            diffDays <= 30L -> "IN ${diffDays}D"
            else -> parsedDate.format(DateTimeFormatter.ofPattern("dd MMM"))
        }
        val badgeBg = when {
            diffDays != null && diffDays < 0L -> R.drawable.widget_danger_pill_bg
            diffDays == 0L -> R.drawable.widget_gold_pill_bg
            else -> R.drawable.widget_cyan_pill_bg
        }
        val badgeColor = when {
            diffDays != null && diffDays < 0L -> 0xFFFF9AA5.toInt()
            diffDays == 0L -> 0xFFFFE08A.toInt()
            else -> 0xFF00E5F5.toInt()
        }

        val timeAndNote = listOfNotNull(
            reminder.formattedTime12h,
            reminder.notes?.takeIf { it.isNotBlank() }
        ).joinToString(" • ")

        row.setTextViewText(R.id.widget_reminder_row_title, reminder.title)
        row.setTextViewText(R.id.widget_reminder_row_time, timeAndNote)
        row.setTextViewText(R.id.widget_reminder_row_badge, badgeText)
        row.setInt(R.id.widget_reminder_row_badge, "setBackgroundResource", badgeBg)
        row.setTextColor(R.id.widget_reminder_row_badge, badgeColor)

        val checkFillIn = Intent().apply {
            putExtra(RemindersChecklistWidgetProvider.EXTRA_ROW_ACTION, RemindersChecklistWidgetProvider.ROW_ACTION_COMPLETE)
            putExtra(RemindersChecklistWidgetProvider.EXTRA_REMINDER_ID, reminder.id)
            putExtra(RemindersChecklistWidgetProvider.EXTRA_USER_ID, reminder.userId)
        }
        row.setOnClickFillInIntent(R.id.widget_reminder_btn_check, checkFillIn)

        val openFillIn = Intent().apply {
            putExtra(RemindersChecklistWidgetProvider.EXTRA_ROW_ACTION, RemindersChecklistWidgetProvider.ROW_ACTION_OPEN)
            putExtra(RemindersChecklistWidgetProvider.EXTRA_REMINDER_ID, reminder.id)
            putExtra(WidgetDeepLink.EXTRA_DATE_ISO, reminder.dateIso)
        }
        row.setOnClickFillInIntent(R.id.widget_reminder_text_area, openFillIn)
        row.setOnClickFillInIntent(R.id.widget_reminder_row_badge, openFillIn)

        return row
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = reminders.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
