package com.kindlecalendar.app.data.repository

import com.kindlecalendar.app.data.local.CalendarDao
import com.kindlecalendar.app.data.model.Calendar
import kotlinx.coroutines.flow.Flow
import timber.log.Timber

class CalendarRepository(
    private val dao: CalendarDao
) {
    fun getCalendarsByAccountId(accountId: Long): Flow<List<Calendar>> =
        dao.getCalendarsByAccountId(accountId)

    suspend fun getCalendarById(id: Long): Calendar? = dao.getCalendarById(id)

    suspend fun getCalendarByRemoteId(calendarId: String, accountId: Long): Calendar? =
        dao.getCalendarByRemoteId(calendarId, accountId)

    suspend fun addCalendar(calendar: Calendar): Long {
        Timber.d("Adding calendar: ${calendar.title}")
        return dao.insertCalendar(calendar)
    }

    suspend fun updateCalendar(calendar: Calendar) {
        Timber.d("Updating calendar: ${calendar.title}")
        dao.updateCalendar(calendar)
    }

    suspend fun deleteCalendar(calendar: Calendar) {
        Timber.d("Deleting calendar: ${calendar.title}")
        dao.deleteCalendar(calendar)
    }

    suspend fun updateSyncToken(calendarId: Long, syncToken: String?) {
        val calendar = dao.getCalendarById(calendarId) ?: return
        dao.updateCalendar(calendar.copy(syncToken = syncToken))
    }
}
