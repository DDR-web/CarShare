package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Prenotazione
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import java.time.LocalDate

@Composable
fun SharedScheduleCard(
    selectedDate: LocalDate,
    bookings: List<Prenotazione>,
    user1Name: String,
    user2Name: String,
    allUsers: List<String> = listOf(user1Name, user2Name),
    strings: AppStrings,
    onDateSelected: (LocalDate) -> Unit,
    onBookingClick: (Prenotazione) -> Unit,
    modifier: Modifier = Modifier,
    onStatsClick: (() -> Unit)? = null
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(24.dp)
    val selectedDayCount = bookings.count {
        com.example.ui.util.AvailabilityHelper.parseDate(it.data) == selectedDate
    }
    val subtitleEyebrow = when (selectedDayCount) {
        0 -> if (strings.languageCode == "it") "NESSUN IMPEGNO" else "FREE DAY"
        1 -> if (strings.languageCode == "it") "1 PRENOTAZIONE" else "1 BOOKING"
        else -> if (strings.languageCode == "it") "$selectedDayCount PRENOTAZIONI" else "$selectedDayCount BOOKINGS"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .clip(cardShape)
            .background(tokens.cardBackground)
            .border(1.dp, tokens.surfaceBorder, cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = subtitleEyebrow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = if (selectedDayCount > 0) tokens.primaryAccent else tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = strings.sharedSchedule,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        color = tokens.textPrimary
                    )
                }

                if (onStatsClick != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentSoftBg)
                            .border(1.dp, tokens.primaryAccent.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .clickable {
                                VibrationHelper.click(context)
                                onStatsClick()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = strings.statsButton,
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.statsButton,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.primaryAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            WeekStripView(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected,
                locale = java.util.Locale.forLanguageTag(strings.languageCode)
            )

            Spacer(modifier = Modifier.height(2.dp))

            TimelineView(
                selectedDate = selectedDate,
                bookings = bookings,
                user1Name = user1Name,
                user2Name = user2Name,
                allUsers = allUsers,
                strings = strings,
                onBookingClick = onBookingClick
            )
        }
    }
}
