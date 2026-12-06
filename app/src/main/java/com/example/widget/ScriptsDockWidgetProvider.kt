package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.example.R
import com.example.data.DrawerDestination
import com.example.data.LocalUserDataStore
import com.example.data.WidgetQuickScriptItem

/**
 * Widget 5 — App Scripts & Quick Actions Dock (4×1 / 2×2).
 * Dynamically surfaces the user's top 4 enabled App Extension Scripts right on the home screen
 * (filling any unused slots with Advocate Quick Tools: Morning Brief, Cause List, IPC↔BNS, Limitation).
 */
class ScriptsDockWidgetProvider : AppWidgetProvider() {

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
        private val fallbackSlots = listOf(
            WidgetQuickScriptItem(
                id = "fallback_brief",
                name = "Morning Brief",
                iconTag = "bolt",
                isBuiltInFallback = true,
                fallbackAction = WidgetDeepLink.ACTION_RUN_MORNING_BRIEF
            ),
            WidgetQuickScriptItem(
                id = "fallback_causelist",
                name = "Cause List",
                iconTag = "list",
                isBuiltInFallback = true,
                fallbackAction = WidgetDeepLink.ACTION_OPEN_CAUSE_LIST
            ),
            WidgetQuickScriptItem(
                id = "fallback_law",
                name = "IPC ↔ BNS",
                iconTag = "scale",
                isBuiltInFallback = true,
                fallbackAction = DrawerDestination.LAW_CONVERTER.name
            ),
            WidgetQuickScriptItem(
                id = "fallback_limitation",
                name = "Limitation",
                iconTag = "calendar",
                isBuiltInFallback = true,
                fallbackAction = DrawerDestination.LIMITATION_CALCULATOR.name
            )
        )

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val component = ComponentName(appCtx, ScriptsDockWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateWidget(appCtx, manager, id)
                }
            }
        }

        private fun emojiForIconTag(iconTag: String): String = when (iconTag.lowercase()) {
            "bolt", "zap", "flash" -> "⚡"
            "list", "causelist", "doc" -> "📋"
            "scale", "gavel", "law" -> "⚖"
            "calendar", "date", "clock" -> "📅"
            "ai", "sparkle", "brain" -> "✦"
            "search", "eye", "scan" -> "🔍"
            "bell", "alarm", "reminder" -> "⏰"
            "copy", "clipboard" -> "📎"
            "code", "script", "js" -> "⚙"
            else -> "⚡"
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val store = LocalUserDataStore(context.applicationContext)
            val snapshot = store.loadWidgetDocketSnapshot()
            val items = buildList {
                addAll(snapshot.quickScripts.take(4))
                fallbackSlots.forEach { fb ->
                    if (size < 4) add(fb)
                }
            }.take(4)

            val slotIds = listOf(
                Triple(R.id.widget_script_slot_0, R.id.widget_script_icon_0, R.id.widget_script_label_0),
                Triple(R.id.widget_script_slot_1, R.id.widget_script_icon_1, R.id.widget_script_label_1),
                Triple(R.id.widget_script_slot_2, R.id.widget_script_icon_2, R.id.widget_script_label_2),
                Triple(R.id.widget_script_slot_3, R.id.widget_script_icon_3, R.id.widget_script_label_3)
            )

            val views = RemoteViews(context.packageName, R.layout.widget_scripts_dock).apply {
                setOnClickPendingIntent(
                    R.id.widget_scripts_manage,
                    WidgetDeepLink.buildLaunchPendingIntent(
                        context = context,
                        requestCode = 4590 + appWidgetId,
                        action = WidgetDeepLink.ACTION_OPEN_DRAWER_TOOL,
                        drawerTool = DrawerDestination.APP_SCRIPTS.name
                    )
                )

                items.forEachIndexed { idx, item ->
                    val (containerId, iconId, labelId) = slotIds[idx]
                    setTextViewText(iconId, emojiForIconTag(item.iconTag))
                    setTextViewText(labelId, item.name.take(18))

                    val pending = if (item.isBuiltInFallback) {
                        when (item.fallbackAction) {
                            WidgetDeepLink.ACTION_RUN_MORNING_BRIEF ->
                                WidgetDeepLink.buildLaunchPendingIntent(
                                    context = context,
                                    requestCode = 4500 + appWidgetId * 10 + idx,
                                    action = WidgetDeepLink.ACTION_RUN_MORNING_BRIEF
                                )
                            WidgetDeepLink.ACTION_OPEN_CAUSE_LIST ->
                                WidgetDeepLink.buildLaunchPendingIntent(
                                    context = context,
                                    requestCode = 4500 + appWidgetId * 10 + idx,
                                    action = WidgetDeepLink.ACTION_OPEN_CAUSE_LIST
                                )
                            else ->
                                WidgetDeepLink.buildLaunchPendingIntent(
                                    context = context,
                                    requestCode = 4500 + appWidgetId * 10 + idx,
                                    action = WidgetDeepLink.ACTION_OPEN_DRAWER_TOOL,
                                    drawerTool = item.fallbackAction
                                )
                        }
                    } else {
                        WidgetDeepLink.buildLaunchPendingIntent(
                            context = context,
                            requestCode = 4500 + appWidgetId * 10 + idx,
                            action = WidgetDeepLink.ACTION_RUN_SCRIPT,
                            scriptId = item.id
                        )
                    }
                    setOnClickPendingIntent(containerId, pending)
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
