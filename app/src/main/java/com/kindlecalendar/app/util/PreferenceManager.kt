package com.kindlecalendar.app.util

import android.content.SharedPreferences
import timber.log.Timber

class PreferenceManager(private val prefs: SharedPreferences) {

    companion object {
        const val KEY_SYNC_INTERVAL = "sync_interval_minutes"
        const val KEY_AUTO_RETURN_SECONDS = "auto_return_seconds"
        const val KEY_KIOSK_MODE = "kiosk_mode"
        const val DEFAULT_SYNC_INTERVAL = 5
        const val DEFAULT_AUTO_RETURN_SECONDS = 30
    }

    var syncIntervalMinutes: Int
        get() = prefs.getInt(KEY_SYNC_INTERVAL, DEFAULT_SYNC_INTERVAL)
        set(value) = prefs.edit().putInt(KEY_SYNC_INTERVAL, value).apply()

    var autoReturnSeconds: Int
        get() = prefs.getInt(KEY_AUTO_RETURN_SECONDS, DEFAULT_AUTO_RETURN_SECONDS)
        set(value) = prefs.edit().putInt(KEY_AUTO_RETURN_SECONDS, value).apply()

    var kioskMode: Boolean
        get() = prefs.getBoolean(KEY_KIOSK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_KIOSK_MODE, value).apply()

    var lastSyncTime: Long
        get() = prefs.getLong("last_sync_time", 0)
        set(value) = prefs.edit().putLong("last_sync_time", value).apply()

    fun clear() {
        prefs.edit().clear().apply()
        Timber.d("Preferences cleared")
    }
}
