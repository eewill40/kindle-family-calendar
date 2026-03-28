package com.kindlecalendar.app.data.repository

import com.kindlecalendar.app.data.local.CalendarDao
import com.kindlecalendar.app.data.model.*
import kotlinx.coroutines.flow.Flow
import timber.log.Timber
import java.util.*

class EventRepository(
    private val dao: CalendarDao
) {
    fun getEventsForDateRange(start: Long, end: Long): Flow<List<Event>> =
        dao.getEventsForDateRange(start, end)

    suspend fun getEventById(id: Long): Event? = dao.getEventById(id)

    suspend fun getEventByRemoteId(remoteId: String, calendarId: Long): Event? =
        dao.getEventByRemoteId(remoteId, calendarId)

    suspend fun addEvent(event: Event): Long {
        Timber.d("Adding event: ${event.title}")
        return dao.insertEvent(event)
    }

    suspend fun updateEvent(event: Event) {
        Timber.d("Updating event: ${event.title}")
        dao.updateEvent(event)
    }

    suspend fun deleteEvent(event: Event) {
        Timber.d("Deleting event: ${event.title}")
        dao.deleteEvent(event)
    }

    fun getEventsForSync(status: SyncStatus): Flow<List<Event>> =
        dao.getEventsForSync(status)

    suspend fun updateEventSyncStatus(eventId: Long, status: SyncStatus) {
        dao.updateEventSyncStatus(eventId, status)
    }

    suspend fun deleteEventsByCalendarId(calendarId: Long) {
        dao.deleteEventsByCalendarId(calendarId)
    }

    fun getEventCount(): Flow<Int> = dao.getEventCount()

    // Helper to create event from CalDAV response
    suspend fun createEventFromRemote(
        calendarId: Long,
        remoteId: String,
        title: String,
        description: String?,
        startTime: Long,
        endTime: Long,
        isAllDay: Boolean,
        location: String?,
        color: Int
    ): Long {
        val existingEvent = dao.getEventByRemoteId(remoteId, calendarId)
        if (existingEvent != null) {
            // Update existing event
            dao.updateEvent(
                existingEvent.copy(
                    title = title,
                    description = description,
                    startTime = startTime,
                    endTime = endTime,
                    isAllDay = isAllDay,
                    location = location,
                    color = color,
                    syncStatus = SyncStatus.SYNCED,
                    lastSyncTime = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            return existingEvent.id
        }

        // Create new event
        val event = Event(
            calendarId = calendarId,
            remoteEventId = remoteId,
            title = title,
            description = description,
            startTime = startTime,
            endTime = endTime,
            isAllDay = isAllDay,
            location = location,
            color = color,
            syncStatus = SyncStatus.SYNCED
        )
        return dao.insertEvent(event)
    }

    // Convert local event to remote format for sync
    suspend fun getPendingEventsForUpload(): List<Event> {
        val pending = mutableListOf<Event>()
        listOf(SyncStatus.PENDING_CREATE, SyncStatus.PENDING_UPDATE, SyncStatus.PENDING_DELETE).forEach { status ->
            dao.getEventsForSync(status).firstOrNull()?.let { pending.addAll(it) }
        }
        return pending
    }
}
