package com.example.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.CachedHearingAlarmTarget
import com.example.data.LocalUserDataStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * RemoteViewsService backing Widget 1's scrollable courtroom docket list.
 */
class DocketWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return DocketRemoteViewsFactory(applicationContext)
    }
}

private class DocketRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<CachedHearingAlarmTarget> = emptyList()

    override fun onCreate() {
        loadItems()
    }

    override fun onDataSetChanged() {
        loadItems()
    }

    private fun loadItems() {
        val store = LocalUserDataStore(context)
        val snapshot = store.loadWidgetDocketSnapshot()
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val upcoming = snapshot.upcomingHearings
            .filter { it.nextHearingDateIso >= todayIso }
            .sortedBy { it.nextHearingDateIso }
        items = if (upcoming.isNotEmpty()) {
            upcoming.take(30)
        } else {
            snapshot.savedCasesSummary.take(15)
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_docket_row_item)
        val item = items.getOrNull(position) ?: return row

        val today = LocalDate.now()
        val parsedDate = runCatching {
            LocalDate.parse(item.nextHearingDateIso, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
        val daysUntil = parsedDate?.let { ChronoUnit.DAYS.between(today, it) }

        val badgeText = when {
            daysUntil == null -> "SAVED"
            daysUntil == 0L -> "TODAY"
            daysUntil == 1L -> "TOMORROW"
            daysUntil in 2L..30L -> "IN ${daysUntil}D"
            daysUntil < 0L -> "PAST"
            else -> parsedDate.format(DateTimeFormatter.ofPattern("dd MMM"))
        }

        val badgeBg = when {
            daysUntil == 0L -> R.drawable.widget_danger_pill_bg
            daysUntil == 1L -> R.drawable.widget_gold_pill_bg
            else -> R.drawable.widget_cyan_pill_bg
        }
        val badgeColor = when {
            daysUntil == 0L -> 0xFFFF9AA5.toInt()
            daysUntil == 1L -> 0xFFFFE08A.toInt()
            else -> 0xFF00E5F5.toInt()
        }

        val titleLine = listOf(item.caseNumber, item.title)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Saved Case" }
        val metaLine = listOf(item.courtHall, item.stage)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { item.cnrNumber.ifBlank { "Tap to open Case History" } }

        row.setTextViewText(R.id.widget_row_case_title, titleLine)
        row.setTextViewText(R.id.widget_row_case_meta, metaLine)
        row.setTextViewText(R.id.widget_row_date_badge, badgeText)
        row.setInt(R.id.widget_row_date_badge, "setBackgroundResource", badgeBg)
        row.setTextColor(R.id.widget_row_date_badge, badgeColor)

        val fillInIntent = Intent().apply {
            putExtra(WidgetDeepLink.EXTRA_WIDGET_ACTION, WidgetDeepLink.ACTION_OPEN_CASE)
            putExtra(WidgetDeepLink.EXTRA_CASE_ID, item.caseId)
            if (item.cnrNumber.isNotBlank()) {
                putExtra(WidgetDeepLink.EXTRA_CASE_CNR, item.cnrNumber)
            }
            putExtra(WidgetDeepLink.EXTRA_NONCE, "${item.caseId}_${System.currentTimeMillis()}")
        }
        row.setOnClickFillInIntent(R.id.widget_docket_row_root, fillInIntent)

        return row
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = items.getOrNull(position)?.caseId?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
