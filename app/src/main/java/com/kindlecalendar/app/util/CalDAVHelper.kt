package com.kindlecalendar.app.util

import android.content.Context
import com.github.amitshekhariitbhu.calendardav.CalDAVManager
import com.github.amitshekhariitbhu.calendardav.model.CalDAVCalendar
import com.github.amitshekhariitbhu.calendardav.model.CalDAVEvent
import com.kindlecalendar.app.data.model.*
import com.kindlecalendar.app.data.repository.CalendarRepository
import com.kindlecalendar.app.data.repository.EventRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.*

class CalDAVHelper(
    private val context: Context,
    private val eventRepository: EventRepository,
    private val calendarRepository: CalendarRepository
) {
    private var calDAVManager: CalDAVManager? = null

    fun initialize(account: Account) {
        Timber.d("Initializing CalDAV for account: ${account.email}")
        calDAVManager = CalDAVManager(
            context,
            account.email,
            account.password
        )
    }

    suspend fun syncCalendars(accountId: Long): List<com.kindlecalendar.app.data.model.Calendar> =
        withContext(Dispatchers.IO) {
            val calendars = mutableListOf<com.kindlecalendar.app.data.model.Calendar>()
            calDAVManager?.let { manager ->
                try {
                    val remoteCalendars = manager.getCalendars()
                    Timber.d("Found ${remoteCalendars.size} remote calendars")

                    for (remoteCal in remoteCalendars) {
                        val localCalendar = calendarRepository.getCalendarByRemoteId(
                            remoteCal.calendarId,
                            accountId
                        )

                        if (localCalendar != null) {
                            // Update existing
                            calendarRepository.updateCalendar(
                                localCalendar.copy(
                                    title = remoteCal.displayName ?: remoteCal.calendarId,
                                    color = remoteCal.color ?: localCalendar.color,
                                    syncToken = remoteCal.syncToken
                                )
                            )
                            calendars.add(localCalendar)
                        } else {
                            // Create new
                            val newCalendar = com.kindlecalendar.app.data.model.Calendar(
                                accountId = accountId,
                                calendarId = remoteCal.calendarId,
                                title = remoteCal.displayName ?: remoteCal.calendarId,
                                description = remoteCal.description,
                                color = remoteCal.color ?: com.kindlecalendar.app.data.model.Calendar.DEFAULT_COLOR,
                                isPrimary = remoteCal.isPrimary,
                                syncToken = remoteCal.syncToken
                            )
                            val id = calendarRepository.addCalendar(newCalendar)
                            calendars.add(newCalendar.copy(id = id))
                        }
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Error syncing calendars")
                }
            }
            calendars
        }

    suspend fun syncEvents(
        calendar: com.kindlecalendar.app.data.model.Calendar,
        startTime: Long,
        endTime: Long
    ): List<Event> = withContext(Dispatchers.IO) {
        val events = mutableListOf<Event>()
        calDAVManager?.let { manager ->
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }

                val remoteEvents = manager.getEvents(
                    calendar.calendarId,
                    sdf.format(Date(startTime)),
                    sdf.format(Date(endTime))
                )

                Timber.d("Found ${remoteEvents.size} remote events for calendar ${calendar.title}")

                for (remoteEvent in remoteEvents) {
                    val event = convertRemoteEventToLocal(
                        remoteEvent,
                        calendar.id,
                        calendar.color
                    )
                    eventRepository.createEventFromRemote(
                        calendarId = calendar.id,
                        remoteId = remoteEvent.eventId,
                        title = remoteEvent.summary ?: "Untitled",
                        description = remoteEvent.description,
                        startTime = remoteEvent.startDate.time,
                        endTime = remoteEvent.endDate.time,
                        isAllDay = remoteEvent.isAllDay,
                        location = remoteEvent.location,
                        color = remoteEvent.color ?: calendar.color
                    )
                    events.add(event)
                }
            } catch (e: Exception) {
                Timber.e(e, "Error syncing events for calendar ${calendar.title}")
            }
        }
        events
    }

    private fun convertRemoteEventToLocal(
        remote: CalDAVEvent,
        calendarId: Long,
        defaultColor: Int
    ): Event {
        return Event(
            calendarId = calendarId,
            remoteEventId = remote.eventId,
            title = remote.summary ?: "Untitled",
            description = remote.description,
            startTime = remote.startDate.time,
            endTime = remote.endDate.time,
            isAllDay = remote.isAllDay,
            location = remote.location,
            color = remote.color ?: defaultColor,
            syncStatus = SyncStatus.SYNCED
        )
    }

    suspend fun createRemoteEvent(event: Event): Boolean = withContext(Dispatchers.IO) {
        calDAVManager?.let { manager ->
            try {
                val calendar = calendarRepository.getCalendarById(event.calendarId) ?: return@withContext false

                val calDAVEvent = CalDAVEvent().apply {
                    summary = event.title
                    description = event.description
                    startDate = Date(event.startTime)
                    endDate = Date(event.endTime)
                    isAllDay = event.isAllDay
                    location = event.location
                    color = event.color
                }

                val eventId = manager.createEvent(calendar.calendarId, calDAVEvent)
                if (eventId != null) {
                    eventRepository.updateEvent(
                        event.copy(
                            remoteEventId = eventId,
                            syncStatus = SyncStatus.SYNCED,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    true
                } else {
                    eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                    false
                }
            } catch (e: Exception) {
                Timber.e(e, "Error creating remote event")
                eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                false
            }
        } ?: false
    }

    suspend fun updateRemoteEvent(event: Event): Boolean = withContext(Dispatchers.IO) {
        if (event.remoteEventId == null) return@withContext createRemoteEvent(event)

        calDAVManager?.let { manager ->
            try {
                val calendar = calendarRepository.getCalendarById(event.calendarId) ?: return@withContext false

                val calDAVEvent = CalDAVEvent().apply {
                    eventId = event.remoteEventId
                    summary = event.title
                    description = event.description
                    startDate = Date(event.startTime)
                    endDate = Date(event.endTime)
                    isAllDay = event.isAllDay
                    location = event.location
                    color = event.color
                }

                val success = manager.updateEvent(calendar.calendarId, calDAVEvent)
                if (success) {
                    eventRepository.updateEvent(
                        event.copy(
                            syncStatus = SyncStatus.SYNCED,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                }
                success
            } catch (e: Exception) {
                Timber.e(e, "Error updating remote event")
                eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                false
            }
        } ?: false
    }

    suspend fun deleteRemoteEvent(event: Event): Boolean = withContext(Dispatchers.IO) {
        if (event.remoteEventId == null) {
            eventRepository.deleteEvent(event)
            return@withContext true
        }

        calDAVManager?.let { manager ->
            try {
                val calendar = calendarRepository.getCalendarById(event.calendarId) ?: return@withContext false

                val success = manager.deleteEvent(calendar.calendarId, event.remoteEventId)
                if (success) {
                    eventRepository.deleteEvent(event)
                } else {
                    eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                }
                success
            } catch (e: Exception) {
                Timber.e(e, "Error deleting remote event")
                eventRepository.updateEventSyncStatus(event.id, SyncStatus.SYNC_FAILED)
                false
            }
        } ?: false
    }

    suspend fun pushPendingEvents(): Int = withContext(Dispatchers.IO) {
        val pendingEvents = eventRepository.getPendingEventsForUpload()
        var successCount = 0

        for (event in pendingEvents) {
            val success = when (event.syncStatus) {
                SyncStatus.PENDING_CREATE -> createRemoteEvent(event)
                SyncStatus.PENDING_UPDATE -> updateRemoteEvent(event)
                SyncStatus.PENDING_DELETE -> deleteRemoteEvent(event)
                else -> false
            }

            if (success) successCount++
        }

        successCount
    }
}
