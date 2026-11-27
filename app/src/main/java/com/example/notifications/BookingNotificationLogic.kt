package com.example.notifications

import com.example.data.Prenotazione

/** Pure logic deciding which bookings deserve a notification on this device. */
object BookingNotificationLogic {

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
