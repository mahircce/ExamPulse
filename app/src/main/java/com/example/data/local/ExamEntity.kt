package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectName: String,
    val courseCode: String = "",
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int, // 1..31
    val examHour: Int, // 0..23
    val examMinute: Int, // 0..59
    val roomOrCenter: String = "",
    val notes: String = "",
    val nightReminderEnabled: Boolean = true,
    val nightReminderHour: Int = 21,
    val nightReminderMinute: Int = 0,
    val morningAlarmEnabled: Boolean = true,
    val morningAlarmHour: Int = 6,
    val morningAlarmMinute: Int = 30,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun examStartMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, examHour)
            set(Calendar.MINUTE, examMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Exact trigger timestamp on the NIGHT BEFORE the exam day.
     */
    fun nightReminderTriggerMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, nightReminderHour)
            set(Calendar.MINUTE, nightReminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Exact trigger timestamp on the MORNING OF the exam day.
     */
    fun morningAlarmTriggerMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, morningAlarmHour)
            set(Calendar.MINUTE, morningAlarmMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun dateSortKey(): Int = year * 10000 + month * 100 + dayOfMonth
}
