package com.example.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.LocalUserDataStore

/**
 * Automatically restores all upcoming reminder alarms after device reboot, time change,
 * timezone change, or exact-alarm permission grant.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val allowed = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!allowed) return

        runCatching {
            val reminders = LocalUserDataStore(context.applicationContext).loadAllStoredReminders()
            ReminderAlarmScheduler.rescheduleAllReminders(context.applicationContext, reminders)
            Log.i(TAG, "Rescheduled ${reminders.count { !it.isCompleted }} pending reminder alarm(s) on $action")
        }.onFailure { err ->
            Log.w(TAG, "Failed to reschedule reminder alarms on $action", err)
        }
    }

    companion object {
        private const val TAG = "ReminderBootReceiver"
    }
}
