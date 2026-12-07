package com.example.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.LocalUserDataStore

/**
 * Automatically restores all upcoming reminder alarms after device reboot, time change,
 * timezone change, or exact-alarm permission grant.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isExactAlarmPermAction = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        val allowed = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            isExactAlarmPermAction
        if (!allowed) return

        runCatching {
            val appCtx = context.applicationContext
            val store = LocalUserDataStore(appCtx)
            val reminders = store.loadAllStoredReminders()
            ReminderAlarmScheduler.rescheduleAllReminders(appCtx, reminders)

            val docket = store.loadWidgetDocketSnapshot()
            val alarmConfig = com.example.data.LocalSettingsStore(appCtx).getAutoHearingAlarmConfig()
            val autoCount = ReminderAlarmScheduler.syncAutoHearingAlarms(appCtx, docket.upcomingHearings, alarmConfig)

            com.example.widget.TodayDocketWidgetProvider.updateAllWidgets(appCtx)
            Log.i(TAG, "Rescheduled ${reminders.count { !it.isCompleted }} reminders & $autoCount auto hearing alarms on $action")
        }.onFailure { err ->
            Log.w(TAG, "Failed to reschedule reminder alarms on $action", err)
        }
    }

    companion object {
        private const val TAG = "ReminderBootReceiver"
    }
}
