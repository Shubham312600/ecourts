package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.example.R

/**
 * Widget 2 — AI Quick Command & Search Bar (4×1 / 4×2).
 * Provides 1-tap home-screen launchers for Ask AI, Voice Mic, Full-Screen AI Chat,
 * CNR Number Lookup, Morning Courtroom Brief, and Cause List.
 */
class AiCommandWidgetProvider : AppWidgetProvider() {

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
                val component = ComponentName(appCtx, AiCommandWidgetProvider::class.java)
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
            val views = RemoteViews(context.packageName, R.layout.widget_ai_command_bar).apply {
                setOnClickPendingIntent(
                    R.id.widget_ai_ask_bar,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4200 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_AI_CHAT
                    )
                )
                setOnClickPendingIntent(
                    R.id.widget_ai_btn_voice,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4210 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_AI_VOICE
                    )
                )
                setOnClickPendingIntent(
                    R.id.widget_ai_btn_fullscreen,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4220 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_AI_FULLSCREEN
                    )
                )
                setOnClickPendingIntent(
                    R.id.widget_ai_btn_cnr,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4230 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_CNR_SEARCH
                    )
                )
                setOnClickPendingIntent(
                    R.id.widget_ai_btn_brief,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4240 + appWidgetId,
                        action = WidgetDeepLink.ACTION_RUN_MORNING_BRIEF
                    )
                )
                setOnClickPendingIntent(
                    R.id.widget_ai_btn_causelist,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4250 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_CAUSE_LIST
                    )
                )
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
