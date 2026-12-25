package com.example.notifications

import com.example.data.Prenotazione
import org.junit.Assert.assertEquals
import org.junit.Test

class BookingNotificationLogicTest {
    private fun b(id: String, who: String) = Prenotazione(id, "29/10/2026", "09:00", "13:00", who)

    @Test
    fun notifiesOnlyNewBookingsOfTheOtherUser() {
        val all = listOf(b("1", "Sarah"), b("2", "Tom"), b("3", "Sarah"))
        val result = BookingNotificationLogic.newBookingsToNotify(all, setOf("1"), "Tom")
        assertEquals(listOf("3"), result.map { it.id })
    }

    @Test
    fun notifiesAllNewWhenDeviceUserUnknown() {
        val all = listOf(b("1", "Sarah"), b("2", "Tom"))
        val result = BookingNotificationLogic.newBookingsToNotify(all, emptySet(), null)
        assertEquals(listOf("1", "2"), result.map { it.id })
    }

    @Test
    fun noNotificationsWhenNothingNew() {
        val all = listOf(b("1", "Sarah"))
        assertEquals(emptyList<Prenotazione>(), BookingNotificationLogic.newBookingsToNotify(all, setOf("1"), "Tom"))
    }

    @Test
    fun ignoresCaseAndLeadingTrailingWhitespace() {
        val all = listOf(b("1", "  Tom  "))
        val result = BookingNotificationLogic.newBookingsToNotify(all, emptySet(), "tom")
        assertEquals(emptyList<Prenotazione>(), result)
    }

    @Test
    fun doesNotExcludeSubstringDriverName() {
        val all = listOf(b("1", "Tomas"))
        val result = BookingNotificationLogic.newBookingsToNotify(all, emptySet(), "Tom")
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun detectsCreatedUpdatedAndDeletedEvents() {
        val old1 = Prenotazione("1", "29/10/2026", "09:00", "11:00", "Sarah", note = "work", createdByUid = "uid-sarah")
        val old2 = Prenotazione("2", "29/10/2026", "14:00", "16:00", "Sarah", createdByUid = "uid-sarah")
        val prev = mapOf(
            "1" to BookingSnapshot.from(old1),
            "2" to BookingSnapshot.from(old2)
        )

        val updated1 = old1.copy(oraFine = "12:00")
        val created3 = Prenotazione("3", "30/10/2026", "08:00", "10:00", "Sarah", createdByUid = "uid-sarah")

        val events = BookingNotificationLogic.detectEvents(
            previousSnapshots = prev,
            incoming = listOf(updated1, created3),
            deletedIds = setOf("2"),
            currentDeviceUser = "Tom",
            currentUid = "uid-tom",
            isFullSnapshot = false
        )

        assertEquals(3, events.size)
        assertEquals(BookingEventType.UPDATED, events.find { it.booking.id == "1" }?.type)
        assertEquals(BookingEventType.CREATED, events.find { it.booking.id == "3" }?.type)
        assertEquals(BookingEventType.DELETED, events.find { it.booking.id == "2" }?.type)
    }

    @Test
    fun detectsDeletedOnFullSnapshotAndSuppressesSelfEvents() {
        val mine = Prenotazione("1", "29/10/2026", "09:00", "11:00", "Tom", createdByUid = "uid-tom")
        val other = Prenotazione("2", "29/10/2026", "14:00", "16:00", "Sarah", createdByUid = "uid-sarah")
        val prev = mapOf(
            "1" to BookingSnapshot.from(mine),
            "2" to BookingSnapshot.from(other)
        )

        val events = BookingNotificationLogic.detectEvents(
            previousSnapshots = prev,
            incoming = emptyList(),
            currentDeviceUser = "Tom",
            currentUid = "uid-tom",
            isFullSnapshot = true
        )

        assertEquals(1, events.size)
        assertEquals(BookingEventType.DELETED, events[0].type)
        assertEquals("2", events[0].booking.id)
    }

    @Test
    fun computeUpdatedSnapshotsOnlyAdvancesDeliveredEvents() {
        val other = Prenotazione("2", "29/10/2026", "14:00", "16:00", "Sarah", createdByUid = "uid-sarah")
        val updated = BookingNotificationLogic.computeUpdatedSnapshots(
            previousSnapshots = emptyMap(),
            incoming = listOf(other),
            currentDeviceUser = "Tom",
            currentUid = "uid-tom",
            deliveredEventKeys = emptySet(),
            isFullSnapshot = false
        )
        assertEquals(emptyMap<String, BookingSnapshot>(), updated)

        val afterDelivery = BookingNotificationLogic.computeUpdatedSnapshots(
            previousSnapshots = updated,
            incoming = listOf(other),
            currentDeviceUser = "Tom",
            currentUid = "uid-tom",
            deliveredEventKeys = setOf(BookingNotificationLogic.eventKey(BookingEventType.CREATED, "2")),
            isFullSnapshot = false
        )
        assertEquals(setOf("2"), afterDelivery.keys)
    }
}
