package com.example.ui.util

import com.example.data.Prenotazione
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class AvailabilityHelperTest {
    @Test
    fun testCarAvailableWhenNoBookings() {
        val now = LocalDateTime.of(2026, 10, 27, 14, 0)
        assertTrue(AvailabilityHelper.isCarAvailable(emptyList(), now))
    }

    @Test
    fun testCarInUseWhenNowIsInsideBookingRange() {
        val now = LocalDateTime.of(2026, 10, 27, 10, 30)
        val bookings = listOf(
            Prenotazione("1", "27/10/2026", "09:00", "13:00", "Sarah", "")
        )
        assertFalse(AvailabilityHelper.isCarAvailable(bookings, now))
    }

    @Test
    fun testCarAvailableWhenNowIsOutsideBookingRange() {
        val now = LocalDateTime.of(2026, 10, 27, 14, 30)
        val bookings = listOf(
            Prenotazione("1", "27/10/2026", "09:00", "13:00", "Sarah", "")
        )
        assertTrue(AvailabilityHelper.isCarAvailable(bookings, now))
    }

    @Test
    fun testCarAvailableWhenBookingIsOnDifferentDay() {
        val now = LocalDateTime.of(2026, 10, 27, 10, 30)
        val bookings = listOf(
            Prenotazione("1", "28/10/2026", "09:00", "13:00", "Sarah", "")
        )
        assertTrue(AvailabilityHelper.isCarAvailable(bookings, now))
    }

    @Test
    fun testCarAvailableWithVariousDateFormats() {
        // Test ISO format 2026-10-27 as well as DD/MM/YYYY
        val now = LocalDateTime.of(2026, 10, 27, 11, 0)
        val bookings = listOf(
            Prenotazione("1", "2026-10-27", "10:00", "12:00", "Tom", "")
        )
        assertFalse(AvailabilityHelper.isCarAvailable(bookings, now))
    }

    @Test
    fun testCarInUseUntilMidnightWhenEndTimeIs0000() {
        val now = LocalDateTime.of(2026, 10, 31, 22, 30)
        val bookings = listOf(
            Prenotazione("1", "2026-10-31", "15:00", "00:00", "Sara", "Halloween")
        )
        assertFalse(AvailabilityHelper.isCarAvailable(bookings, now))
    }
}
