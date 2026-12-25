package com.example.notifications

import android.content.Context
import androidx.core.content.edit
import com.example.data.Prenotazione
import org.json.JSONArray
import org.json.JSONObject

/** Remembers booking snapshots and the last delta-sync cursor seen on this device. */
class BookingNotificationStore(context: Context) {
    private val prefs = context.getSharedPreferences("carshare_notifications", Context.MODE_PRIVATE)

    /** False until the first successful sync: the first sync must not notify old bookings. */
    val isSeeded: Boolean get() = prefs.getBoolean(KEY_SEEDED, false)

    fun knownIds(): Set<String> =
        (prefs.getStringSet(KEY_IDS, emptySet()) ?: emptySet()).toSet()

    fun knownSnapshots(): Map<String, BookingSnapshot> {
        val raw = prefs.getString(KEY_SNAPSHOTS, null) ?: return emptyMap()
        return try {
            val arr = JSONArray(raw)
            buildMap(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    put(
                        id,
                        BookingSnapshot(
                            id = id,
                            data = obj.optString("data"),
                            oraInizio = obj.optString("oraInizio"),
                            oraFine = obj.optString("oraFine"),
                            conducente = obj.optString("conducente"),
                            note = obj.optString("note"),
                            createdByUid = obj.optString("createdByUid")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun lastBookingsUpdatedAtMs(): Long = prefs.getLong(KEY_LAST_BOOKINGS_UPDATED_AT_MS, 0L)

    fun lastBookingsCursor(): com.example.data.SyncCursor? {
        if (prefs.contains(KEY_LAST_CURSOR_SEC)) {
            val sec = prefs.getLong(KEY_LAST_CURSOR_SEC, 0L)
            val ns = prefs.getInt(KEY_LAST_CURSOR_NS, 0)
            if (sec > 0L || ns > 0) return com.example.data.SyncCursor(sec, ns)
        }
        val legacyMs = lastBookingsUpdatedAtMs()
        return if (legacyMs > 0L) com.example.data.SyncCursor.fromEpochMs(legacyMs) else null
    }

    fun saveLastBookingsCursor(cursor: com.example.data.SyncCursor) {
        if (cursor <= com.example.data.SyncCursor.ZERO) return
        val epochMs = cursor.seconds * 1000L + (cursor.nanoseconds / 1_000_000L)
        prefs.edit {
            putLong(KEY_LAST_CURSOR_SEC, cursor.seconds)
            putInt(KEY_LAST_CURSOR_NS, cursor.nanoseconds)
            putLong(KEY_LAST_BOOKINGS_UPDATED_AT_MS, epochMs)
        }
    }

    fun saveLastBookingsUpdatedAtMs(epochMs: Long) {
        if (epochMs <= 0L) return
        saveLastBookingsCursor(com.example.data.SyncCursor.fromEpochMs(epochMs))
    }

    /** Replaces/merges the known snapshots with the ones currently on the server (used for seeding). */
    fun markSeen(bookings: List<Prenotazione>, syncTimestampMs: Long = 0L) {
        synchronized(syncLock) {
            val mergedSnapshots = knownSnapshots().toMutableMap()
            for (b in bookings) {
                if (b.id.isNotBlank()) {
                    mergedSnapshots[b.id] = BookingSnapshot.from(b)
                }
            }
            saveSnapshots(mergedSnapshots)
            if (syncTimestampMs > 0L) {
                saveLastBookingsUpdatedAtMs(syncTimestampMs)
            }
        }
    }

    fun saveSnapshots(snapshots: Map<String, BookingSnapshot>) {
        val arr = JSONArray()
        for (snap in snapshots.values) {
            val obj = JSONObject().apply {
                put("id", snap.id)
                put("data", snap.data)
                put("oraInizio", snap.oraInizio)
                put("oraFine", snap.oraFine)
                put("conducente", snap.conducente)
                put("note", snap.note)
                put("createdByUid", snap.createdByUid)
            }
            arr.put(obj)
        }
        prefs.edit {
            putStringSet(KEY_IDS, HashSet(snapshots.keys))
            putString(KEY_SNAPSHOTS, arr.toString())
            putBoolean(KEY_SEEDED, true)
        }
    }

    fun upsertSnapshot(booking: Prenotazione) {
        if (booking.id.isBlank() || !isSeeded) return
        synchronized(syncLock) {
            val map = knownSnapshots().toMutableMap()
            map[booking.id] = BookingSnapshot.from(booking)
            saveSnapshots(map)
        }
    }

    fun removeSnapshot(bookingId: String) {
        if (bookingId.isBlank() || !isSeeded) return
        synchronized(syncLock) {
            val map = knownSnapshots().toMutableMap()
            if (map.remove(bookingId) != null) {
                saveSnapshots(map)
            }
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

    fun reset() {
        synchronized(syncLock) {
            prefs.edit {
                remove(KEY_IDS)
                remove(KEY_SNAPSHOTS)
                remove(KEY_SEEDED)
                remove(KEY_LAST_BOOKINGS_UPDATED_AT_MS)
                remove(KEY_LAST_CURSOR_SEC)
                remove(KEY_LAST_CURSOR_NS)
            }
        }
    }

    companion object {
        internal val syncLock = Any()
        private const val KEY_IDS = "known_booking_ids"
        private const val KEY_SNAPSHOTS = "known_booking_snapshots"
        private const val KEY_SEEDED = "seeded"
        private const val KEY_LAST_BOOKINGS_UPDATED_AT_MS = "last_bookings_updated_at_ms"
        private const val KEY_LAST_CURSOR_SEC = "last_bookings_cursor_sec"
        private const val KEY_LAST_CURSOR_NS = "last_bookings_cursor_ns"
    }
}
