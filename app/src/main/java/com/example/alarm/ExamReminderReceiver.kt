package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationLogEntity
import com.example.data.preferences.AlarmPreferencesRepository
import com.example.util.AppStrings
import com.example.util.DateTimeFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ExamReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val examId = intent.getLongExtra(EXTRA_EXAM_ID, -1L)
        val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: return
        val examHour = intent.getIntExtra(EXTRA_EXAM_HOUR, -1)
        val examMinute = intent.getIntExtra(EXTRA_EXAM_MINUTE, -1)
        val fallbackTimeText = intent.getStringExtra(EXTRA_EXAM_TIME) ?: "10:00 AM"
        val roomText = intent.getStringExtra(EXTRA_ROOM) ?: ""

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = AlarmPreferencesRepository(appContext).getSettingsOnce()
                val strings = AppStrings.forLanguage(prefs.language)
                val formattedTime = if (examHour in 0..23 && examMinute in 0..59) {
                    DateTimeFormatters.formatTime(examHour, examMinute, prefs.language)
                } else {
                    fallbackTimeText
                }
                val roomPart = if (roomText.isNotBlank()) " • $roomText" else ""
                val db = AppDatabase.getInstance(appContext)

                when (action) {
                    ACTION_NIGHT_NOTIFICATION -> {
                        val title = strings.notifNightTitle(subjectName)
                        val body = strings.notifNightBody(formattedTime, roomPart)
                        val logId = db.notificationLogDao().insert(
                            NotificationLogEntity(
                                examId = examId,
                                type = NotificationLogEntity.TYPE_NIGHT_REMINDER,
                                title = title,
                                body = body,
                                subjectName = subjectName,
                                examTimeText = formattedTime,
                                roomText = roomText,
                                isRead = false
                            )
                        )
                        NotificationChannels.showNightReminderNotification(
                            context = appContext,
                            notificationId = (logId.toInt() and 0xFFFF) + 20_000,
                            logId = logId,
                            title = title,
                            body = body
                        )
                    }

                    ACTION_MORNING_ALARM -> {
                        val title = strings.alarmMorningTitle(subjectName)
                        val body = strings.alarmMorningSubtitle(formattedTime, roomPart)
                        db.notificationLogDao().insert(
                            NotificationLogEntity(
                                examId = examId,
                                type = NotificationLogEntity.TYPE_MORNING_ALARM,
                                title = title,
                                body = body,
                                subjectName = subjectName,
                                examTimeText = formattedTime,
                                roomText = roomText,
                                isRead = false
                            )
                        )

                        val serviceIntent = Intent(appContext, MorningAlarmService::class.java).apply {
                            this.action = MorningAlarmService.ACTION_START_ALARM
                            putExtra(EXTRA_EXAM_ID, examId)
                            putExtra(EXTRA_SUBJECT_NAME, subjectName)
                            putExtra(EXTRA_EXAM_TIME, formattedTime)
                            putExtra(EXTRA_ROOM, roomText)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            appContext.startForegroundService(serviceIntent)
                        } else {
                            appContext.startService(serviceIntent)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_NIGHT_NOTIFICATION = "com.example.alarm.ACTION_NIGHT_NOTIFICATION"
        const val ACTION_MORNING_ALARM = "com.example.alarm.ACTION_MORNING_ALARM"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_SUBJECT_NAME = "extra_subject_name"
        const val EXTRA_EXAM_TIME = "extra_exam_time"
        const val EXTRA_EXAM_HOUR = "extra_exam_hour"
        const val EXTRA_EXAM_MINUTE = "extra_exam_minute"
        const val EXTRA_ROOM = "extra_room"
    }
}
