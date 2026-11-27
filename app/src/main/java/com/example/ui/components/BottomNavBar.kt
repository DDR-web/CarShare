package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Floating pill dock
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(32.dp),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                ),
            shape = RoundedCornerShape(32.dp),
            color = tokens.bottomBarBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings icon button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            VibrationHelper.click(context)
                            onSettingsClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = tokens.bottomBarIcon,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Placeholder space for center button
                Box(modifier = Modifier.size(56.dp))

                // Fuel / Battery icon button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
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
                        tint = tokens.bottomBarIcon,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Center Floating Action Button with +
        FloatingActionButton(
            onClick = {
                VibrationHelper.click(context)
                onAddBookingClick()
            },
            shape = CircleShape,
            containerColor = tokens.primaryAccent,
            contentColor = if (tokens.isDark) Color.Black else Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Booking",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
