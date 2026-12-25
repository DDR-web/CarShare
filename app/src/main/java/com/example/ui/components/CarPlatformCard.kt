package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    val level = energyLevel ?: 0

    // The car pops out of the card: the card starts at the pedestal level
    val carHeight = CarPlatformCarHeight
    val cardTopOffset = CarPlatformCardTopOffset

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = cardTopOffset),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
            ) {
                // Room for the lower part of the car render
                Spacer(modifier = Modifier.height(CarPlatformBottomClearance))

                // Two-column Telemetry Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Fuel / Battery
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                VibrationHelper.click(context)
                                onEnergyClick()
                            }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            val label = if (propulsionType == PropulsionType.BATTERY) strings.battery else strings.fuel
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (energyLevel != null) "$level%" else "--%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                        }

                        val pillColor = when {
                            energyLevel == null -> tokens.textSecondary
                            level > 50 -> tokens.statusGreen
                            level > 20 -> Color(0xFFF59E0B)
                            else -> tokens.statusRed
                        }

                        // Raised icon tile
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .shadow(2.dp, RoundedCornerShape(10.dp), spotColor = Color.Black.copy(alpha = 0.1f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.textSecondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (propulsionType == PropulsionType.BATTERY) {
                                    Icons.Default.BatteryChargingFull
                                } else {
                                    Icons.Default.LocalGasStation
                                },
                                contentDescription = null,
                                tint = pillColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Vertical separator between fuel and location
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .width(1.dp)
                            .height(48.dp)
                            .background(tokens.textSecondary.copy(alpha = 0.25f))
                    )

                    // Right Column: Current Location
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = onLocationClick != null) {
                                VibrationHelper.click(context)
                                onLocationClick?.invoke()
                            }
                            .padding(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.currentLocation,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Location Pin",
                                tint = Color(0xFF7C3AED), // Purple pin as in the mockup
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = locationText.ifBlank { strings.defaultLocation },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3D Car Render on Pedestal, overlapping the top edge of the card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(carHeight)
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center
        ) {
            // Soft elliptical ground shadow that fades to nothing (no hard edges)
            val shadowColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.12f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(40.dp)
                    .align(Alignment.BottomCenter)
                    .drawBehind {
                        val r = size.width / 2f
                        scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to shadowColor,
                                        0.6f to shadowColor.copy(alpha = shadowColor.alpha * 0.4f),
                                        1f to Color.Transparent
                                    ),
                                    center = center,
                                    radius = r
                                ),
                                radius = r,
                                center = center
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
