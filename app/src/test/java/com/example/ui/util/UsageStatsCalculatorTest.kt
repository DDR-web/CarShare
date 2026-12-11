package com.example.ui.util

import com.example.data.DriverProfileKey
import com.example.data.Prenotazione
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UsageStatsCalculatorTest {

    @Test
    fun durationHandlesNormalAndMidnightEndTimes() {
        assertEquals(150L, UsageStatsCalculator.durationMinutes("09:00", "11:30"))
        assertEquals(540L, UsageStatsCalculator.durationMinutes("15:00", "00:00"))
        assertEquals(0L, UsageStatsCalculator.durationMinutes("15:00", "12:00"))
        assertEquals(0L, UsageStatsCalculator.durationMinutes("10:00", "10:00"))
    }

    @Test
    fun formatDurationProducesReadableHoursAndMinutes() {
        assertEquals("0h", UsageStatsCalculator.formatDuration(0L))
        assertEquals("45m", UsageStatsCalculator.formatDuration(45L))
        assertEquals("3h", UsageStatsCalculator.formatDuration(180L))
        assertEquals("14h 30m", UsageStatsCalculator.formatDuration(870L))
    }

    @Test
    fun calculatesRankingAndFiltersByPeriod() {
        val ref = LocalDate.of(2026, 12, 11)
        val bookings = listOf(
            Prenotazione("1", "10/12/2026", "09:00", "12:00", "Alex", ""),       // 3h (Dec 2026)
            Prenotazione("2", "11/12/2026", "15:00", "00:00", "Sara", ""),       // 9h (Dec 2026)
            Prenotazione("3", "05/12/2026", "10:00", "11:30", "Sara", ""),       // 1.5h (Dec 2026)
            Prenotazione("4", "15/10/2026", "08:00", "18:00", "Alex", ""),       // 10h (Oct 2026)
            Prenotazione("5", "20/11/2025", "10:00", "14:00", "Marco", "")       // 4h (2025)
        )

        val month = UsageStatsCalculator.calculate(bookings, listOf("Alex", "Sara"), StatsPeriod.THIS_MONTH, ref)
        assertEquals(3, month.totalBookings)
        assertEquals(810L, month.totalMinutes) // 13.5h
        assertEquals("Sara", month.drivers[0].driverName)
        assertEquals(630L, month.drivers[0].totalMinutes)
        assertEquals(2, month.drivers[0].bookingCount)
        assertEquals("Alex", month.drivers[1].driverName)
        assertEquals(180L, month.drivers[1].totalMinutes)

        val year = UsageStatsCalculator.calculate(bookings, listOf("Alex", "Sara"), StatsPeriod.THIS_YEAR, ref)
        assertEquals(4, year.totalBookings)
        assertEquals("Alex", year.drivers[0].driverName) // 13h > 10.5h
        assertEquals(780L, year.drivers[0].totalMinutes)

        val all = UsageStatsCalculator.calculate(bookings, listOf("Alex", "Sara"), StatsPeriod.ALL_TIME, ref)
        assertEquals(5, all.totalBookings)
        assertEquals(3, all.drivers.size) // Alex, Sara, Marco
        assertEquals("Marco", all.drivers[2].driverName)
        assertEquals(240L, all.drivers[2].totalMinutes)
    }

    @Test
    fun profileKeyNormalizesAccentsAndSpaces() {
        assertEquals("alex", DriverProfileKey.fromName("  Alex  "))
        assertEquals("nicolo_rossi", DriverProfileKey.fromName("Nicolò Rossi"))
        assertEquals("driver", DriverProfileKey.fromName("   "))
    }
}
