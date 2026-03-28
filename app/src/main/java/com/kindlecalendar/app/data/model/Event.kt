package com.kindlecalendar.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = Calendar::class,
            parentColumns = ["id"],
            childColumns = ["calendarId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["calendarId"]),
        Index(value = ["startTime"]),
        Index(value = ["endTime"])
    ]
)
data class Event(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val calendarId: Long,
    val remoteEventId: String?, // Remote event ID for sync
    val title: String,
    val description: String?,
    val startTime: Long, // Unix timestamp in milliseconds
    val endTime: Long, // Unix timestamp in milliseconds
    val isAllDay: Boolean = false,
    val location: String?,
    val color: Int,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val lastSyncTime: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class SyncStatus {
    SYNCED,
    PENDING_CREATE,
    PENDING_UPDATE,
    PENDING_DELETE,
    SYNC_FAILED
}
