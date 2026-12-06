package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.MainActivity
import com.example.data.CalendarReminder
import com.example.data.normalizeReminderTime24h
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ActiveRingingAlarm(
    val reminderId: String,
    val userId: String,
    val title: String,
    val dateIso: String,
    val timeText: String,
    val notes: String? = null,
    val isSnooze: Boolean = false
)

object ReminderAlarmState {
    private val _activeAlarm = MutableStateFlow<ActiveRingingAlarm?>(null)
    val activeAlarm: StateFlow<ActiveRingingAlarm?> = _activeAlarm.asStateFlow()

    private val _completedReminderEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val completedReminderEvents: SharedFlow<String> = _completedReminderEvents.asSharedFlow()

    fun setActive(alarm: ActiveRingingAlarm?) {
        _activeAlarm.value = alarm
    }

    fun emitReminderCompleted(reminderId: String) {
        if (reminderId.isNotBlank()) {
            _completedReminderEvents.tryEmit(reminderId)
        }
    }
}

object ReminderAlarmScheduler {
    private const val TAG = "ReminderAlarmScheduler"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_USER_ID = "extra_user_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_DATE_ISO = "extra_date_iso"
    const val EXTRA_TIME_TEXT = "extra_time_text"
    const val EXTRA_NOTES = "extra_notes"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    fun requestCodeForReminder(reminderId: String): Int =
        10_000 + ((reminderId.hashCode() and 0x7FFFFFFF) % 1_000_000)

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun computeTriggerAtMillis(dateIso: String, timeText: String): Long? {
        return runCatching {
            val date = LocalDate.parse(dateIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            val norm = normalizeReminderTime24h(timeText)
            val parts = norm.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 10
            val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val ldt = LocalDateTime.of(date, LocalTime.of(hour, minute))
            ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()
    }

    fun scheduleReminderAlarm(context: Context, reminder: CalendarReminder): Boolean {
        val appContext = context.applicationContext
        if (reminder.isCompleted) {
            cancelReminderAlarm(appContext, reminder.id)
            return false
        }
        val triggerAtMillis = computeTriggerAtMillis(reminder.dateIso, reminder.timeText) ?: return false
        val now = System.currentTimeMillis()
        // If the selected minute has already passed by more than 45 seconds, don't fire immediately
        if (triggerAtMillis < now - 45_000L) {
            cancelReminderAlarm(appContext, reminder.id)
            return false
        }
        val effectiveTrigger = triggerAtMillis.coerceAtLeast(now + 1_500L)
        return scheduleAtMillis(
            context = appContext,
            reminderId = reminder.id,
            userId = reminder.userId,
            title = reminder.title,
            dateIso = reminder.dateIso,
            timeText = normalizeReminderTime24h(reminder.timeText),
            notes = reminder.notes,
            triggerAtMillis = effectiveTrigger,
            isSnooze = false
        )
    }

    fun scheduleSnoozeAlarm(
        context: Context,
        alarm: ActiveRingingAlarm,
        snoozeMinutes: Int = 5
    ): Boolean {
        val triggerAtMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        return scheduleAtMillis(
            context = context.applicationContext,
            reminderId = alarm.reminderId,
            userId = alarm.userId,
            title = alarm.title,
            dateIso = alarm.dateIso,
            timeText = alarm.timeText,
            notes = alarm.notes,
            triggerAtMillis = triggerAtMillis,
            isSnooze = true
        )
    }

    private fun scheduleAtMillis(
        context: Context,
        reminderId: String,
        userId: String,
        title: String,
        dateIso: String,
        timeText: String,
        notes: String?,
        triggerAtMillis: Long,
        isSnooze: Boolean
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val requestCode = requestCodeForReminder(reminderId)
        val alarmIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE_REMINDER_ALARM
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_USER_ID, userId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_TIME_TEXT, timeText)
            putExtra(EXTRA_NOTES, notes.orEmpty())
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            requestCode + 50_000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            if (canScheduleExactAlarms(context)) {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            Log.i(TAG, "Scheduled reminder alarm [$title] at $dateIso $timeText (exact=${canScheduleExactAlarms(context)})")
            true
        }.onFailure { err ->
            Log.e(TAG, "Failed to schedule reminder alarm for $reminderId", err)
        }.getOrDefault(false)
    }

    fun cancelReminderAlarm(context: Context, reminderId: String) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE_REMINDER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCodeForReminder(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllReminders(context: Context, reminders: List<CalendarReminder>) {
        val appContext = context.applicationContext
        reminders.forEach { reminder ->
            if (reminder.isCompleted) {
                cancelReminderAlarm(appContext, reminder.id)
            } else {
                scheduleReminderAlarm(appContext, reminder)
            }
        }
    }

    /**
     * Automatically schedules evening-before and morning-of AlarmManager alarms
     * for upcoming saved court hearings (Feature 1: Auto Hearing Alarms).
     */
    fun syncAutoHearingAlarms(
        context: Context,
        hearings: List<com.example.data.CachedHearingAlarmTarget>,
        config: com.example.data.AutoHearingAlarmConfig
    ): Int {
        val appContext = context.applicationContext
        val today = LocalDate.now()
        var scheduledCount = 0

        hearings.forEach { target ->
            val eveId = "auto_eve_${target.caseId}"
            val mornId = "auto_morn_${target.caseId}"

            if (!config.enabled) {
                cancelReminderAlarm(appContext, eveId)
                cancelReminderAlarm(appContext, mornId)
                return@forEach
            }

            val hearingDate = runCatching {
                LocalDate.parse(target.nextHearingDateIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            }.getOrNull()

            if (hearingDate == null || hearingDate.isBefore(today)) {
                cancelReminderAlarm(appContext, eveId)
                cancelReminderAlarm(appContext, mornId)
                return@forEach
            }

            val courtDetail = listOf(target.courtHall, target.stage)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            if (config.eveningBeforeEnabled) {
                val eveDateIso = hearingDate.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                val eveReminder = CalendarReminder(
                    id = eveId,
                    userId = "",
                    title = "Tomorrow's Hearing: ${target.caseNumber} (${target.title})",
                    dateIso = eveDateIso,
                    timeText = config.eveningBeforeTime,
                    notes = if (courtDetail.isNotBlank()) "Prepare brief • $courtDetail" else "Hearing tomorrow — review case file & orders."
                )
                if (scheduleReminderAlarm(appContext, eveReminder)) scheduledCount++
            } else {
                cancelReminderAlarm(appContext, eveId)
            }

            if (config.morningOfEnabled) {
                val mornReminder = CalendarReminder(
                    id = mornId,
                    userId = "",
                    title = "Hearing Today: ${target.caseNumber} (${target.title})",
                    dateIso = target.nextHearingDateIso,
                    timeText = config.morningOfTime,
                    notes = if (courtDetail.isNotBlank()) courtDetail else "Court hearing scheduled today."
                )
                if (scheduleReminderAlarm(appContext, mornReminder)) scheduledCount++
            } else {
                cancelReminderAlarm(appContext, mornId)
            }
        }
        return scheduledCount
    }

    fun cancelAutoHearingAlarmsForCase(context: Context, caseId: String) {
        val appContext = context.applicationContext
        cancelReminderAlarm(appContext, "auto_eve_$caseId")
        cancelReminderAlarm(appContext, "auto_morn_$caseId")
    }

    fun triggerTestAlarmNow(context: Context, title: String = "Test Reminder Alarm") {
        val appContext = context.applicationContext
        val intent = Intent(appContext, ReminderAlarmService::class.java).apply {
            action = ReminderAlarmService.ACTION_START_ALARM
            putExtra(EXTRA_REMINDER_ID, "test_alarm_preview")
            putExtra(EXTRA_USER_ID, "")
            putExtra(EXTRA_TITLE, title.ifBlank { "Test Reminder Alarm" })
            putExtra(EXTRA_DATE_ISO, LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE))
            putExtra(EXTRA_TIME_TEXT, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
            putExtra(EXTRA_NOTES, "Alarm sound preview — tap Stop Alarm to silence.")
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        runCatching {
            appContext.startForegroundService(intent)
        }.onFailure {
            appContext.startService(intent)
        }
    }
}
