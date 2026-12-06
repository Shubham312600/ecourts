package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.LocalUserDataStore
import com.example.data.formatReminderTime12h

/**
 * Foreground alarm service that plays the device's real Alarm audio stream (USAGE_ALARM),
 * vibrates continuously, and posts a high-priority full-screen alarm notification with
 * Stop, Snooze 5 min, and Mark Completed actions.
 */
class ReminderAlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var currentAlarm: ActiveRingingAlarm? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable {
        stopAlarmAndSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE_ALARM -> {
                val alarm = currentAlarm ?: extractAlarmFromIntent(intent)
                if (alarm != null && alarm.reminderId != "test_alarm_preview") {
                    ReminderAlarmScheduler.scheduleSnoozeAlarm(this, alarm, snoozeMinutes = 5)
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }

            ACTION_COMPLETE_REMINDER -> {
                val alarm = currentAlarm ?: extractAlarmFromIntent(intent)
                if (alarm != null && alarm.reminderId.isNotBlank() && alarm.reminderId != "test_alarm_preview") {
                    LocalUserDataStore(applicationContext).markReminderCompleted(alarm.userId, alarm.reminderId)
                    ReminderAlarmScheduler.cancelReminderAlarm(applicationContext, alarm.reminderId)
                    ReminderAlarmState.emitReminderCompleted(alarm.reminderId)
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }

            else -> {
                val alarm = extractAlarmFromIntent(intent)
                if (alarm == null) {
                    Log.w(TAG, "Ignoring null or empty alarm start intent to prevent phantom ringing")
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                currentAlarm = alarm
                ReminderAlarmState.setActive(alarm)

                ensureNotificationChannel()
                val notification = buildAlarmNotification(alarm)
                startForegroundSafe(notification)
                startAlarmNoiseAndVibration()

                // Launch full-screen alarm screen immediately (covers both foreground and lock-screen)
                runCatching {
                    startActivity(buildAlarmActivityIntent(alarm))
                }.onFailure { err ->
                    Log.w(TAG, "Direct alarm activity launch deferred to fullScreenIntent", err)
                }

                // Auto-silence after 2 minutes so it never drains battery endlessly
                handler.removeCallbacks(autoStopRunnable)
                handler.postDelayed(autoStopRunnable, AUTO_STOP_TIMEOUT_MS)
                return START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoStopRunnable)
        stopAudioAndVibration()
        ReminderAlarmState.setActive(null)
        super.onDestroy()
    }

    private fun extractAlarmFromIntent(intent: Intent?): ActiveRingingAlarm? {
        if (intent == null) return null
        val id = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID).orEmpty()
        val title = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_TITLE).orEmpty()
        if (id.isBlank() && title.isBlank()) return null
        return ActiveRingingAlarm(
            reminderId = id.ifBlank { "reminder_${System.currentTimeMillis()}" },
            userId = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_USER_ID).orEmpty(),
            title = title.ifBlank { "Court Reminder" },
            dateIso = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO).orEmpty(),
            timeText = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT).orEmpty().ifBlank { "10:00" },
            notes = intent.getStringExtra(ReminderAlarmScheduler.EXTRA_NOTES)?.takeIf { it.isNotBlank() },
            isSnooze = intent.getBooleanExtra(ReminderAlarmScheduler.EXTRA_IS_SNOOZE, false)
        )
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startAlarmNoiseAndVibration() {
        stopAudioAndVibration()

        val candidateUris: List<Uri> = listOfNotNull(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        for (uri in candidateUris) {
            var candidatePlayer: MediaPlayer? = null
            val started = runCatching {
                val player = MediaPlayer().also { candidatePlayer = it }.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                true
            }.onFailure { err ->
                runCatching { candidatePlayer?.release() }
                Log.w(TAG, "Could not start alarm sound with uri=$uri", err)
            }.getOrDefault(false)

            if (started) break
        }

        // Start repeating alarm vibration
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 650, 350, 650, 700)
            if (vib != null && vib.hasVibrator()) {
                val effect = VibrationEffect.createWaveform(pattern, 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = android.os.VibrationAttributes.Builder()
                        .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                        .build()
                    vib.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Alarm vibration skipped", err)
        }
    }

    private fun stopAudioAndVibration() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null

        runCatching {
            vibrator?.cancel()
        }
        vibrator = null
    }

    private fun stopAlarmAndSelf() {
        handler.removeCallbacks(autoStopRunnable)
        stopAudioAndVibration()
        ReminderAlarmState.setActive(null)
        currentAlarm = null
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "eCourts Reminder Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Audible alarm alerts for scheduled court and legal task reminders"
                enableVibration(true)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                // MediaPlayer handles continuous looping USAGE_ALARM audio
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildAlarmActivityIntent(alarm: ActiveRingingAlarm): Intent =
        Intent(this, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, alarm.reminderId)
            putExtra(ReminderAlarmScheduler.EXTRA_USER_ID, alarm.userId)
            putExtra(ReminderAlarmScheduler.EXTRA_TITLE, alarm.title)
            putExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO, alarm.dateIso)
            putExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT, alarm.timeText)
            putExtra(ReminderAlarmScheduler.EXTRA_NOTES, alarm.notes.orEmpty())
            putExtra(ReminderAlarmScheduler.EXTRA_IS_SNOOZE, alarm.isSnooze)
        }

    private fun buildAlarmNotification(alarm: ActiveRingingAlarm): Notification {
        val fullScreenPending = PendingIntent.getActivity(
            this,
            REQ_FULL_SCREEN,
            buildAlarmActivityIntent(alarm),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            this,
            REQ_STOP,
            Intent(this, ReminderAlarmService::class.java).apply { action = ACTION_STOP_ALARM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePending = PendingIntent.getService(
            this,
            REQ_SNOOZE,
            Intent(this, ReminderAlarmService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, alarm.reminderId)
                putExtra(ReminderAlarmScheduler.EXTRA_USER_ID, alarm.userId)
                putExtra(ReminderAlarmScheduler.EXTRA_TITLE, alarm.title)
                putExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO, alarm.dateIso)
                putExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT, alarm.timeText)
                putExtra(ReminderAlarmScheduler.EXTRA_NOTES, alarm.notes.orEmpty())
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completePending = PendingIntent.getService(
            this,
            REQ_COMPLETE,
            Intent(this, ReminderAlarmService::class.java).apply {
                action = ACTION_COMPLETE_REMINDER
                putExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, alarm.reminderId)
                putExtra(ReminderAlarmScheduler.EXTRA_USER_ID, alarm.userId)
                putExtra(ReminderAlarmScheduler.EXTRA_TITLE, alarm.title)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeLabel = formatReminderTime12h(alarm.timeText)
        val subtitle = buildString {
            append(timeLabel)
            if (alarm.dateIso.isNotBlank()) append(" • ${alarm.dateIso}")
            if (!alarm.notes.isNullOrBlank()) append(" — ${alarm.notes}")
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(
                if (alarm.isSnooze) "Snoozed Alarm: ${alarm.title}"
                else "Reminder Alarm: ${alarm.title}"
            )
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, "Stop Alarm", stopPending)
            .addAction(0, "Snooze 5m", snoozePending)

        if (alarm.reminderId != "test_alarm_preview") {
            builder.addAction(0, "Mark Done", completePending)
        }

        return builder.build()
    }

    companion object {
        private const val TAG = "ReminderAlarmService"
        const val CHANNEL_ID = "ecourts_reminder_alarm_v1"
        const val NOTIFICATION_ID = 9401

        const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"
        const val ACTION_COMPLETE_REMINDER = "com.example.alarm.ACTION_COMPLETE_REMINDER"

        private const val REQ_FULL_SCREEN = 9402
        private const val REQ_STOP = 9403
        private const val REQ_SNOOZE = 9404
        private const val REQ_COMPLETE = 9405
        private const val AUTO_STOP_TIMEOUT_MS = 120_000L

        fun stopActiveAlarm(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, ReminderAlarmService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            val started = runCatching { appCtx.startService(intent) }.isSuccess
            if (!started) {
                runCatching { appCtx.stopService(Intent(appCtx, ReminderAlarmService::class.java)) }
                ReminderAlarmState.setActive(null)
                val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }
        }

        fun snoozeActiveAlarm(context: Context, alarm: ActiveRingingAlarm) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, ReminderAlarmService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, alarm.reminderId)
                putExtra(ReminderAlarmScheduler.EXTRA_USER_ID, alarm.userId)
                putExtra(ReminderAlarmScheduler.EXTRA_TITLE, alarm.title)
                putExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO, alarm.dateIso)
                putExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT, alarm.timeText)
                putExtra(ReminderAlarmScheduler.EXTRA_NOTES, alarm.notes.orEmpty())
            }
            val started = runCatching { appCtx.startService(intent) }.isSuccess
            if (!started) {
                if (alarm.reminderId != "test_alarm_preview") {
                    ReminderAlarmScheduler.scheduleSnoozeAlarm(appCtx, alarm, snoozeMinutes = 5)
                }
                stopActiveAlarm(appCtx)
            }
        }

        fun completeActiveAlarm(context: Context, alarm: ActiveRingingAlarm) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, ReminderAlarmService::class.java).apply {
                action = ACTION_COMPLETE_REMINDER
                putExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, alarm.reminderId)
                putExtra(ReminderAlarmScheduler.EXTRA_USER_ID, alarm.userId)
                putExtra(ReminderAlarmScheduler.EXTRA_TITLE, alarm.title)
            }
            val started = runCatching { appCtx.startService(intent) }.isSuccess
            if (!started) {
                if (alarm.reminderId.isNotBlank() && alarm.reminderId != "test_alarm_preview") {
                    LocalUserDataStore(appCtx).markReminderCompleted(alarm.userId, alarm.reminderId)
                    ReminderAlarmScheduler.cancelReminderAlarm(appCtx, alarm.reminderId)
                    ReminderAlarmState.emitReminderCompleted(alarm.reminderId)
                }
                stopActiveAlarm(appCtx)
            }
        }
    }
}
