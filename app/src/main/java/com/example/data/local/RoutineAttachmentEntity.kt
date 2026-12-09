package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routine_attachments")
data class RoutineAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val mimeType: String = "image/jpeg",
    val uploadedAt: Long = System.currentTimeMillis()
)
