package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Prenotazione
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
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
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current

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
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Text(
                text = strings.sharedSchedule,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            WeekStripView(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected,
                locale = java.util.Locale.forLanguageTag(strings.languageCode)
            )

            Spacer(modifier = Modifier.height(6.dp))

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
