package com.kindlecalendar.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val email: String,
    val password: String, // Encrypted
    val displayName: String,
    val primaryCalendarColor: Int,
    val isEnabled: Boolean = true,
    val lastSyncTime: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)
