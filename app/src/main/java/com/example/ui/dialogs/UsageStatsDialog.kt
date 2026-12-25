package com.example.ui.dialogs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DriverProfile
import com.example.data.DriverProfileKey
import com.example.data.Prenotazione
import com.example.ui.avatar.AnimalAvatarBadge
import com.example.ui.avatar.AnimalAvatars
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.DriverUsageStat
import com.example.ui.util.ProfilePhotoHelper
import com.example.ui.util.StatsPeriod
import com.example.ui.util.UsageStatsCalculator
import com.example.ui.util.VibrationHelper
import kotlin.math.roundToInt

@Composable
fun UsageStatsDialog(
    bookings: List<Prenotazione>,
    allUsers: List<String>,
    driverProfiles: List<DriverProfile>,
    currentDeviceUser: String?,
    localProfilePhotoUri: String?,
    localProfileAvatarId: String?,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val onAccent = if (tokens.isDark) Color.Black else Color.White

    var selectedPeriod by remember { mutableStateOf(StatsPeriod.ALL_TIME) }
    val chartProgress = remember { Animatable(0f) }

    LaunchedEffect(selectedPeriod) {
        chartProgress.snapTo(0f)
        chartProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    val summary = remember(bookings, allUsers, selectedPeriod) {
        UsageStatsCalculator.calculate(bookings, allUsers, selectedPeriod)
    }

    val profileByKey = remember(driverProfiles) {
        driverProfiles.associateBy { it.profileKey }
    }

    val chartColors = listOf(
        tokens.primaryAccent,
        Color(0xFF9333EA), // Vivid violet
        Color(0xFF10B981), // Emerald
        Color(0xFFF59E0B), // Amber
        Color(0xFFEC4899), // Rose
        Color(0xFF06B6D4)  // Cyan
    )

    fun colorForDriver(index: Int): Color = chartColors[index.coerceAtLeast(0) % chartColors.size]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, tokens.surfaceBorder),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.accentSoftBg)
                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.statsTitle,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Period selector segmented pill (Month / Year / All Time)
                val trackBg = if (tokens.isDark) Color(0xFF262626) else Color(0xFFE4E5EC)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(trackBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        StatsPeriod.THIS_MONTH to strings.statsPeriodMonth,
                        StatsPeriod.THIS_YEAR to strings.statsPeriodYear,
                        StatsPeriod.ALL_TIME to strings.statsPeriodAll
                    ).forEach { (period, label) ->
                        val isSelected = selectedPeriod == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) tokens.primaryAccent else Color.Transparent)
                                .clickable {
                                    VibrationHelper.click(context)
                                    selectedPeriod = period
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) onAccent else tokens.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // KPI Summary Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatKpiTile(
                            label = strings.statsTotalHours,
                            value = UsageStatsCalculator.formatDuration(summary.totalMinutes),
                            modifier = Modifier.weight(1f)
                        )
                        StatKpiTile(
                            label = strings.statsTotalBookings,
                            value = summary.totalBookings.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (summary.totalBookings == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.statsNoData,
                                fontSize = 14.sp,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Progressive clockwise animated Donut Ring Chart (0° -> 360°)
                        val progress = chartProgress.value

                        Box(
                            modifier = Modifier.size(172.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 22.dp.toPx()
                                val diameter = size.minDimension - strokeWidth
                                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                                val arcSize = Size(diameter, diameter)

                                // Background track circle
                                drawArc(
                                    color = tokens.timelineTrackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth)
                                )

                                val activeDrivers = summary.drivers.filter { it.shareFraction > 0f }
                                val gapDeg = if (activeDrivers.size > 1) 4.5f else 0f
                                val maxAnimatedDeg = 360f * progress
                                var consumedDeg = 0f

                                activeDrivers.forEach { stat ->
                                    val fullSliceDeg = stat.shareFraction * 360f
                                    val sliceRevealDeg = (maxAnimatedDeg - consumedDeg).coerceIn(0f, fullSliceDeg)
                                    val drawableSweep = (sliceRevealDeg - gapDeg).coerceAtLeast(0f)
                                    if (drawableSweep > 0.5f) {
                                        drawArc(
                                            color = colorForDriver(stat.userIndex),
                                            startAngle = -90f + consumedDeg + gapDeg / 2f,
                                            sweepAngle = drawableSweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                    consumedDeg += fullSliceDeg
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = UsageStatsCalculator.formatDuration((summary.totalMinutes * progress).toLong()),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = strings.statsBookingsCount(summary.totalBookings),
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Per-driver leaderboard with synced avatars/photos & animated bars
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            summary.drivers.forEachIndexed { rankIndex, stat ->
                                val accentColor = colorForDriver(stat.userIndex)
                                val profile = profileByKey[DriverProfileKey.fromName(stat.driverName)]
                                    ?: driverProfiles.firstOrNull { it.displayName.equals(stat.driverName, ignoreCase = true) }
                                val isCurrentDevice = !currentDeviceUser.isNullOrBlank() &&
                                    stat.driverName.equals(currentDeviceUser.trim(), ignoreCase = true)

                                DriverUsageRow(
                                    stat = stat,
                                    isLeader = rankIndex == 0 && stat.totalMinutes > 0L,
                                    accentColor = accentColor,
                                    syncedProfile = profile,
                                    localPhotoUri = if (isCurrentDevice) localProfilePhotoUri else null,
                                    localAvatarId = if (isCurrentDevice) localProfileAvatarId else null,
                                    animationProgress = progress,
                                    strings = strings
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun StatKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.statusCardBg)
            .border(1.dp, tokens.textSecondary.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = tokens.textSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tokens.textPrimary
        )
    }
}

@Composable
private fun DriverUsageRow(
    stat: DriverUsageStat,
    isLeader: Boolean,
    accentColor: Color,
    syncedProfile: DriverProfile?,
    localPhotoUri: String?,
    localAvatarId: String?,
    animationProgress: Float,
    strings: AppStrings
) {
    val tokens = LocalThemeTokens.current
    val animatedBar = (stat.shareFraction * animationProgress).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.statusCardBg)
            .border(
                width = if (isLeader) 1.5.dp else 1.dp,
                color = if (isLeader) accentColor.copy(alpha = 0.65f) else tokens.textSecondary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Driver Avatar (priority: local gallery photo if self -> synced gallery photo -> synced/local animal avatar -> initials)
            Box(contentAlignment = Alignment.BottomEnd) {
                DriverAvatarCircle(
                    driverName = stat.driverName,
                    accentColor = accentColor,
                    localPhotoUri = localPhotoUri,
                    syncedPhotoBase64 = syncedProfile?.photoBase64,
                    avatarId = localAvatarId ?: syncedProfile?.avatarId
                )
                if (isLeader) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B))
                            .border(1.5.dp, tokens.cardBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Top Driver",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stat.driverName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = UsageStatsCalculator.formatDuration(stat.totalMinutes),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.statsBookingsCount(stat.bookingCount),
                        fontSize = 12.sp,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "${(stat.shareFraction * 100f).roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated horizontal progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.timelineTrackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedBar.coerceIn(0f, 1f))
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
            )
        }
    }
}

@Composable
private fun DriverAvatarCircle(
    driverName: String,
    accentColor: Color,
    localPhotoUri: String?,
    syncedPhotoBase64: String?,
    avatarId: String?
) {
    val size = 44.dp
    val localBmp = remember(localPhotoUri) {
        if (!localPhotoUri.isNullOrBlank()) ProfilePhotoHelper.loadThumbnail(localPhotoUri, maxDim = 128) else null
    }
    val syncedBmp = remember(syncedPhotoBase64, localBmp) {
        if (localBmp == null && !syncedPhotoBase64.isNullOrBlank()) {
            ProfilePhotoHelper.decodeBase64Thumbnail(syncedPhotoBase64)
        } else null
    }
    val displayBmp = localBmp ?: syncedBmp
    val animalAvatar = remember(avatarId) { AnimalAvatars.findById(avatarId) }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f))
            .border(1.5.dp, accentColor.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            displayBmp != null -> {
                Image(
                    bitmap = displayBmp,
                    contentDescription = driverName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size)
                )
            }
            animalAvatar != null -> {
                AnimalAvatarBadge(avatar = animalAvatar, size = size)
            }
            else -> {
                val initial = driverName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                Text(
                    text = initial,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}
