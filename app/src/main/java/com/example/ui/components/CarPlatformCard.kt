package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.vehicle.PropulsionType
import com.example.data.vehicle.VehicleModel
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper

val CarPlatformCarHeight = 150.dp
val CarPlatformCardTopOffset = 66.dp
val CarPlatformBottomClearance = CarPlatformCarHeight - CarPlatformCardTopOffset + 6.dp

@Composable
fun CarPlatformCard(
    vehicle: VehicleModel,
    propulsionType: PropulsionType,
    energyLevel: Int?,
    locationText: String,
    strings: AppStrings,
    onEnergyClick: () -> Unit,
    onLocationClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val level = (energyLevel ?: 0).coerceIn(0, 100)
    val energyColor = when {
        energyLevel == null -> tokens.textSecondary
        level > 50 -> tokens.statusGreen
        level > 20 -> Color(0xFFF59E0B)
        else -> tokens.statusRed
    }

    val cardShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp)
    ) {
        // Architectural Telemetry Surface Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CarPlatformCardTopOffset)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tokens.cardBackground,
                            if (tokens.isDark) tokens.subtleSurface else tokens.cardBackground
                        )
                    )
                )
                .border(1.dp, tokens.surfaceBorder, cardShape)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
            ) {
                Spacer(modifier = Modifier.height(CarPlatformBottomClearance))

                // Subtle vehicle model eyebrow badge centered under the pedestal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = vehicle.name.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = tokens.textSecondary.copy(alpha = 0.85f)
                    )
                }

                // Dual Telemetry Sub-Tiles (symmetric equal height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Tile: Fuel / Battery with segmented micro-bar
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.subtleSurface)
                            .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                VibrationHelper.click(context)
                                onEnergyClick()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val label = if (propulsionType == PropulsionType.BATTERY) strings.battery else strings.fuel
                            Text(
                                text = label.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(energyColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (propulsionType == PropulsionType.BATTERY) {
                                        Icons.Default.BatteryChargingFull
                                    } else {
                                        Icons.Default.LocalGasStation
                                    },
                                    contentDescription = null,
                                    tint = energyColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (energyLevel != null) "$level%" else "--%",
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                                color = tokens.textPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 8-segment precision dashboard fuel/battery bar
                        val activeSegments = if (energyLevel == null) 0 else ((level + 6) / 12.5).toInt().coerceIn(if (level > 0) 1 else 0, 8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (i in 0 until 8) {
                                val lit = i < activeSegments
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (lit) energyColor else tokens.textSecondary.copy(alpha = 0.18f)
                                        )
                                )
                            }
                        }
                    }

                    // Right Tile: Live Location & Parking Finder trigger
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.subtleSurface)
                            .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(16.dp))
                            .clickable(enabled = onLocationClick != null) {
                                VibrationHelper.click(context)
                                onLocationClick?.invoke()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.currentLocation.removeSuffix(":").uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.accentSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Location Pin",
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = locationText.ifBlank { strings.defaultLocation },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 2,
                            lineHeight = 18.sp,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.parkingTitle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.primaryAccent
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hero Vehicle Stage with radial accent spotlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CarPlatformCarHeight)
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center
        ) {
            val spotColor = tokens.heroSpotColor
            val shadowColor = Color.Black.copy(alpha = if (tokens.isDark) 0.55f else 0.14f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
                    .drawBehind {
                        val r = size.width / 2f
                        scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to spotColor,
                                        0.65f to spotColor.copy(alpha = spotColor.alpha * 0.35f),
                                        1f to Color.Transparent
                                    ),
                                    center = center,
                                    radius = r
                                ),
                                radius = r,
                                center = center
                            )
                        }
                        scale(scaleX = 0.85f, scaleY = 0.25f, pivot = center.copy(y = size.height * 0.8f)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to shadowColor,
                                        1f to Color.Transparent
                                    ),
                                    center = center.copy(y = size.height * 0.8f),
                                    radius = r * 0.85f
                                ),
                                radius = r * 0.85f,
                                center = center.copy(y = size.height * 0.8f)
                            )
                        }
                    }
            )

            Image(
                painter = painterResource(id = vehicle.imageRes),
                contentDescription = vehicle.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight()
                    .padding(bottom = 6.dp)
            )
        }
    }
}
