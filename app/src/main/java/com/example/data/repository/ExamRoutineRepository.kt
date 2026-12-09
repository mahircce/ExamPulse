package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.alarm.ExamAlarmScheduler
import com.example.data.local.ExamDao
import com.example.data.local.ExamEntity
import com.example.data.local.NotificationLogDao
import com.example.data.local.NotificationLogEntity
import com.example.data.local.RoutineAttachmentDao
import com.example.data.local.RoutineAttachmentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ExamRoutineRepository(
    private val context: Context,
    private val examDao: ExamDao,
    private val attachmentDao: RoutineAttachmentDao,
    private val notificationLogDao: NotificationLogDao,
    private val alarmScheduler: ExamAlarmScheduler
) {
    val examsFlow: Flow<List<ExamEntity>> = examDao.observeAllExams()
    val attachmentsFlow: Flow<List<RoutineAttachmentEntity>> = attachmentDao.observeAttachments()
    val notificationsFlow: Flow<List<NotificationLogEntity>> = notificationLogDao.observeAllNotifications()
    val unreadNotificationCountFlow: Flow<Int> = notificationLogDao.observeUnreadCount()

    suspend fun saveExam(exam: ExamEntity): Long {
        val savedId = if (exam.id == 0L) {
            examDao.insertExam(exam)
        } else {
            examDao.updateExam(exam)
            exam.id
        }
        val persisted = exam.copy(id = savedId)
        alarmScheduler.scheduleForExam(persisted)
        return savedId
    }

    suspend fun saveBatchExams(exams: List<ExamEntity>): Int {
        if (exams.isEmpty()) return 0
        val insertedIds = examDao.insertExams(exams)
        exams.forEachIndexed { index, exam ->
            val id = insertedIds.getOrNull(index) ?: 0L
            if (id > 0L) {
                alarmScheduler.scheduleForExam(exam.copy(id = id))
            }
        }
        return insertedIds.size
    }

    suspend fun deleteExam(examId: Long) {
        alarmScheduler.cancelForExam(examId)
        examDao.deleteExamById(examId)
    }

    suspend fun toggleCompleted(exam: ExamEntity) {
        val updated = exam.copy(isCompleted = !exam.isCompleted)
        examDao.updateExam(updated)
        if (updated.isCompleted) {
            alarmScheduler.cancelForExam(updated.id)
        } else {
            alarmScheduler.scheduleForExam(updated)
        }
    }

    suspend fun toggleNightReminder(exam: ExamEntity) {
        val updated = exam.copy(nightReminderEnabled = !exam.nightReminderEnabled)
        examDao.updateExam(updated)
        alarmScheduler.scheduleForExam(updated)
    }

    suspend fun toggleMorningAlarm(exam: ExamEntity) {
        val updated = exam.copy(morningAlarmEnabled = !exam.morningAlarmEnabled)
        examDao.updateExam(updated)
        alarmScheduler.scheduleForExam(updated)
    }

    suspend fun applyDefaultTimesToAllUpcoming(
        nightHour: Int,
        nightMinute: Int,
        morningHour: Int,
        morningMinute: Int
    ): Int {
        val upcoming = examDao.getUpcomingExamsOnce()
        upcoming.forEach { exam ->
            val updated = exam.copy(
                nightReminderHour = nightHour,
                nightReminderMinute = nightMinute,
                morningAlarmHour = morningHour,
                morningAlarmMinute = morningMinute
            )
            examDao.updateExam(updated)
            alarmScheduler.scheduleForExam(updated)
        }
        return upcoming.size
    }

    suspend fun saveRoutinePhotoFromUri(uri: Uri, title: String): RoutineAttachmentEntity? =
        withContext(Dispatchers.IO) {
            try {
                val routinesDir = File(context.filesDir, "routines").apply { mkdirs() }
                val destFile = File(routinesDir, "routine_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                val entity = RoutineAttachmentEntity(
                    title = title,
                    filePath = destFile.absolutePath,
                    mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                )
                val id = attachmentDao.insertAttachment(entity)
                entity.copy(id = id)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun copyCustomAlarmAudio(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val displayName = resolveDisplayName(uri) ?: "Custom Alarm Sound"
            val alarmsDir = File(context.filesDir, "alarms").apply { mkdirs() }
            // Keep only the latest copied custom audio file to save space
            alarmsDir.listFiles()?.forEach { it.delete() }
            val ext = displayName.substringAfterLast('.', "mp3").take(5).ifBlank { "mp3" }
            val destFile = File(alarmsDir, "custom_alarm_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            destFile.absolutePath to displayName.substringBeforeLast('.')
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readTextFromDocumentUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteAttachment(attachment: RoutineAttachmentEntity) = withContext(Dispatchers.IO) {
        attachmentDao.deleteAttachmentById(attachment.id)
        try {
            File(attachment.filePath).delete()
        } catch (_: Exception) {
        }
    }

    // Notification Inbox operations
    suspend fun insertNotificationLog(log: NotificationLogEntity): Long =
        notificationLogDao.insert(log)

    suspend fun getNotificationById(id: Long): NotificationLogEntity? =
        notificationLogDao.getById(id)

    suspend fun markNotificationRead(id: Long) = notificationLogDao.markAsRead(id)

    suspend fun markAllNotificationsRead() = notificationLogDao.markAllAsRead()

    suspend fun deleteNotification(id: Long) = notificationLogDao.deleteById(id)

    suspend fun clearAllNotifications() = notificationLogDao.clearAll()
}
