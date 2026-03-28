package com.kindlecalendar.app.work

import android.content.Context
import androidx.work.*
import com.kindlecalendar.app.data.local.AppDatabase
import com.kindlecalendar.app.data.model.SyncStatus
import com.kindlecalendar.app.data.repository.AccountRepository
import com.kindlecalendar.app.data.repository.EventRepository
import com.kindlecalendar.app.util.CalDAVHelper
import com.kindlecalendar.app.util.PreferenceManager
import kotlinx.coroutines.*
import timber.log.Timber
import java.util.concurrent.TimeUnit

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "calendar_sync_work"
        const val TAG = "SyncWorker"

        fun scheduleSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                15, TimeUnit.MINUTES // Minimum period for periodic work
            )
                .setConstraints(constraints)
                .addTag(TAG)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )

            Timber.d("Scheduled periodic sync work")
        }

        fun cancelSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Timber.d("Cancelled periodic sync work")
        }

        fun enqueueImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .addTag(TAG)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
            Timber.d("Enqueued immediate sync work")
        }
    }

    private val database = AppDatabase.getDatabase(applicationContext)
    private val accountRepository = AccountRepository(database.calendarDao(), applicationContext)
    private val eventRepository = EventRepository(database.calendarDao())

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Timber.d("Starting sync work")

        try {
            val accounts = accountRepository.getAllAccounts().firstOrNull()?.filter { it.isEnabled } ?: emptyList()

            if (accounts.isEmpty()) {
                Timber.w("No enabled accounts found for sync")
                return@withContext Result.success()
            }

            var totalSynced = 0

            for (account in accounts) {
                Timber.d("Syncing account: ${account.email}")

                // Initialize CalDAV helper
                val calDAVHelper = CalDAVHelper(applicationContext, eventRepository, object : com.kindlecalendar.app.data.repository.CalendarRepository(database.calendarDao()) {})
                calDAVHelper.initialize(account)

                // Sync calendars
                val calendars = calDAVHelper.syncCalendars(account.id)

                // Sync events for each calendar (next 30 days)
                val now = System.currentTimeMillis()
                val thirtyDaysLater = now + (30L * 24 * 60 * 60 * 1000)

                for (calendar in calendars) {
                    val syncedEvents = calDAVHelper.syncEvents(calendar, now, thirtyDaysLater)
                    totalSynced += syncedEvents.size
                }

                // Push pending events
                val pushedCount = calDAVHelper.pushPendingEvents()
                totalSynced += pushedCount

                // Update last sync time
                accountRepository.updateLastSyncTime(account.id, System.currentTimeMillis())

                Timber.d("Completed sync for account ${account.email}: $totalSynced events")
            }

            // Update preference
            val prefs = PreferenceManager(
                androidx.security.crypto.EncryptedSharedPreferences.create(
                    applicationContext,
                    "secure_prefs",
                    androidx.security.crypto.MasterKey.Builder(applicationContext)
                        .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                        .build(),
                    androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            )
            prefs.lastSyncTime = System.currentTimeMillis()

            Timber.d("Sync work completed successfully. Total events synced: $totalSynced")
            Result.success()

        } catch (e: Exception) {
            Timber.e(e, "Error during sync work")
            Result.retry()
        }
    }
}
