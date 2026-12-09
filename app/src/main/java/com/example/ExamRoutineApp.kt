package com.example

import android.app.Application
import com.example.alarm.ExamAlarmScheduler
import com.example.alarm.NotificationChannels
import com.example.data.local.AppDatabase
import com.example.data.preferences.AlarmPreferencesRepository
import com.example.data.repository.ExamRoutineRepository

class ExamRoutineApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var alarmPreferences: AlarmPreferencesRepository
        private set

    lateinit var alarmScheduler: ExamAlarmScheduler
        private set

    lateinit var repository: ExamRoutineRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        database = AppDatabase.getInstance(this)
        alarmPreferences = AlarmPreferencesRepository(this)
        alarmScheduler = ExamAlarmScheduler(this)
        repository = ExamRoutineRepository(
            context = this,
            examDao = database.examDao(),
            attachmentDao = database.routineAttachmentDao(),
            notificationLogDao = database.notificationLogDao(),
            alarmScheduler = alarmScheduler
        )
    }
}
