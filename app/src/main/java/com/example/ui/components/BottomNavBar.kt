package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.vehicle.PropulsionType
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper

@Composable
fun BottomNavBar(
    propulsionType: PropulsionType,
    onSettingsClick: () -> Unit,
    onAddBookingClick: () -> Unit,
    onEnergyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val dockShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tokens.screenBackground.copy(alpha = 0.85f),
                        tokens.screenBackground
                    )
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Floating architectural pill dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (tokens.isDark) 18.dp else 12.dp,
                    shape = dockShape,
                    spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.65f else 0.14f)
                )
                .clip(dockShape)
                .background(tokens.bottomBarBg)
                .border(1.dp, tokens.surfaceBorder, dockShape)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.subtleSurface)
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        VibrationHelper.click(context)
                        onSettingsClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Settings",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Elevated rounded-square central action button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(18.dp),
                        spotColor = tokens.primaryAccent.copy(alpha = 0.55f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.primaryAccent)
                    .clickable {
                        VibrationHelper.click(context)
                        onAddBookingClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Booking",
                    tint = tokens.onPrimaryAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.subtleSurface)
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        VibrationHelper.click(context)
                        onEnergyClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (propulsionType == PropulsionType.BATTERY) {
                        Icons.Default.BatteryChargingFull
                    } else {
                        Icons.Default.LocalGasStation
                    },
                    contentDescription = "Fuel or Battery",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
