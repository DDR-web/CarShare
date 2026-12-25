package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

val TimelineEmptyStateHeight = 102.dp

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

    val dayBookings = remember(bookings, selectedDate) {
        bookings.filter {
            AvailabilityHelper.parseDate(it.data) == selectedDate
        }.sortedWith(
            compareBy<Prenotazione> { AvailabilityHelper.parseTime(it.oraInizio) ?: LocalTime.MAX }
                .thenBy { it.oraInizio }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
    ) {
        val nowFraction = TimelineUtils.timeToFraction(nowTime, 8, 20)

        // Precision Horizontal Timeline Bar with Booking Blocks overlaid!
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("08:00", "12:00", "16:00", "20:00").forEach { tick ->
                    Text(
                        text = tick,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textSecondary.copy(alpha = 0.78f),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackY = size.height * 0.5f
                    // Rounded base track
                    drawLine(
                        color = tokens.timelineTrackColor,
                        start = Offset(0f, trackY),
                        end = Offset(size.width, trackY),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Render colored reservation spans directly on the axis bar
                    dayBookings.forEach { booking ->
                        val start = AvailabilityHelper.parseTime(booking.oraInizio) ?: return@forEach
                        val end = AvailabilityHelper.parseTime(booking.oraFine) ?: return@forEach
                        val startF = TimelineUtils.timeToFraction(start, 8, 20)
                        val endF = if (end == LocalTime.MIDNIGHT && start != LocalTime.MIDNIGHT) 1f
                        else TimelineUtils.timeToFraction(end, 8, 20)
                        val userIdx = DriverLabelFormatter.findUserIndex(booking.conducente, allUsers)
                        val segColor = when (userIdx) {
                            0 -> tokens.user1PillText
                            1 -> tokens.user2PillText
                            2 -> Color(0xFF7E22CE)
                            3 -> Color(0xFFB45309)
                            else -> tokens.primaryAccent
                        }
                        if (endF > startF) {
                            drawLine(
                                color = segColor.copy(alpha = 0.85f),
                                start = Offset(size.width * startF, trackY),
                                end = Offset(size.width * endF, trackY),
                                strokeWidth = 6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Crisp glowing NOW marker
                    if (isToday) {
                        val x = size.width * nowFraction
                        drawLine(
                            color = tokens.timelineNowMarker,
                            start = Offset(x, 1.dp.toPx()),
                            end = Offset(x, size.height - 1.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = tokens.timelineNowMarker,
                            radius = 4.5.dp.toPx(),
                            center = Offset(x, trackY)
                        )
                        drawCircle(
                            color = tokens.cardBackground,
                            radius = 2.dp.toPx(),
                            center = Offset(x, trackY)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (dayBookings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TimelineEmptyStateHeight)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.subtleSurface.copy(alpha = 0.55f))
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = tokens.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.noBookings,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .defaultMinSize(minHeight = TimelineEmptyStateHeight),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayBookings.forEach { booking ->
                    val userIndex = DriverLabelFormatter.findUserIndex(booking.conducente, allUsers)
                    val isUser1 = userIndex == 0 || (userIndex == -1 && user1Name.isNotBlank() && booking.conducente.contains(user1Name, ignoreCase = true))
                    val isUser2 = userIndex == 1 || (userIndex == -1 && user2Name.isNotBlank() && booking.conducente.contains(user2Name, ignoreCase = true))
                    val accentColor = when {
                        isUser1 -> tokens.user1PillText
                        isUser2 -> tokens.user2PillText
                        userIndex == 2 -> Color(0xFF7E22CE)
                        userIndex == 3 -> Color(0xFFB45309)
                        else -> tokens.primaryAccent
                    }
                    val pillBg = when {
                        isUser1 -> tokens.user1PillBg
                        isUser2 -> tokens.user2PillBg
                        userIndex == 2 -> Color(0xFFF3E8FF)
                        userIndex == 3 -> Color(0xFFFEF3C7)
                        else -> tokens.subtleSurface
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(pillBg)
                            .border(
                                width = 1.dp,
                                color = if (isBookingActiveNow) tokens.statusRed.copy(alpha = 0.6f)
                                else accentColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                VibrationHelper.click(context)
                                onBookingClick(booking)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left accent driver initial badge
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userPrefix.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = userPrefix,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isBookingActiveNow) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tokens.statusRed)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = strings.activeNow,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            if (booking.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = booking.note,
                                    fontSize = 12.sp,
                                    color = accentColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.cardBackground.copy(alpha = if (tokens.isDark) 0.45f else 0.75f))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${booking.oraInizio}–${booking.oraFine}",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
