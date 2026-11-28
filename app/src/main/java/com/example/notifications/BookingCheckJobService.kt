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
 * Periodically (every ~10-15 minutes, even with the app closed) reads the group's bookings
 * from Cloud Firestore and notifies bookings made by other users.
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
            val all = repository.getBookingsOnce(groupId)

            val effectiveUser = settings.currentDeviceUser?.takeIf { it.isNotBlank() }

            synchronized(BookingNotificationStore.syncLock) {
                if (store.isSeeded) {
                    val strings = AppStrings.forLanguage(settings.language)
                    val previousKnown = store.knownIds()
                    val newOnes = BookingNotificationLogic
                        .newBookingsToNotify(all, previousKnown, effectiveUser)
                    val deliveredIds = mutableSetOf<String>()
                    if (newOnes.isNotEmpty()) {
                        android.util.Log.d("BookingCheckJobService", "Notifying ${newOnes.size} new booking(s)")
                    }
                    for (booking in newOnes) {
                        if (BookingNotifier.notifyNewBooking(context, booking, strings)) {
                            deliveredIds.add(booking.id)
                        }
                    }
                    val updatedKnown = BookingNotificationLogic.computeUpdatedKnownIds(
                        previousKnownIds = previousKnown,
                        allBookings = all,
                        currentDeviceUser = effectiveUser,
                        deliveredBookingIds = deliveredIds
                    )
                    store.saveKnownIds(updatedKnown)
                } else {
                    store.markSeen(all)
                }
            }
        }
    }
}
