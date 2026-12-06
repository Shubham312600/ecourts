package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Widget 4 — Single Pinned Case Countdown Card (2×2 / 4×2).
 * Supports pinning any saved case per widget instance via PinnedCaseWidgetConfigActivity,
 * cycling through saved cases with ›, live countdown badge, unread change indicator,
 * 1-tap Open Case History, and 1-tap WhatsApp Client Update.
 */
class PinnedCaseWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        if (intent?.action == ACTION_CYCLE_PINNED_CASE) {
            val appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appCtx = context.applicationContext
                LocalUserDataStore(appCtx).cyclePinnedCaseForWidget(appWidgetId)
                val manager = AppWidgetManager.getInstance(appCtx)
                updateWidget(appCtx, manager, appWidgetId)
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

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val store = LocalUserDataStore(context.applicationContext)
        appWidgetIds.forEach { widgetId ->
            store.removePinnedCaseIdForWidget(widgetId)
        }
    }

    companion object {
        const val ACTION_CYCLE_PINNED_CASE = "com.example.widget.ACTION_CYCLE_PINNED_CASE"

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val component = ComponentName(appCtx, PinnedCaseWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateWidget(appCtx, manager, id)
                }
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val store = LocalUserDataStore(context.applicationContext)
            val snapshot = store.loadWidgetDocketSnapshot()
            val allCases = snapshot.savedCasesSummary.ifEmpty { snapshot.upcomingHearings }
            val pinnedId = store.getPinnedCaseIdForWidget(appWidgetId)
            val today = LocalDate.now()
            val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)

            val pinnedCase = allCases.firstOrNull { it.caseId == pinnedId }
                ?: snapshot.upcomingHearings.firstOrNull { it.nextHearingDateIso >= todayIso }
                ?: allCases.firstOrNull()

            val cycleIntent = Intent(context, PinnedCaseWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_PINNED_CASE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val cyclePending = PendingIntent.getBroadcast(
                context,
                4400 + appWidgetId,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_pinned_case)

            if (pinnedCase == null) {
                val openCalendarPending = WidgetDeepLink.buildLaunchPendingIntent(
                    context = context,
                    requestCode = 4420 + appWidgetId,
                    action = WidgetDeepLink.ACTION_OPEN_CALENDAR
                )
                views.setTextViewText(R.id.widget_pinned_countdown, "PIN A CASE")
                views.setInt(R.id.widget_pinned_countdown, "setBackgroundResource", R.drawable.widget_cyan_pill_bg)
                views.setTextColor(R.id.widget_pinned_countdown, 0xFF00E5F5.toInt())
                views.setViewVisibility(R.id.widget_pinned_alert_dot, View.GONE)
                views.setTextViewText(R.id.widget_pinned_case_number, "No Saved Cases Yet")
                views.setTextViewText(R.id.widget_pinned_case_title, "Add a case in eCourts AI to pin it here")
                views.setTextViewText(R.id.widget_pinned_case_meta, "Tap to open My Cases")
                views.setOnClickPendingIntent(R.id.widget_pinned_body, openCalendarPending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_open, openCalendarPending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_share, openCalendarPending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_cycle, cyclePending)
            } else {
                val parsedDate = runCatching {
                    LocalDate.parse(pinnedCase.nextHearingDateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                }.getOrNull()
                val diff = parsedDate?.let { ChronoUnit.DAYS.between(today, it) }

                val countdownText = when {
                    diff == null -> pinnedCase.status.uppercase()
                    diff == 0L -> "TODAY"
                    diff == 1L -> "TOMORROW"
                    diff in 2L..99L -> "IN $diff DAYS"
                    diff > 99L -> parsedDate.format(DateTimeFormatter.ofPattern("dd MMM yy"))
                    else -> "LAST: ${parsedDate.format(DateTimeFormatter.ofPattern("dd MMM"))}"
                }
                val badgeBg = when {
                    diff == 0L -> R.drawable.widget_danger_pill_bg
                    diff == 1L -> R.drawable.widget_gold_pill_bg
                    else -> R.drawable.widget_cyan_pill_bg
                }
                val badgeColor = when {
                    diff == 0L -> 0xFFFF9AA5.toInt()
                    diff == 1L -> 0xFFFFE08A.toInt()
                    else -> 0xFF00E5F5.toInt()
                }

                val metaText = listOf(
                    parsedDate?.format(DateTimeFormatter.ofPattern("dd MMM yyyy")).orEmpty(),
                    pinnedCase.courtHall,
                    pinnedCase.stage
                ).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { pinnedCase.cnrNumber.ifBlank { "Saved Case" } }

                val openCasePending = WidgetDeepLink.buildLaunchPendingIntent(
                    context = context,
                    requestCode = 4450 + appWidgetId,
                    action = WidgetDeepLink.ACTION_OPEN_CASE,
                    caseId = pinnedCase.caseId,
                    cnrNumber = pinnedCase.cnrNumber.takeIf { it.isNotBlank() }
                )
                val shareCasePending = WidgetDeepLink.buildLaunchPendingIntent(
                    context = context,
                    requestCode = 4480 + appWidgetId,
                    action = WidgetDeepLink.ACTION_SHARE_CASE_WHATSAPP,
                    caseId = pinnedCase.caseId,
                    cnrNumber = pinnedCase.cnrNumber.takeIf { it.isNotBlank() }
                )

                views.setTextViewText(R.id.widget_pinned_countdown, countdownText)
                views.setInt(R.id.widget_pinned_countdown, "setBackgroundResource", badgeBg)
                views.setTextColor(R.id.widget_pinned_countdown, badgeColor)
                views.setViewVisibility(
                    R.id.widget_pinned_alert_dot,
                    if (pinnedCase.hasUnreadChangeAlert) View.VISIBLE else View.GONE
                )
                views.setTextViewText(
                    R.id.widget_pinned_case_number,
                    pinnedCase.caseNumber.ifBlank { pinnedCase.cnrNumber.ifBlank { "Case" } }
                )
                views.setTextViewText(
                    R.id.widget_pinned_case_title,
                    pinnedCase.title.ifBlank { pinnedCase.caseNumber }
                )
                views.setTextViewText(R.id.widget_pinned_case_meta, metaText)

                views.setOnClickPendingIntent(R.id.widget_pinned_body, openCasePending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_open, openCasePending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_share, shareCasePending)
                views.setOnClickPendingIntent(R.id.widget_pinned_btn_cycle, cyclePending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
