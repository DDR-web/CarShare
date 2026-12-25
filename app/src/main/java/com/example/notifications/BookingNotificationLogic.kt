package com.example.notifications

import com.example.data.Prenotazione

enum class BookingEventType {
    CREATED,
    UPDATED,
    DELETED
}

data class BookingSnapshot(
    val id: String,
    val data: String,
    val oraInizio: String,
    val oraFine: String,
    val conducente: String,
    val note: String = "",
    val createdByUid: String = ""
) {
    fun toPrenotazione(): Prenotazione = Prenotazione(
        id = id,
        data = data,
        oraInizio = oraInizio,
        oraFine = oraFine,
        conducente = conducente,
        note = note,
        createdByUid = createdByUid
    )

    fun differsContentFrom(other: BookingSnapshot): Boolean =
        data.trim() != other.data.trim() ||
            oraInizio.trim() != other.oraInizio.trim() ||
            oraFine.trim() != other.oraFine.trim() ||
            conducente.trim() != other.conducente.trim() ||
            note.trim() != other.note.trim()

    companion object {
        fun from(booking: Prenotazione): BookingSnapshot = BookingSnapshot(
            id = booking.id,
            data = booking.data.trim(),
            oraInizio = booking.oraInizio.trim(),
            oraFine = booking.oraFine.trim(),
            conducente = booking.conducente.trim(),
            note = booking.note.trim(),
            createdByUid = booking.createdByUid.trim()
        )
    }
}

data class BookingNotificationEvent(
    val type: BookingEventType,
    val booking: Prenotazione
)

/** Pure logic deciding which bookings deserve a notification on this device. */
object BookingNotificationLogic {

    private fun isSelfAction(
        booking: Prenotazione,
        currentDeviceUser: String?,
        currentUid: String?
    ): Boolean {
        val uid = currentUid?.trim().orEmpty()
        val ownerUid = booking.createdByUid.trim()
        if (uid.isNotEmpty() && ownerUid.isNotEmpty()) {
            return ownerUid == uid
        }
        val me = currentDeviceUser?.trim().orEmpty()
        return me.isNotEmpty() && booking.conducente.trim().equals(me, ignoreCase = true)
    }

    /**
     * Returns the bookings that are new (id never seen on this device) and that were not
     * made for the user of this device.
     */
    fun newBookingsToNotify(
        all: List<Prenotazione>,
        knownIds: Set<String>,
        currentDeviceUser: String?
    ): List<Prenotazione> {
        val me = currentDeviceUser?.trim().orEmpty()
        return all.filter { booking ->
            booking.id.isNotBlank() &&
                booking.id !in knownIds &&
                !(me.isNotEmpty() && booking.conducente.trim().equals(me, ignoreCase = true))
        }
    }

    /**
     * Detects CREATED, UPDATED, and DELETED booking events comparing [previousSnapshots]
     * against [incoming] active bookings and optional [deletedIds].
     *
     * When [isFullSnapshot] is true, any previously known id missing from [incoming]
     * is also treated as deleted. When [isFullSnapshot] is false (delta sync), only
     * ids explicitly passed in [deletedIds] are emitted as DELETED events.
     */
    fun detectEvents(
        previousSnapshots: Map<String, BookingSnapshot>,
        incoming: List<Prenotazione>,
        deletedIds: Set<String> = emptySet(),
        currentDeviceUser: String?,
        currentUid: String? = null,
        isFullSnapshot: Boolean = false
    ): List<BookingNotificationEvent> {
        val events = mutableListOf<BookingNotificationEvent>()
        val activeIds = mutableSetOf<String>()

        for (booking in incoming) {
            if (booking.id.isBlank() || booking.id in deletedIds) continue
            activeIds.add(booking.id)
            if (isSelfAction(booking, currentDeviceUser, currentUid)) continue

            val prev = previousSnapshots[booking.id]
            val current = BookingSnapshot.from(booking)
            when {
                prev == null -> events.add(BookingNotificationEvent(BookingEventType.CREATED, booking))
                prev.differsContentFrom(current) -> events.add(BookingNotificationEvent(BookingEventType.UPDATED, booking))
            }
        }

        val effectiveDeletedIds = if (isFullSnapshot) {
            deletedIds + (previousSnapshots.keys - activeIds)
        } else {
            deletedIds
        }

        for (deletedId in effectiveDeletedIds) {
            val prev = previousSnapshots[deletedId] ?: continue
            val prevBooking = prev.toPrenotazione()
            if (isSelfAction(prevBooking, currentDeviceUser, currentUid)) continue
            events.add(BookingNotificationEvent(BookingEventType.DELETED, prevBooking))
        }

        return events
    }

