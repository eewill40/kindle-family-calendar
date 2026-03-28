package com.kindlecalendar.app.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.kindlecalendar.app.data.local.CalendarDao
import com.kindlecalendar.app.data.model.Account
import com.kindlecalendar.app.util.PreferenceManager
import kotlinx.coroutines.flow.Flow
import timber.log.Timber

class AccountRepository(
    private val dao: CalendarDao,
    private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    val preferenceManager = PreferenceManager(encryptedPrefs)

    fun getAllAccounts(): Flow<List<Account>> = dao.getAllAccounts()

    suspend fun getAccountById(id: Long): Account? = dao.getAccountById(id)

    suspend fun getAccountByEmail(email: String): Account? = dao.getAccountByEmail(email)

    suspend fun addAccount(account: Account): Long {
        Timber.d("Adding account: ${account.email}")
        return dao.insertAccount(account)
    }

    suspend fun updateAccount(account: Account) {
        Timber.d("Updating account: ${account.email}")
        dao.updateAccount(account)
    }

    suspend fun removeAccount(account: Account) {
        Timber.d("Removing account: ${account.email}")
        dao.deleteAccount(account)
        // Also delete associated calendars and events
        val calendars = dao.getCalendarsByAccountId(account.id).firstOrNull() ?: emptyList()
        calendars.forEach { calendar ->
            dao.deleteEventsByCalendarId(calendar.id)
            dao.deleteCalendar(calendar)
        }
    }

    suspend fun updateLastSyncTime(accountId: Long, timestamp: Long) {
        val account = dao.getAccountById(accountId) ?: return
        dao.updateAccount(account.copy(lastSyncTime = timestamp))
    }

    suspend fun isEnabled(accountId: Long): Boolean {
        return dao.getAccountById(accountId)?.isEnabled ?: false
    }
}
