package com.example.ui.util

import com.example.data.Prenotazione
import com.example.ui.components.DriverLabelFormatter
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

enum class StatsPeriod {
    THIS_MONTH,
    THIS_YEAR,
    ALL_TIME
}

data class DriverUsageStat(
    val driverName: String,
    val totalMinutes: Long,
    val bookingCount: Int,
    val shareFraction: Float,
    val userIndex: Int
)

data class UsageStatsSummary(
    val totalMinutes: Long,
    val totalBookings: Int,
    val drivers: List<DriverUsageStat>
)

object UsageStatsCalculator {
    /**
     * Computes booking duration in minutes. Treats `00:00` end time (when start != 00:00)
     * as midnight at the end of the day (24:00 = 1440 min). Returns 0 for invalid ranges.
     */
    fun durationMinutes(startStr: String, endStr: String): Long {
        val start = AvailabilityHelper.parseTime(startStr) ?: return 0L
        val end = AvailabilityHelper.parseTime(endStr) ?: return 0L
        return if (end == LocalTime.MIDNIGHT && start != LocalTime.MIDNIGHT) {
            val startMin = start.hour * 60L + start.minute
            (24L * 60L - startMin).coerceAtLeast(0L)
        } else if (end.isAfter(start)) {
            Duration.between(start, end).toMinutes()
        } else {
            0L
        }
    }

    fun formatDuration(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val hours = safe / 60L
        val mins = safe % 60L
        return when {
            hours == 0L && mins == 0L -> "0h"
            hours == 0L -> "${mins}m"
            mins == 0L -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    fun calculate(
        bookings: List<Prenotazione>,
        allUsers: List<String>,
        period: StatsPeriod,
        referenceDate: LocalDate = LocalDate.now()
    ): UsageStatsSummary {
        val filtered = bookings.filter { booking ->
            val date = AvailabilityHelper.parseDate(booking.data) ?: return@filter false
            when (period) {
                StatsPeriod.THIS_MONTH -> date.year == referenceDate.year && date.month == referenceDate.month
                StatsPeriod.THIS_YEAR -> date.year == referenceDate.year
                StatsPeriod.ALL_TIME -> true
            }
        }

        // Seed accumulator with all configured users (deduplicated case-insensitively)
        val cleanedUsers = mutableListOf<String>()
        for (raw in allUsers) {
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty() && cleanedUsers.none { it.equals(trimmed, ignoreCase = true) }) {
                cleanedUsers.add(trimmed)
            }
        }
        val minutesByDriver = LinkedHashMap<String, Long>()
        val countByDriver = LinkedHashMap<String, Int>()
        val indexByDriver = LinkedHashMap<String, Int>()

        cleanedUsers.forEachIndexed { idx, name ->
            minutesByDriver[name] = 0L
            countByDriver[name] = 0
            indexByDriver[name] = idx
        }

        var nextExtraIndex = cleanedUsers.size
        for (booking in filtered) {
            val rawDriver = booking.conducente.trim()
            if (rawDriver.isEmpty()) continue

            val matchedIdx = DriverLabelFormatter.findUserIndex(rawDriver, cleanedUsers)
            val canonicalName = if (matchedIdx in cleanedUsers.indices) {
                cleanedUsers[matchedIdx]
            } else {
                // Match existing extra driver case-insensitively or add as new entry
                minutesByDriver.keys.firstOrNull { it.equals(rawDriver, ignoreCase = true) }
                    ?: rawDriver.also {
                        indexByDriver[it] = nextExtraIndex++
                    }
            }

            val mins = durationMinutes(booking.oraInizio, booking.oraFine)
            minutesByDriver[canonicalName] = (minutesByDriver[canonicalName] ?: 0L) + mins
            countByDriver[canonicalName] = (countByDriver[canonicalName] ?: 0) + 1
        }

        val totalMinutes = minutesByDriver.values.sum()
        val totalBookings = countByDriver.values.sum()

        val driverStats = minutesByDriver.keys.map { name ->
            val mins = minutesByDriver[name] ?: 0L
            val count = countByDriver[name] ?: 0
            val share = if (totalMinutes > 0L) {
                (mins.toFloat() / totalMinutes.toFloat()).coerceIn(0f, 1f)
            } else if (totalBookings > 0) {
                (count.toFloat() / totalBookings.toFloat()).coerceIn(0f, 1f)
            } else 0f

            DriverUsageStat(
                driverName = name,
                totalMinutes = mins,
                bookingCount = count,
                shareFraction = share,
                userIndex = indexByDriver[name] ?: 0
            )
        }.sortedWith(
            compareByDescending<DriverUsageStat> { it.totalMinutes }
                .thenByDescending { it.bookingCount }
                .thenBy { it.userIndex }
        )

        return UsageStatsSummary(
            totalMinutes = totalMinutes,
            totalBookings = totalBookings,
            drivers = driverStats
        )
    }
}
