package com.kindlecalendar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.kindlecalendar.app.data.local.AppDatabase
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.data.repository.AccountRepository
import com.kindlecalendar.app.data.repository.EventRepository
import com.kindlecalendar.app.util.PreferenceManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val eventRepository = EventRepository(database.calendarDao())
    private val accountRepository = AccountRepository(database.calendarDao(), application)

    private val _autoReturnTimeout = MutableLiveData<Int>()
    val autoReturnTimeout: LiveData<Int> = _autoReturnTimeout

    private lateinit var preferenceManager: PreferenceManager

    init {
        loadSettings()
    }

    private fun loadSettings() {
        // Initialize preference manager
        // In production, this should use proper dependency injection
        _autoReturnTimeout.value = 30 // Default value
    }

    fun getAutoReturnTimeout(): Int {
        return _autoReturnTimeout.value ?: 30
    }

    fun setAutoReturnTimeout(seconds: Int) {
        _autoReturnTimeout.value = seconds
        // Save to preferences
    }

    fun getEventCount() = eventRepository.getEventCount()

    fun getEventsForDateRange(start: Long, end: Long) =
        eventRepository.getEventsForDateRange(start, end)

    fun addEvent(event: Event) = viewModelScope.launch {
        try {
            val id = eventRepository.addEvent(event)
            Timber.d("Event added with ID: $id")
        } catch (e: Exception) {
            Timber.e(e, "Error adding event")
        }
    }

    fun updateEvent(event: Event) = viewModelScope.launch {
        try {
            eventRepository.updateEvent(event)
            Timber.d("Event updated: ${event.title}")
        } catch (e: Exception) {
            Timber.e(e, "Error updating event")
        }
    }

    fun deleteEvent(event: Event) = viewModelScope.launch {
        try {
            eventRepository.deleteEvent(event)
            Timber.d("Event deleted: ${event.title}")
        } catch (e: Exception) {
            Timber.e(e, "Error deleting event")
        }
    }

    fun getAccounts() = accountRepository.getAllAccounts()
}
