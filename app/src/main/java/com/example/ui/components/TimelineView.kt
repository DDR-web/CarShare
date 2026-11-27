package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Prenotazione
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.AvailabilityHelper
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

val TimelineEmptyStateHeight = 114.dp

object TimelineUtils {
    fun timeToFraction(time: LocalTime, startHour: Int = 8, endHour: Int = 20): Float {
        val totalMinutes = (endHour - startHour) * 60f
        val currentMinutes = (time.hour - startHour) * 60f + time.minute
        val rawFraction = currentMinutes / totalMinutes
        return rawFraction.coerceIn(0f, 1f)
    }

    fun formatTimeRange(start: String, end: String): String {
        return "$start - $end"
    }
}

object DriverLabelFormatter {
    fun findUserIndex(conducente: String, allUsers: List<String>): Int {
        val trimmed = conducente.trim()
        if (trimmed.isEmpty()) return -1
        val exact = allUsers.indexOfFirst { it.isNotBlank() && trimmed.equals(it.trim(), ignoreCase = true) }
        if (exact != -1) return exact
        return allUsers.indexOfFirst { it.isNotBlank() && trimmed.contains(it.trim(), ignoreCase = true) }
    }

    fun format(conducente: String, user1Name: String, user2Name: String, fallbackU1: String, fallbackU2: String): String {
        val trimmed = conducente.trim()
        val u1 = user1Name.trim()
        val u2 = user2Name.trim()
        return when {
            u1.isNotEmpty() && trimmed.equals(u1, ignoreCase = true) -> user1Name
            u2.isNotEmpty() && trimmed.equals(u2, ignoreCase = true) -> user2Name
            u1.isNotEmpty() && trimmed.contains(u1, ignoreCase = true) -> user1Name
            u2.isNotEmpty() && trimmed.contains(u2, ignoreCase = true) -> user2Name
            trimmed.isNotBlank() -> trimmed
            else -> fallbackU1
        }
    }
}

@Composable
fun TimelineView(
    selectedDate: LocalDate,
    bookings: List<Prenotazione>,
    user1Name: String,
    user2Name: String,
    allUsers: List<String> = listOf(user1Name, user2Name),
    strings: AppStrings,
    onBookingClick: (Prenotazione) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    val isToday = selectedDate == LocalDate.now()

    LaunchedEffect(isToday) {
        if (isToday) {
            while (true) {
                nowTime = LocalTime.now()
                delay(30_000L)
            }
        }
    }

    // Filter bookings for the selected date and sort chronologically by parsed start time
    val dayBookings = bookings.filter {
        val parsed = AvailabilityHelper.parseDate(it.data)
        parsed == selectedDate
    }.sortedWith(compareBy<Prenotazione> { AvailabilityHelper.parseTime(it.oraInizio) ?: LocalTime.MAX }.thenBy { it.oraInizio })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        // Horizontal time axis across all days
        val nowFraction = TimelineUtils.timeToFraction(nowTime, 8, 20)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            // Time axis labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("08:00", fontSize = 10.sp, color = tokens.textSecondary.copy(alpha = 0.7f))
                Text("12:00", fontSize = 10.sp, color = tokens.textSecondary.copy(alpha = 0.7f))
                Text("16:00", fontSize = 10.sp, color = tokens.textSecondary.copy(alpha = 0.7f))
                Text("20:00", fontSize = 10.sp, color = tokens.textSecondary.copy(alpha = 0.7f))
            }

            // Axis track with vertical dashed line indicator when isToday
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Horizontal track
                    drawLine(
                        color = tokens.timelineTrackColor,
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 2f
                    )
                    // Vertical dashed line for Now
                    if (isToday) {
                        val x = size.width * nowFraction
                        drawLine(
                            color = tokens.timelineNowMarker,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    }
                }
            }
        }

        if (dayBookings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TimelineEmptyStateHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noBookings,
                    fontSize = 14.sp,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // Booking pills list with user-specific color styling
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .defaultMinSize(minHeight = TimelineEmptyStateHeight),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dayBookings.forEach { booking ->
                    val userIndex = DriverLabelFormatter.findUserIndex(booking.conducente, allUsers)
                    val isUser1 = userIndex == 0 || (userIndex == -1 && user1Name.isNotBlank() && booking.conducente.contains(user1Name, ignoreCase = true))
                    val isUser2 = userIndex == 1 || (userIndex == -1 && user2Name.isNotBlank() && booking.conducente.contains(user2Name, ignoreCase = true))
                    val pillBg = when {
                        isUser1 -> tokens.user1PillBg
                        isUser2 -> tokens.user2PillBg
                        userIndex == 2 -> Color(0xFFF3E8FF)
                        userIndex == 3 -> Color(0xFFFEF3C7)
                        else -> tokens.user1PillBg.copy(alpha = 0.6f)
                    }
                    val pillTextColor = when {
                        isUser1 -> tokens.user1PillText
                        isUser2 -> tokens.user2PillText
                        userIndex == 2 -> Color(0xFF7E22CE)
                        userIndex == 3 -> Color(0xFFB45309)
                        else -> tokens.textPrimary
                    }
                    val userPrefix = DriverLabelFormatter.format(
                        conducente = booking.conducente,
                        user1Name = user1Name,
                        user2Name = user2Name,
                        fallbackU1 = strings.user1,
                        fallbackU2 = strings.user2
                    )

                    val start = AvailabilityHelper.parseTime(booking.oraInizio)
                    val end = AvailabilityHelper.parseTime(booking.oraFine)
                    val isBookingActiveNow = isToday && start != null && end != null &&
                        AvailabilityHelper.isWithinBookingRange(nowTime, start, end)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillBg)
                            .clickable {
                                VibrationHelper.click(context)
                                onBookingClick(booking)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$userPrefix • ${booking.oraInizio} - ${booking.oraFine}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillTextColor
                                )

                                if (isBookingActiveNow) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tokens.statusRed)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = strings.activeNow,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            if (booking.note.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = booking.note,
                                    fontSize = 12.sp,
                                    color = pillTextColor.copy(alpha = 0.8f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
