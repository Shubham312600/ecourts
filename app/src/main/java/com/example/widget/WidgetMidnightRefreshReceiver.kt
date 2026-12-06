package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Automatically refreshes all 5 eCourts AI Home Screen Widgets at 00:01 AM every day
 * so "TODAY", "TOMORROW", and "IN X DAYS" countdown badges stay accurate without opening the app.
 */
class WidgetMidnightRefreshReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appCtx = context.applicationContext
        WidgetUpdateHub.updateAllWidgets(appCtx)
    }

    companion object {
        private const val REQUEST_CODE_MIDNIGHT = 49901
        const val ACTION_MIDNIGHT_WIDGET_REFRESH = "com.example.widget.ACTION_MIDNIGHT_WIDGET_REFRESH"

        fun scheduleNextMidnightRefresh(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val zone = ZoneId.systemDefault()
                val nextMidnight = ZonedDateTime.of(
                    LocalDate.now().plusDays(1),
                    LocalTime.of(0, 1),
                    zone
                ).toInstant().toEpochMilli()

                val intent = Intent(appCtx, WidgetMidnightRefreshReceiver::class.java).apply {
                    action = ACTION_MIDNIGHT_WIDGET_REFRESH
                }
                val pending = PendingIntent.getBroadcast(
                    appCtx,
                    REQUEST_CODE_MIDNIGHT,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    alarmManager.canScheduleExactAlarms()
                if (canUseExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pending)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pending)
                }
            }
        }
    }
}
