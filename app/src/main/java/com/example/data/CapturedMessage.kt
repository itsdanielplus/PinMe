package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_messages",
    indices = [
        Index(value = ["receivedAt"]),
        Index(value = ["isPinned"]),
        Index(value = ["notificationKey"])
    ]
)
data class CapturedMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sender: String,
    val body: String,
    val appName: String,
    val packageName: String,
    val notificationKey: String,
    val receivedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val pinnedAt: Long? = null,
    val highPriorityAlert: Boolean = true,
    val isManual: Boolean = false
)
