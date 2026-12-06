package com.example.widget

import android.content.Context

/**
 * Central hub that refreshes all 5 eCourts AI Android Home Screen Widgets in sync
 * whenever cases, reminders, scripts, or the calendar date changes.
 */
object WidgetUpdateHub {

    fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        runCatching { TodayDocketWidgetProvider.updateAllWidgets(appCtx) }
        runCatching { AiCommandWidgetProvider.updateAllWidgets(appCtx) }
        runCatching { RemindersChecklistWidgetProvider.updateAllWidgets(appCtx) }
        runCatching { PinnedCaseWidgetProvider.updateAllWidgets(appCtx) }
        runCatching { ScriptsDockWidgetProvider.updateAllWidgets(appCtx) }
        runCatching { WidgetMidnightRefreshReceiver.scheduleNextMidnightRefresh(appCtx) }
    }
}
