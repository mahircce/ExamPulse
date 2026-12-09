package com.example.alarm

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
import android.os.IBinder
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.ExamRoutineApp
import com.example.R
import com.example.util.AppStrings
import com.example.util.DateTimeFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

class MorningAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var currentExamId: Long = -1L
    private var currentSubject: String = ""
    private var currentExamTime: String = ""
    private var currentRoom: String = ""
    private var currentSnoozeMinutes: Int = 10

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS_ALARM -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_ALARM -> {
                val examId = intent.getLongExtra(ExamReminderReceiver.EXTRA_EXAM_ID, currentExamId)
                val subject = intent.getStringExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME) ?: currentSubject
                val time = intent.getStringExtra(ExamReminderReceiver.EXTRA_EXAM_TIME) ?: currentExamTime
                val room = intent.getStringExtra(ExamReminderReceiver.EXTRA_ROOM) ?: currentRoom
                val snooze = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, currentSnoozeMinutes)

                if (subject.isNotBlank()) {
                    ExamAlarmScheduler(this).scheduleSnooze(
                        examId = examId,
                        subjectName = subject,
                        examTimeText = time,
                        roomText = room,
                        snoozeMinutes = snooze
                    )
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                currentExamId = intent?.getLongExtra(ExamReminderReceiver.EXTRA_EXAM_ID, -1L) ?: -1L
                currentSubject = intent?.getStringExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME)
                    ?: getString(R.string.app_name)
                currentExamTime = intent?.getStringExtra(ExamReminderReceiver.EXTRA_EXAM_TIME) ?: "10:00 AM"
                currentRoom = intent?.getStringExtra(ExamReminderReceiver.EXTRA_ROOM) ?: ""

                NotificationChannels.createAll(this)

                serviceScope.launch {
                    val prefs = (application as ExamRoutineApp).alarmPreferences.getSettingsOnce()
                    val strings = AppStrings.forLanguage(prefs.language)
                    currentSnoozeMinutes = prefs.snoozeMinutes

                    val notification = buildAlarmNotification(
                        strings = strings,
                        examId = currentExamId,
                        subjectName = currentSubject,
                        examTimeText = currentExamTime,
                        roomText = currentRoom,
                        snoozeMinutes = currentSnoozeMinutes
                    )

                    val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    }

                    ServiceCompat.startForeground(
                        this@MorningAlarmService,
                        ALARM_NOTIFICATION_ID,
                        notification,
                        foregroundType
                    )

                    if (prefs.alarmSoundEnabled) {
                        startAlarmTone(prefs.alarmSoundUri)
                    }
                    if (prefs.alarmVibrationEnabled) {
                        startVibration()
                    }

                    launchAlarmRingScreen(prefs.language.code)
                }
                return START_STICKY
            }
        }
    }

    private fun buildAlarmNotification(
        strings: AppStrings,
        examId: Long,
        subjectName: String,
        examTimeText: String,
        roomText: String,
        snoozeMinutes: Int
    ): android.app.Notification {
        val roomPart = if (roomText.isNotBlank()) " • $roomText" else ""
        val title = strings.alarmMorningTitle(subjectName)
        val body = strings.alarmMorningSubtitle(examTimeText, roomPart)
        val snoozeStr = DateTimeFormatters.formatNumber(snoozeMinutes, strings.language)

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_MORNING_ALARM)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(
                createFullScreenPendingIntent(
                    examId, subjectName, examTimeText, roomText, snoozeMinutes, strings.language.code
                ),
                true
            )
            .addAction(
                0,
                strings.alarmDismiss,
                createActionPendingIntent(ACTION_DISMISS_ALARM, 101, examId, subjectName, examTimeText, roomText, snoozeMinutes)
            )
            .addAction(
                0,
                strings.alarmSnooze(snoozeStr),
                createActionPendingIntent(ACTION_SNOOZE_ALARM, 102, examId, subjectName, examTimeText, roomText, snoozeMinutes)
            )
            .build()
    }

    private fun createFullScreenPendingIntent(
        examId: Long,
        subjectName: String,
        examTimeText: String,
        roomText: String,
        snoozeMinutes: Int,
        langCode: String
    ): PendingIntent {
        val intent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, examId)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, examTimeText)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, roomText)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_LANG_CODE, langCode)
        }
        return PendingIntent.getActivity(
            this,
            ALARM_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createActionPendingIntent(
        action: String,
        requestCode: Int,
        examId: Long,
        subjectName: String,
        examTimeText: String,
        roomText: String,
        snoozeMinutes: Int
    ): PendingIntent {
        val intent = Intent(this, MorningAlarmService::class.java).apply {
            this.action = action
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, examId)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, examTimeText)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, roomText)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun launchAlarmRingScreen(langCode: String) {
        val intent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, currentExamId)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, currentSubject)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, currentExamTime)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, currentRoom)
            putExtra(EXTRA_SNOOZE_MINUTES, currentSnoozeMinutes)
            putExtra(EXTRA_LANG_CODE, langCode)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Full-screen notification handles lock-screen/background launch restrictions
        }
    }

    private fun startAlarmTone(customUriString: String) {
        stopMediaPlayer()

        val candidates = buildList {
            if (customUriString.isNotBlank()) {
                val file = File(customUriString)
                if (file.exists()) {
                    add(Uri.fromFile(file))
                } else {
                    add(Uri.parse(customUriString))
                }
            }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
        }

        for (uri in candidates) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@MorningAlarmService, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
                stopMediaPlayer()
            }
        }
    }

    private fun startVibration() {
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 700, 350, 700, 900)
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createWaveform(pattern, 0)
            } else {
                null
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && effect != null) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vib.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null) {
                @Suppress("DEPRECATION")
                vib.vibrate(
                    effect,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
            // Device may not support vibration
        }
    }

    private fun stopMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun stopAlarmAndSelf() {
        stopMediaPlayer()
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopMediaPlayer()
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.example.alarm.START_MORNING_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.alarm.DISMISS_MORNING_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.SNOOZE_MORNING_ALARM"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_LANG_CODE = "extra_lang_code"
        const val ALARM_NOTIFICATION_ID = 77_001
    }
}
