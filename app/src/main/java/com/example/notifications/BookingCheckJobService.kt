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
            val currentUid = repository.currentUid()

            // 1 single read to check if anything changed since our last sync
            val group = repository.getGroupOnce(groupId) ?: return
            val lastSyncMs = store.lastBookingsUpdatedAtMs()
            val remoteBookingsUpdatedAtMs = group.lastBookingsUpdatedAtMs

            if (store.isSeeded &&
                lastSyncMs > 0L &&
                remoteBookingsUpdatedAtMs != null &&
                remoteBookingsUpdatedAtMs <= lastSyncMs
            ) {
                return
            }

            if (!store.isSeeded || lastSyncMs <= 0L) {
                val all = repository.getBookingsOnce(groupId)
                val seedCursorMs = remoteBookingsUpdatedAtMs ?: System.currentTimeMillis()
                synchronized(BookingNotificationStore.syncLock) {
                    store.markSeen(all, syncTimestampMs = seedCursorMs)
                }
                return
            }

            val delta = repository.getBookingsChangedSince(groupId, lastSyncMs)
            val nextCursorMs = maxOf(
                delta.maxUpdatedAtMs,
                remoteBookingsUpdatedAtMs ?: 0L,
                lastSyncMs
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
                if (deliveredKeys.size == events.size && nextCursorMs > 0L) {
                    store.saveLastBookingsUpdatedAtMs(nextCursorMs)
                }
            }
        }
    }
}
