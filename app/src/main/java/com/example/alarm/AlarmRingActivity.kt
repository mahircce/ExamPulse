package com.example.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ExamRoutineTheme
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DateTimeFormatters

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val examId = intent.getLongExtra(ExamReminderReceiver.EXTRA_EXAM_ID, -1L)
        val subjectName = intent.getStringExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME)
            ?: getString(R.string.app_name)
        val examTime = intent.getStringExtra(ExamReminderReceiver.EXTRA_EXAM_TIME) ?: "10:00 AM"
        val room = intent.getStringExtra(ExamReminderReceiver.EXTRA_ROOM) ?: ""
        val snoozeMinutes = intent.getIntExtra(MorningAlarmService.EXTRA_SNOOZE_MINUTES, 10)
        val language = AppLanguage.fromCode(intent.getStringExtra(MorningAlarmService.EXTRA_LANG_CODE))
        val strings = AppStrings.forLanguage(language)

        setContent {
            ExamRoutineTheme(darkTheme = true) {
                AlarmRingScreen(
                    strings = strings,
                    subjectName = subjectName,
                    examTimeText = examTime,
                    roomText = room,
                    snoozeMinutes = snoozeMinutes,
                    onDismiss = {
                        val dismissIntent = Intent(this, MorningAlarmService::class.java).apply {
                            action = MorningAlarmService.ACTION_DISMISS_ALARM
                        }
                        startService(dismissIntent)
                        finish()
                    },
                    onSnooze = {
                        val snoozeIntent = Intent(this, MorningAlarmService::class.java).apply {
                            action = MorningAlarmService.ACTION_SNOOZE_ALARM
                            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, examId)
                            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
                            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, examTime)
                            putExtra(ExamReminderReceiver.EXTRA_ROOM, room)
                            putExtra(MorningAlarmService.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                        }
                        startService(snoozeIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenDisplay() {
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
    }
}

@Composable
private fun AlarmRingScreen(
    strings: AppStrings,
    subjectName: String,
    examTimeText: String,
    roomText: String,
    snoozeMinutes: Int,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F1E36),
            Color(0xFF1E3A5F),
            Color(0xFF5A3400)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
            ) {
                Text(
                    text = strings.alarmMorningBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(132.dp)
                    .scale(pulseScale)
                    .background(
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(92.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = strings.alarmMorningBanner,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
            }

            Text(
                text = subjectName,
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.alarmStartLabel(examTimeText),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFEF3C7)
                    )
                    if (roomText.isNotBlank()) {
                        Text(
                            text = strings.alarmRoomLabel(roomText),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Text(
                        text = strings.alarmGoodLuck,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("alarm_dismiss_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.AlarmOff,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = strings.alarmDismiss,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("alarm_snooze_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = Icons.Filled.Snooze,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = strings.alarmSnooze(
                        DateTimeFormatters.formatNumber(snoozeMinutes, strings.language)
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