    /**
     * Computes updated snapshots after processing notifications:
     * - Keeps snapshots of unchanged previously known bookings.
     * - Automatically applies self-bookings and self-deletions.
     * - Applies other users' CREATED/UPDATED/DELETED events once included in [deliveredEventKeys].
     */
    fun computeUpdatedSnapshots(
        previousSnapshots: Map<String, BookingSnapshot>,
        incoming: List<Prenotazione>,
        deletedIds: Set<String> = emptySet(),
        currentDeviceUser: String?,
        currentUid: String? = null,
        deliveredEventKeys: Set<String> = emptySet(),
        isFullSnapshot: Boolean = false
    ): Map<String, BookingSnapshot> {
        val result = previousSnapshots.toMutableMap()
        val activeIds = mutableSetOf<String>()

        for (booking in incoming) {
            if (booking.id.isBlank() || booking.id in deletedIds) continue
            activeIds.add(booking.id)
            val snap = BookingSnapshot.from(booking)
            val prev = previousSnapshots[booking.id]
            val self = isSelfAction(booking, currentDeviceUser, currentUid)
            when {
                self -> result[booking.id] = snap
                prev == null -> {
                    val key = eventKey(BookingEventType.CREATED, booking.id)
                    if (key in deliveredEventKeys) result[booking.id] = snap
                }
                prev.differsContentFrom(snap) -> {
                    val key = eventKey(BookingEventType.UPDATED, booking.id)
                    if (key in deliveredEventKeys) result[booking.id] = snap
                }
                else -> result[booking.id] = snap
            }
        }

        val effectiveDeletedIds = if (isFullSnapshot) {
            deletedIds + (previousSnapshots.keys - activeIds)
        } else {
            deletedIds
        }

        for (deletedId in effectiveDeletedIds) {
            val prev = previousSnapshots[deletedId] ?: continue
            val self = isSelfAction(prev.toPrenotazione(), currentDeviceUser, currentUid)
            val key = eventKey(BookingEventType.DELETED, deletedId)
            if (self || key in deliveredEventKeys) {
                result.remove(deletedId)
            }
        }

        return result
    }

    fun eventKey(type: BookingEventType, bookingId: String): String = "${type.name}:$bookingId"

    /**
     * Computes the updated set of known booking IDs after a sync:
     * - Keeps all previously known IDs so a transient empty/partial response never causes duplicate spam.
     * - Automatically marks self-bookings (by [currentDeviceUser]) as known.
     * - Marks other users' bookings as known ONLY once they are in [deliveredBookingIds] (actually notified),
     *   so if a notification could not be posted yet, it will be retried on the next check.
     */
    fun computeUpdatedKnownIds(
        previousKnownIds: Set<String>,
        allBookings: List<Prenotazione>,
        currentDeviceUser: String?,
        deliveredBookingIds: Set<String>
    ): Set<String> {
        val me = currentDeviceUser?.trim().orEmpty()
        val selfBookingIds = allBookings
            .filter { it.id.isNotBlank() && me.isNotEmpty() && it.conducente.trim().equals(me, ignoreCase = true) }
            .map { it.id }
            .toSet()
        return previousKnownIds + selfBookingIds + deliveredBookingIds
    }
}
