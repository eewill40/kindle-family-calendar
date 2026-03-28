package com.kindlecalendar.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "calendars",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"])]
)
data class Calendar(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val calendarId: String, // Remote calendar ID
    val title: String,
    val description: String?,
    val color: Int,
    val isPrimary: Boolean = false,
    val isEnabled: Boolean = true,
    val syncToken: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_COLOR = 0xFF6750A4.toInt() // Primary color
    }
}
