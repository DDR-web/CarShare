package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Prenotazione
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.AvailabilityHelper
import com.example.ui.util.VibrationHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class BookingValidationError {
    INVALID_DATE,
    INVALID_TIME_RANGE,
    OVERLAPPING_BOOKING
}

object BookingValidator {
    fun validate(dateStr: String, startTime: String, endTime: String): BookingValidationError? {
        if (AvailabilityHelper.parseDate(dateStr) == null) {
            return BookingValidationError.INVALID_DATE
        }
        val start = AvailabilityHelper.parseTime(startTime) ?: return BookingValidationError.INVALID_TIME_RANGE
        val end = AvailabilityHelper.parseTime(endTime) ?: return BookingValidationError.INVALID_TIME_RANGE
        val isMidnightEnd = end == java.time.LocalTime.MIDNIGHT && start != java.time.LocalTime.MIDNIGHT
        if (!isMidnightEnd && !end.isAfter(start)) {
            return BookingValidationError.INVALID_TIME_RANGE
        }
        return null
    }

    fun validate(
        dateStr: String,
        startTime: String,
        endTime: String,
        existingBookings: List<Prenotazione>,
        excludeBookingId: String? = null
    ): BookingValidationError? {
        validate(dateStr, startTime, endTime)?.let { return it }

        val targetDate = AvailabilityHelper.parseDate(dateStr) ?: return BookingValidationError.INVALID_DATE
        val start = AvailabilityHelper.parseTime(startTime) ?: return BookingValidationError.INVALID_TIME_RANGE
        val end = AvailabilityHelper.parseTime(endTime) ?: return BookingValidationError.INVALID_TIME_RANGE
        val startMin = start.hour * 60 + start.minute
        val endMin = endMinuteOfDay(start, end)

        val overlaps = existingBookings.any { existing ->
            if (excludeBookingId != null && existing.id == excludeBookingId) return@any false
            val existingDate = AvailabilityHelper.parseDate(existing.data) ?: return@any false
            if (existingDate != targetDate) return@any false
            val eStart = AvailabilityHelper.parseTime(existing.oraInizio) ?: return@any false
            val eEnd = AvailabilityHelper.parseTime(existing.oraFine) ?: return@any false
            intervalsOverlap(
                startA = startMin,
                endA = endMin,
                startB = eStart.hour * 60 + eStart.minute,
                endB = endMinuteOfDay(eStart, eEnd)
            )
        }
        return if (overlaps) BookingValidationError.OVERLAPPING_BOOKING else null
    }

    fun intervalsOverlap(startA: Int, endA: Int, startB: Int, endB: Int): Boolean =
        startA < endB && startB < endA

    private fun endMinuteOfDay(start: java.time.LocalTime, end: java.time.LocalTime): Int =
        if (end == java.time.LocalTime.MIDNIGHT && start != java.time.LocalTime.MIDNIGHT) {
            24 * 60
        } else {
            end.hour * 60 + end.minute
        }
}

object BookingOwnership {
    fun canModify(booking: Prenotazione, currentUser: String?, currentUid: String? = null): Boolean {
        val normalizedUid = currentUid?.trim().orEmpty()
        val bookingOwnerUid = booking.createdByUid.trim()
        if (normalizedUid.isNotEmpty() && bookingOwnerUid.isNotEmpty()) {
            return bookingOwnerUid == normalizedUid
        }
        val normalizedUser = currentUser?.trim().orEmpty()
        val normalizedOwner = booking.conducente.trim()
        if (normalizedUser.isEmpty() || normalizedOwner.isEmpty()) return false
        return normalizedOwner.equals(normalizedUser, ignoreCase = true)
    }
}

