package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.sharedSchedule,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                if (onStatsClick != null) {
                    val pillShape = RoundedCornerShape(50)
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(tokens.primaryAccent.copy(alpha = 0.12f))
                            .border(1.dp, tokens.primaryAccent.copy(alpha = 0.35f), pillShape)
                            .clickable {
                                VibrationHelper.click(context)
                                onStatsClick()
                            }
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = strings.statsButton,
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.statsButton,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.primaryAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            WeekStripView(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected,
                locale = java.util.Locale.forLanguageTag(strings.languageCode)
            )

            Spacer(modifier = Modifier.height(4.dp))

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
