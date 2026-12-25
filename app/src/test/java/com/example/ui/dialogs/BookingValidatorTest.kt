package com.example.ui.dialogs

import com.example.data.Prenotazione
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingValidatorTest {
    @Test
    fun validBookingPassesValidation() {
        assertNull(BookingValidator.validate("27/11/2026", "09:00", "13:00"))
        assertNull(BookingValidator.validate("2026-11-27", "8:30", "10:00"))
        assertNull(BookingValidator.validate("27/11/2026", "15:00", "00:00"))
    }

    @Test
    fun invalidDateReturnsInvalidDateError() {
        assertEquals(
            BookingValidationError.INVALID_DATE,
            BookingValidator.validate("27-11-2026", "09:00", "13:00")
        )
        assertEquals(
            BookingValidationError.INVALID_DATE,
            BookingValidator.validate("", "09:00", "13:00")
        )
        assertEquals(
            BookingValidationError.INVALID_DATE,
            BookingValidator.validate("32/13/2026", "09:00", "13:00")
        )
    }

    @Test
    fun equalOrInvertedTimeRangeReturnsInvalidTimeRangeError() {
        assertEquals(
            BookingValidationError.INVALID_TIME_RANGE,
            BookingValidator.validate("27/11/2026", "13:00", "13:00")
        )
        assertEquals(
            BookingValidationError.INVALID_TIME_RANGE,
            BookingValidator.validate("27/11/2026", "15:00", "09:00")
        )
    }

    @Test
    fun bookingOwnershipAllowsOnlyOwnerToModifyOrDelete() {
        val booking = Prenotazione(
            id = "b1",
            data = "16/12/2026",
            oraInizio = "10:00",
            oraFine = "12:00",
            conducente = "Alice"
        )
        assertTrue(BookingOwnership.canModify(booking, "Alice"))
        assertTrue(BookingOwnership.canModify(booking, "  alice  "))
        assertFalse(BookingOwnership.canModify(booking, "Bob"))
        assertFalse(BookingOwnership.canModify(booking, ""))
        assertFalse(BookingOwnership.canModify(booking, null))
    }

    @Test
    fun bookingOwnershipChecksCreatedByUidWhenPresent() {
        val booking = Prenotazione(
            id = "b2",
            data = "16/12/2026",
            oraInizio = "10:00",
            oraFine = "12:00",
            conducente = "Alice",
            createdByUid = "uid-alice"
        )
        assertTrue(BookingOwnership.canModify(booking, "Alice", currentUid = "uid-alice"))
        assertFalse(BookingOwnership.canModify(booking, "Alice", currentUid = "uid-bob"))
        assertFalse(BookingOwnership.canModify(booking, "Bob", currentUid = "uid-bob"))
    }

    @Test
    fun overlappingBookingReturnsOverlappingError() {
        val existing = listOf(
            Prenotazione("b1", "27/11/2026", "09:00", "13:00", "Alice")
        )
        assertEquals(
            BookingValidationError.OVERLAPPING_BOOKING,
            BookingValidator.validate("27/11/2026", "10:00", "12:00", existing)
        )
        assertEquals(
            BookingValidationError.OVERLAPPING_BOOKING,
            BookingValidator.validate("27/11/2026", "08:00", "10:00", existing)
        )
        assertEquals(
            BookingValidationError.OVERLAPPING_BOOKING,
            BookingValidator.validate("27/11/2026", "12:59", "14:00", existing)
        )
    }

    @Test
    fun touchingEndpointsAndOtherDatesAndSelfEditAreAllowed() {
        val existing = listOf(
            Prenotazione("b1", "27/11/2026", "09:00", "13:00", "Alice"),
            Prenotazione("b2", "27/11/2026", "18:00", "00:00", "Bob")
        )
        assertNull(BookingValidator.validate("27/11/2026", "13:00", "15:00", existing))
        assertNull(BookingValidator.validate("27/11/2026", "07:00", "09:00", existing))
        assertNull(BookingValidator.validate("28/11/2026", "10:00", "12:00", existing))
        assertNull(BookingValidator.validate("27/11/2026", "09:30", "13:30", existing, excludeBookingId = "b1"))
        assertEquals(
            BookingValidationError.OVERLAPPING_BOOKING,
            BookingValidator.validate("27/11/2026", "22:00", "00:00", existing)
        )
    }
}