@Composable
fun AddBookingDialog(
    initialDate: LocalDate,
    existingBooking: Prenotazione? = null,
    existingBookings: List<Prenotazione> = emptyList(),
    user1Name: String,
    user2Name: String,
    allUsers: List<String> = listOf(user1Name, user2Name),
    currentDeviceUser: String? = null,
    currentUid: String? = null,
    strings: AppStrings,
    onSave: (data: String, oraInizio: String, oraFine: String, conducente: String, note: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val resolvedCurrentUser = currentDeviceUser?.takeIf { it.isNotBlank() } ?: allUsers.firstOrNull() ?: user1Name
    val isReadOnly = existingBooking != null && !BookingOwnership.canModify(existingBooking, resolvedCurrentUser, currentUid)

    var dateStr by remember(existingBooking?.id, initialDate) {
        mutableStateOf(existingBooking?.data ?: initialDate.format(dateFormatter))
    }
    var startTime by remember(existingBooking?.id) {
        mutableStateOf(existingBooking?.oraInizio ?: "09:00")
    }
    var endTime by remember(existingBooking?.id) {
        mutableStateOf(existingBooking?.oraFine ?: "13:00")
    }
    val defaultDriver = existingBooking?.conducente ?: (currentDeviceUser?.takeIf { cur -> allUsers.any { it.trim().equals(cur.trim(), ignoreCase = true) } } ?: allUsers.firstOrNull() ?: user1Name)
    var driver by remember(existingBooking?.id) {
        mutableStateOf(defaultDriver)
    }
    var notes by remember(existingBooking?.id) {
        mutableStateOf(existingBooking?.note ?: "")
    }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<BookingValidationError?>(null) }
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(tokens.cardBackground)
                .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isReadOnly -> strings.bookingDetails
                            existingBooking != null -> strings.editBooking
                            else -> strings.newBooking
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )

                    if (existingBooking != null && onDelete != null && !isReadOnly) {
                        IconButton(onClick = {
                            VibrationHelper.click(context)
                            onDelete()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = strings.delete,
                                tint = tokens.statusRed
                            )
                        }
                    }
                }

                if (isReadOnly) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.primaryAccent.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = strings.bookingReadOnlyHint(existingBooking.conducente),
                            fontSize = 12.sp,
                            color = tokens.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Date input
                OutlinedTextField(
                    value = dateStr,
                    onValueChange = {
                        if (!isReadOnly) {
                            dateStr = it
                            if (validationError == BookingValidationError.INVALID_DATE) {
                                validationError = null
                            }
                        }
                    },
                    readOnly = isReadOnly,
                    enabled = !isReadOnly,
                    label = { Text(strings.date) },
                    isError = validationError == BookingValidationError.INVALID_DATE,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                if (validationError == BookingValidationError.INVALID_DATE) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.invalidDateError,
                        fontSize = 12.sp,
                        color = tokens.statusRed
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Time row with classic clock dial pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.subtleSurface)
                            .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isReadOnly) {
                                VibrationHelper.click(context)
                                showStartTimePicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column {
                            Text(strings.startTime.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = tokens.textSecondary)
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.primaryAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(startTime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = tokens.textPrimary)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.subtleSurface)
                            .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isReadOnly) {
                                VibrationHelper.click(context)
                                showEndTimePicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column {
                            Text(strings.endTime.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = tokens.textSecondary)
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.primaryAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(endTime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = tokens.textPrimary)
                            }
                        }
                    }
                }

                if (validationError == BookingValidationError.INVALID_TIME_RANGE) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.invalidTimeRangeError,
                        fontSize = 12.sp,
                        color = tokens.statusRed
                    )
                }

                if (validationError == BookingValidationError.OVERLAPPING_BOOKING) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.overlappingBookingError,
                        fontSize = 12.sp,
                        color = tokens.statusRed
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Driver selector
                Text(
                    text = strings.driver,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (allUsers.size <= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        allUsers.forEach { u ->
                            val isSelected = driver.trim().equals(u.trim(), ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) tokens.primaryAccent.copy(alpha = 0.15f) else tokens.cardBackground)
                                    .border(1.dp, if (isSelected) tokens.primaryAccent else tokens.timelineTrackColor, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isReadOnly && existingBooking == null) {
                                        VibrationHelper.click(context)
                                        driver = u
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = u,
                                    color = if (isSelected) tokens.primaryAccent else tokens.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allUsers.forEach { u ->
                            val isSelected = driver.trim().equals(u.trim(), ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) tokens.primaryAccent.copy(alpha = 0.15f) else tokens.cardBackground)
                                    .border(1.dp, if (isSelected) tokens.primaryAccent else tokens.timelineTrackColor, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isReadOnly && existingBooking == null) {
                                        VibrationHelper.click(context)
                                        driver = u
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = u,
                                    color = if (isSelected) tokens.primaryAccent else tokens.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Notes input
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (!isReadOnly) notes = it },
                    readOnly = isReadOnly,
                    enabled = !isReadOnly,
                    label = { Text(strings.notes) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isReadOnly) {
                        Button(
                            onClick = {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.primaryAccent,
                                contentColor = tokens.onPrimaryAccent
                            )
                        ) {
                            Text(text = strings.close, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = strings.cancel, color = tokens.textSecondary)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = {
                                val error = BookingValidator.validate(
                                    dateStr = dateStr,
                                    startTime = startTime,
                                    endTime = endTime,
                                    existingBookings = existingBookings,
                                    excludeBookingId = existingBooking?.id
                                )
                                if (error != null) {
                                    validationError = error
                                    VibrationHelper.tick(context)
                                } else {
                                    validationError = null
                                    VibrationHelper.confirm(context)
                                    onSave(dateStr.trim(), startTime.trim(), endTime.trim(), driver, notes.trim())
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.primaryAccent,
                                contentColor = tokens.onPrimaryAccent
                            )
                        ) {
                            Text(text = strings.save, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showStartTimePicker) {
        RadialTimePickerDialog(
            initialTime = startTime,
            cancelText = strings.cancel,
            onTimeSelected = {
                startTime = it
                if (validationError == BookingValidationError.INVALID_TIME_RANGE) validationError = null
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false }
        )
    }

    if (showEndTimePicker) {
        RadialTimePickerDialog(
            initialTime = endTime,
            cancelText = strings.cancel,
            onTimeSelected = {
                endTime = it
                if (validationError == BookingValidationError.INVALID_TIME_RANGE) validationError = null
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadialTimePickerDialog(
    initialTime: String,
    cancelText: String,
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHour = initialTime.substringBefore(":").toIntOrNull() ?: 9
    val initialMinute = initialTime.substringAfter(":").toIntOrNull() ?: 0
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    val context = LocalContext.current
    var lastHour by remember { mutableIntStateOf(timePickerState.hour) }
    var lastMinute by remember { mutableIntStateOf(timePickerState.minute) }

    LaunchedEffect(timePickerState.hour, timePickerState.minute) {
        if (timePickerState.hour != lastHour || timePickerState.minute != lastMinute) {
            lastHour = timePickerState.hour
            lastMinute = timePickerState.minute
            VibrationHelper.tick(context)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = LocalThemeTokens.current.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = timePickerState)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(cancelText, color = LocalThemeTokens.current.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            VibrationHelper.click(context)
                            val formatted = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
                            onTimeSelected(formatted)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LocalThemeTokens.current.primaryAccent)
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }
}
