package com.example.ui.util

import com.example.data.Prenotazione
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object AvailabilityHelper {
    private val datePatterns = listOf(
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd")
    )

    private val timePatterns = listOf(
        DateTimeFormatter.ofPattern("H:mm"),
        DateTimeFormatter.ofPattern("HH:mm")
    )

    fun parseDate(dateStr: String): LocalDate? {
        val trimmed = dateStr.trim()
        for (pattern in datePatterns) {
            try {
                return LocalDate.parse(trimmed, pattern)
            } catch (e: DateTimeParseException) {
                // Try next
            }
        }
        return null
    }

    fun parseTime(timeStr: String): LocalTime? {
        val trimmed = timeStr.trim()
        for (pattern in timePatterns) {
            try {
                return LocalTime.parse(trimmed, pattern)
            } catch (e: DateTimeParseException) {
                // Try next
            }
        }
        return null
    }

    fun isWithinBookingRange(currentTime: LocalTime, startTime: LocalTime, endTime: LocalTime): Boolean {
        return if (endTime == LocalTime.MIDNIGHT && startTime != LocalTime.MIDNIGHT) {
            // Treat 00:00 end time as midnight at the end of the day (24:00)
            !currentTime.isBefore(startTime)
        } else {
            !currentTime.isBefore(startTime) && currentTime.isBefore(endTime)
        }
    }

    fun isCarAvailable(bookings: List<Prenotazione>, now: LocalDateTime): Boolean {
        return getCurrentBooking(bookings, now) == null
    }

    fun getCurrentBooking(bookings: List<Prenotazione>, now: LocalDateTime): Prenotazione? {
        val today = now.toLocalDate()
        val currentTime = now.toLocalTime()

        for (booking in bookings) {
            val bookingDate = parseDate(booking.data) ?: continue
            if (bookingDate == today) {
                val startTime = parseTime(booking.oraInizio) ?: continue
                val endTime = parseTime(booking.oraFine) ?: continue

                if (isWithinBookingRange(currentTime, startTime, endTime)) {
                    return booking
                }
            }
        }
        return null
    }
}
