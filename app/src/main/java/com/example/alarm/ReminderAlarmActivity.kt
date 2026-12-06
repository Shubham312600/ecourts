package com.example.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.formatReminderTime12h
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ECourtsAiTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen

/**
 * Full-screen lock-screen-capable Alarm ringing activity for scheduled court reminders.
 */
class ReminderAlarmActivity : ComponentActivity() {

    private var fallbackAlarmState by mutableStateOf(
        ActiveRingingAlarm(
            reminderId = "",
            userId = "",
            title = "Court Reminder",
            dateIso = "",
            timeText = "10:00"
        )
    )

    private fun extractAlarm(source: Intent?): ActiveRingingAlarm = ActiveRingingAlarm(
        reminderId = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID).orEmpty(),
        userId = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_USER_ID).orEmpty(),
        title = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_TITLE).orEmpty().ifBlank { "Court Reminder" },
        dateIso = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_DATE_ISO).orEmpty(),
        timeText = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_TIME_TEXT).orEmpty().ifBlank { "10:00" },
        notes = source?.getStringExtra(ReminderAlarmScheduler.EXTRA_NOTES)?.takeIf { it.isNotBlank() },
        isSnooze = source?.getBooleanExtra(ReminderAlarmScheduler.EXTRA_IS_SNOOZE, false) == true
    )

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        fallbackAlarmState = extractAlarm(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        fallbackAlarmState = extractAlarm(intent)

        setContent {
            ECourtsAiTheme {
                val activeAlarm by ReminderAlarmState.activeAlarm.collectAsStateWithLifecycle()
                val displayAlarm = activeAlarm ?: fallbackAlarmState
                var sawActiveAlarm by remember { mutableStateOf(activeAlarm != null) }

                // Close automatically once an active alarm is stopped/snoozed from the notification bar
                LaunchedEffect(activeAlarm) {
                    if (activeAlarm != null) {
                        sawActiveAlarm = true
                    } else if (sawActiveAlarm || fallbackAlarmState.reminderId.isBlank()) {
                        finish()
                    }
                }

                ReminderAlarmRingingScreen(
                    alarm = displayAlarm,
                    onMarkCompleted = {
                        ReminderAlarmService.completeActiveAlarm(this, displayAlarm)
                        finish()
                    },
                    onSnooze = {
                        ReminderAlarmService.snoozeActiveAlarm(this, displayAlarm)
                        finish()
                    },
                    onStop = {
                        ReminderAlarmService.stopActiveAlarm(this)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun ReminderAlarmRingingScreen(
    alarm: ActiveRingingAlarm,
    onMarkCompleted: () -> Unit,
    onSnooze: () -> Unit,
    onStop: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "alarmPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarmBellScale"
    )
    val isPreview = alarm.reminderId == "test_alarm_preview"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A2E75))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Judicial Alarm Badge
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ElectricBlue.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = CyanHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (alarm.isSnooze) "eCourts AI • Snoozed Alarm" else "eCourts AI • Reminder Alarm",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                }
            }

            // Center Pulsing Bell + Time + Reminder Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(CyanHighlight.copy(alpha = 0.16f))
                        .border(2.dp, CyanHighlight.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(ElectricBlue, CyanHighlight))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Alarm Ringing",
                            tint = DeepJudicialNavy,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Text(
                    text = formatReminderTime12h(alarm.timeText),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PureWhite,
                    letterSpacing = 1.sp
                )

                if (alarm.dateIso.isNotBlank()) {
                    Text(
                        text = alarm.dateIso,
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanHighlight,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = alarm.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        if (!alarm.notes.isNullOrBlank()) {
                            Text(
                                text = alarm.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Tactile Alarm Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isPreview) {
                    Button(
                        onClick = onMarkCompleted,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Mark Completed & Stop Alarm",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isPreview) {
                        OutlinedButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, CyanHighlight),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Snooze, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Snooze 5m", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onStop,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorRed,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AlarmOff, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop Alarm", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
