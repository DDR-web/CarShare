package com.example.notifications

import android.content.Context
import androidx.core.content.edit
import com.example.data.Prenotazione

/** Remembers which booking ids this device has already seen (in the app or via a notification). */
class BookingNotificationStore(context: Context) {
    private val prefs = context.getSharedPreferences("carshare_notifications", Context.MODE_PRIVATE)

    /** False until the first successful sync: the first sync must not notify old bookings. */
    val isSeeded: Boolean get() = prefs.getBoolean(KEY_SEEDED, false)

    fun knownIds(): Set<String> =
        (prefs.getStringSet(KEY_IDS, emptySet()) ?: emptySet()).toSet()

    /** Replaces the known ids with the ones currently on the sheet (used for initial seeding or direct set). */
    fun markSeen(bookings: List<Prenotazione>) {
        synchronized(syncLock) {
            val merged = knownIds() + bookings.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
            saveKnownIds(merged)
        }
    }

    fun addKnownId(id: String) {
        if (id.isBlank()) return
        synchronized(syncLock) {
            saveKnownIds(knownIds() + id)
        }
    }

    fun saveKnownIds(ids: Set<String>) {
        prefs.edit {
            putStringSet(KEY_IDS, HashSet(ids))
            putBoolean(KEY_SEEDED, true)
        }
    }

    companion object {
        internal val syncLock = Any()
        private const val KEY_IDS = "known_booking_ids"
        private const val KEY_SEEDED = "seeded"
    }
}
