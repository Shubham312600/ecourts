package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log

/**
 * Receives scheduled exact alarms from AlarmManager and immediately starts
 * ReminderAlarmService with a brief wake lock so the alarm rings reliably even in Doze mode.
 */
class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_FIRE_REMINDER_ALARM) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "eCourtsAI:ReminderAlarmWakeLock"
            )?.apply {
                setReferenceCounted(false)
                acquire(12_000L)
            }
        }.getOrNull()

        try {
            val serviceIntent = Intent(context, ReminderAlarmService::class.java).apply {
                action = ReminderAlarmService.ACTION_START_ALARM
                putExtra(
                    ReminderAlarmScheduler.EXTRA_REMINDER_ID,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_USER_ID,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_USER_ID).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_TITLE,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_TITLE).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_DATE_ISO,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_TIME_TEXT,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_NOTES,
                    intent.getStringExtra(ReminderAlarmScheduler.EXTRA_NOTES).orEmpty()
                )
                putExtra(
                    ReminderAlarmScheduler.EXTRA_IS_SNOOZE,
                    intent.getBooleanExtra(ReminderAlarmScheduler.EXTRA_IS_SNOOZE, false)
                )
            }
            runCatching {
                context.startForegroundService(serviceIntent)
            }.onFailure { err ->
                Log.w(TAG, "startForegroundService failed, attempting fallback startService", err)
                runCatching { context.startService(serviceIntent) }
            }
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) wakeLock.release()
            }
        }
    }

    companion object {
        private const val TAG = "ReminderAlarmReceiver"
        const val ACTION_FIRE_REMINDER_ALARM = "com.example.alarm.ACTION_FIRE_REMINDER_ALARM"
    }
}
