package com.kindlecalendar.app.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.kindlecalendar.app.data.model.Account
import com.kindlecalendar.app.data.model.Calendar
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    // Account operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Delete
    suspend fun deleteAccount(account: Account)

    @Query("SELECT * FROM accounts WHERE isEnabled = 1 ORDER BY createdAt DESC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): Account?

    @Query("SELECT * FROM accounts WHERE email = :email")
    suspend fun getAccountByEmail(email: String): Account?

    // Calendar operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendar(calendar: Calendar): Long

    @Update
    suspend fun updateCalendar(calendar: Calendar)

    @Delete
    suspend fun deleteCalendar(calendar: Calendar)

    @Query("SELECT * FROM calendars WHERE accountId = :accountId AND isEnabled = 1 ORDER BY isPrimary DESC, title ASC")
    fun getCalendarsByAccountId(accountId: Long): Flow<List<Calendar>>

    @Query("SELECT * FROM calendars WHERE id = :id")
    suspend fun getCalendarById(id: Long): Calendar?

    @Query("SELECT * FROM calendars WHERE calendarId = :calendarId AND accountId = :accountId")
    suspend fun getCalendarByRemoteId(calendarId: String, accountId: Long): Calendar?

    // Event operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event): Long

    @Update
    suspend fun updateEvent(event: Event)

    @Delete
    suspend fun deleteEvent(event: Event)

    @Query("""
        SELECT * FROM events 
        WHERE calendarId IN (
            SELECT id FROM calendars 
            WHERE accountId IN (SELECT id FROM accounts WHERE isEnabled = 1)
        )
        AND ((startTime >= :start AND startTime < :end) OR (endTime > :start AND endTime <= :end) OR (startTime <= :start AND endTime >= :end))
        ORDER BY startTime ASC
    """)
    fun getEventsForDateRange(start: Long, end: Long): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: Long): Event?

    @Query("SELECT * FROM events WHERE remoteEventId = :remoteId AND calendarId = :calendarId")
    suspend fun getEventByRemoteId(remoteId: String, calendarId: Long): Event?

    @Query("SELECT * FROM events WHERE syncStatus != :status ORDER BY updatedAt ASC")
    fun getEventsForSync(status: SyncStatus): Flow<List<Event>>

    @Query("DELETE FROM events WHERE calendarId = :calendarId")
    suspend fun deleteEventsByCalendarId(calendarId: Long)

    @Query("UPDATE events SET syncStatus = :status WHERE id = :eventId")
    suspend fun updateEventSyncStatus(eventId: Long, status: SyncStatus)

    @Query("SELECT COUNT(*) FROM events")
    fun getEventCount(): Flow<Int>
}
