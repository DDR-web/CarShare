package com.example.notifications

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import com.example.data.FirebaseRepository
import com.example.data.FirebaseRuntimeManager
import com.example.data.settings.SettingsManager
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Periodically (every ~10-15 minutes, even with the app closed) checks the group's
 * `lastBookingsUpdatedAt` marker (1 Firestore read when idle) and only fetches changed
 * booking documents (`whereGreaterThan("updatedAt", cursor)`) to notify created,
 * updated, and deleted bookings by other users.
 */
class BookingCheckJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        BookingScheduler.scheduleNextAlarm(applicationContext)
        running = scope.launch {
            var retry = false
            try {
                checkBookings(applicationContext)
            } catch (_: Exception) {
                retry = true
            }
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Schedules the periodic check via [BookingScheduler]. */
        fun schedule(context: Context) {
            BookingScheduler.schedule(context)
        }

        suspend fun checkBookings(context: Context) {
            if (!FirebaseRuntimeManager.ensureInitialized(context)) return
            val settings = SettingsManager(context).settings.value
            val groupId = settings.groupId?.takeIf { it.isNotBlank() } ?: return
            val store = BookingNotificationStore(context)
            val repository = FirebaseRepository()
            val effectiveUser = settings.currentDeviceUser?.takeIf { it.isNotBlank() }

            // 1 single read to check if anything changed since our last sync (also calls ensureSignedIn())
            val remoteCursor = repository.getGroupLastBookingsCursor(groupId)
            val currentUid = repository.currentUid()
            val lastCursor = store.lastBookingsCursor()

            if (store.isSeeded &&
                lastCursor != null &&
                remoteCursor != null &&
                remoteCursor <= lastCursor
            ) {
                return
            }

            if (!store.isSeeded || lastCursor == null) {
                val all = repository.getBookingsOnce(groupId)
                val seedCursor = remoteCursor ?: com.example.data.SyncCursor.fromEpochMs(System.currentTimeMillis())
                synchronized(BookingNotificationStore.syncLock) {
                    store.markSeen(all)
                    store.saveLastBookingsCursor(seedCursor)
                }
                return
            }

            val delta = repository.getBookingsChangedSince(groupId, lastCursor)
            val nextCursor = maxOf(
                delta.maxUpdatedAtCursor ?: lastCursor,
                remoteCursor ?: lastCursor,
                lastCursor
            )

            synchronized(BookingNotificationStore.syncLock) {
                val strings = AppStrings.forLanguage(settings.language)
                val previousSnapshots = store.knownSnapshots()
                val events = BookingNotificationLogic.detectEvents(
                    previousSnapshots = previousSnapshots,
                    incoming = delta.active,
                    deletedIds = delta.deletedIds,
                    currentDeviceUser = effectiveUser,
                    currentUid = currentUid,
                    isFullSnapshot = false
                )
                val deliveredKeys = mutableSetOf<String>()
                if (events.isNotEmpty()) {
                    android.util.Log.d("BookingCheckJobService", "Notifying ${events.size} booking event(s)")
                }
                for (event in events) {
                    if (BookingNotifier.notifyBookingEvent(context, event, strings)) {
                        deliveredKeys.add(BookingNotificationLogic.eventKey(event.type, event.booking.id))
                    }
                }
                val updatedSnapshots = BookingNotificationLogic.computeUpdatedSnapshots(
                    previousSnapshots = previousSnapshots,
                    incoming = delta.active,
                    deletedIds = delta.deletedIds,
                    currentDeviceUser = effectiveUser,
                    currentUid = currentUid,
                    deliveredEventKeys = deliveredKeys,
                    isFullSnapshot = false
                )
                store.saveSnapshots(updatedSnapshots)
                // Only advance the cursor once all detected events were delivered, so failed
                // notifications get retried cleanly on the next check.
                if (deliveredKeys.size == events.size && nextCursor > com.example.data.SyncCursor.ZERO) {
                    store.saveLastBookingsCursor(nextCursor)
                }
            }
        }
    }
}
