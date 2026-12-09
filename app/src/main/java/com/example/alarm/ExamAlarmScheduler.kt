package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.ExamEntity
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DateTimeFormatters

class ExamAlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleForExam(exam: ExamEntity) {
        cancelForExam(exam.id)
        if (exam.isCompleted) return

        val now = System.currentTimeMillis()
        val examTimeText = DateTimeFormatters.formatTime(exam.examHour, exam.examMinute, AppLanguage.BN)

        // 1. Night-before reminder notification
        if (exam.nightReminderEnabled) {
            val nightTrigger = exam.nightReminderTriggerMillis()
            if (nightTrigger > now) {
                val pendingIntent = buildNightPendingIntent(
                    examId = exam.id,
                    subjectName = exam.subjectName,
                    examHour = exam.examHour,
                    examMinute = exam.examMinute,
                    examTimeText = examTimeText,
                    roomText = exam.roomOrCenter
                )
                scheduleExactOrFallback(nightTrigger, pendingIntent)
            }
        }

        // 2. Exam-day morning alarm
        if (exam.morningAlarmEnabled) {
            val morningTrigger = exam.morningAlarmTriggerMillis()
            if (morningTrigger > now) {
                val pendingIntent = buildMorningPendingIntent(
                    examId = exam.id,
                    subjectName = exam.subjectName,
                    examHour = exam.examHour,
                    examMinute = exam.examMinute,
                    examTimeText = examTimeText,
                    roomText = exam.roomOrCenter
                )
                scheduleAlarmClockOrFallback(morningTrigger, pendingIntent, exam.id)
            }
        }
    }

    fun scheduleSnooze(
        examId: Long,
        subjectName: String,
        examTimeText: String,
        roomText: String,
        snoozeMinutes: Int
    ) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val pendingIntent = buildMorningPendingIntent(
            examId = examId,
            subjectName = subjectName,
            examHour = -1,
            examMinute = -1,
            examTimeText = examTimeText,
            roomText = roomText
        )
        scheduleAlarmClockOrFallback(triggerAt, pendingIntent, examId)
    }

    fun cancelForExam(examId: Long) {
        val nightIntent = Intent(context, ExamReminderReceiver::class.java).apply {
            action = ExamReminderReceiver.ACTION_NIGHT_NOTIFICATION
        }
        val nightPi = PendingIntent.getBroadcast(
            context,
            nightRequestCode(examId),
            nightIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (nightPi != null) {
            alarmManager.cancel(nightPi)
            nightPi.cancel()
        }

        val morningIntent = Intent(context, ExamReminderReceiver::class.java).apply {
            action = ExamReminderReceiver.ACTION_MORNING_ALARM
        }
        val morningPi = PendingIntent.getBroadcast(
            context,
            morningRequestCode(examId),
            morningIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (morningPi != null) {
            alarmManager.cancel(morningPi)
            morningPi.cancel()
        }
    }

    fun rescheduleAll(exams: List<ExamEntity>) {
        exams.forEach { scheduleForExam(it) }
    }

    fun triggerTestNightNotification(language: AppLanguage, logId: Long): Pair<String, String> {
        val strings = AppStrings.forLanguage(language)
        val subject = if (language == AppLanguage.EN) "Physics 1st Paper (Test)" else "পদার্থবিজ্ঞান ১ম পত্র (টেস্ট)"
        val timeText = DateTimeFormatters.formatTime(10, 0, language)
        val room = if (language == AppLanguage.EN) "Building 2, Room 304" else "ভবন-২, রুম ৩০৪"
        val title = strings.notifNightTitle(subject)
        val body = strings.notifNightBody(timeText, " • $room")

        NotificationChannels.showNightReminderNotification(
            context = context,
            notificationId = (logId.toInt() and 0xFFFF) + 90_000,
            logId = logId,
            title = title,
            body = body
        )
        return title to body
    }

    fun triggerTestMorningAlarm(language: AppLanguage) {
        val subject = if (language == AppLanguage.EN) {
            "Physics 1st Paper (Test Alarm)"
        } else {
            "পদার্থবিজ্ঞান ১ম পত্র (টেস্ট অ্যালার্ম)"
        }
        val timeText = DateTimeFormatters.formatTime(10, 0, language)
        val room = if (language == AppLanguage.EN) "Building 2, Room 304" else "ভবন-২, রুম ৩০৪"

        val intent = Intent(context, MorningAlarmService::class.java).apply {
            action = MorningAlarmService.ACTION_START_ALARM
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, -1L)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subject)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, timeText)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, room)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    private fun scheduleExactOrFallback(triggerMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun scheduleAlarmClockOrFallback(
        triggerMillis: Long,
        pendingIntent: PendingIntent,
        examId: Long
    ) {
        val showIntent = Intent(context, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            context,
            (examId.toInt() and 0xFFFF) + 50_000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerMillis, showPendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun buildNightPendingIntent(
        examId: Long,
        subjectName: String,
        examHour: Int,
        examMinute: Int,
        examTimeText: String,
        roomText: String
    ): PendingIntent {
        val intent = Intent(context, ExamReminderReceiver::class.java).apply {
            action = ExamReminderReceiver.ACTION_NIGHT_NOTIFICATION
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, examId)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_HOUR, examHour)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_MINUTE, examMinute)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, examTimeText)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, roomText)
        }
        return PendingIntent.getBroadcast(
            context,
            nightRequestCode(examId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildMorningPendingIntent(
        examId: Long,
        subjectName: String,
        examHour: Int,
        examMinute: Int,
        examTimeText: String,
        roomText: String
    ): PendingIntent {
        val intent = Intent(context, ExamReminderReceiver::class.java).apply {
            action = ExamReminderReceiver.ACTION_MORNING_ALARM
            putExtra(ExamReminderReceiver.EXTRA_EXAM_ID, examId)
            putExtra(ExamReminderReceiver.EXTRA_SUBJECT_NAME, subjectName)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_HOUR, examHour)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_MINUTE, examMinute)
            putExtra(ExamReminderReceiver.EXTRA_EXAM_TIME, examTimeText)
            putExtra(ExamReminderReceiver.EXTRA_ROOM, roomText)
        }
        return PendingIntent.getBroadcast(
            context,
            morningRequestCode(examId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun nightRequestCode(examId: Long): Int = ((examId * 2L) % Int.MAX_VALUE).toInt()
        fun morningRequestCode(examId: Long): Int = ((examId * 2L + 1L) % Int.MAX_VALUE).toInt()
    }
}
