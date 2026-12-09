package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val examId: Long = -1L,
    val type: String, // "NIGHT_REMINDER" or "MORNING_ALARM"
    val title: String,
    val body: String,
    val subjectName: String,
    val examTimeText: String = "",
    val roomText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) {
    companion object {
        const val TYPE_NIGHT_REMINDER = "NIGHT_REMINDER"
        const val TYPE_MORNING_ALARM = "MORNING_ALARM"
    }
}
