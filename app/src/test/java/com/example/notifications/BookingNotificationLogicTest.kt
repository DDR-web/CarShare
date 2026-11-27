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
}
