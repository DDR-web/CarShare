package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.vehicle.PropulsionType
import com.example.ui.components.animation.AnalogFuelGauge
import com.example.ui.components.animation.BatteryAnimation
import com.example.ui.components.animation.DashboardFuelGauge
import com.example.ui.components.animation.JerrycanAnimation
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.math.roundToInt

enum class AnimationDirection {
    INCREASE,
    DECREASE,
    SAME;

    companion object {
        fun fromLevels(oldLevel: Int, newLevel: Int): AnimationDirection = when {
            newLevel > oldLevel -> INCREASE
            newLevel < oldLevel -> DECREASE
            else -> SAME
        }
    }
}

@Composable
fun FuelBatteryDialog(
    initialLevel: Int,
    propulsionType: PropulsionType,
    strings: AppStrings,
    onSave: (Int, onFinished: (Boolean) -> Unit) -> Unit,
    onDismiss: (savedSuccessfully: Boolean) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    var currentLevel by remember { mutableIntStateOf(initialLevel.coerceIn(0, 100)) }
    var isSaving by remember { mutableStateOf(false) }
    var saveDirection by remember { mutableStateOf(AnimationDirection.SAME) }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss(false) }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val title = if (propulsionType == PropulsionType.BATTERY) strings.battery else strings.fuel
                Text(
                    text = "${strings.adjustLevel}: $title",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isSaving) {
                    // Show Saving Animation
                    if (propulsionType == PropulsionType.BATTERY) {
                        BatteryAnimation(
                            initialLevel = initialLevel,
                            targetLevel = currentLevel,
                            direction = saveDirection
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$currentLevel%",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    } else {
                        AnalogFuelGauge(
                            level = currentLevel,
                            onLevelChange = {}
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.saving,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textSecondary
                    )

                    // Execute asynchronous save and keep animation visible for at least 1600ms
                    LaunchedEffect(Unit) {
                        val startTime = System.currentTimeMillis()
                        var saveSuccess = false
                        suspendCancellableCoroutine<Boolean> { cont ->
                            onSave(currentLevel) { success ->
                                saveSuccess = success
                                if (cont.isActive) cont.resumeWith(Result.success(success))
                            }
                        }
                        val elapsed = System.currentTimeMillis() - startTime
                        val remaining = (1600 - elapsed).coerceAtLeast(0)
                        if (remaining > 0) {
                            delay(remaining)
                        }
                        if (saveSuccess) {
                            VibrationHelper.confirm(context)
                        }
                        onDismiss(saveSuccess)
                    }
                } else {
                    // Adjuster View
                    if (propulsionType == PropulsionType.BATTERY) {
                        BatteryAnimation(
                            initialLevel = currentLevel,
                            targetLevel = currentLevel,
                            direction = AnimationDirection.SAME
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "$currentLevel%",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Slider(
                            value = currentLevel.toFloat(),
                            onValueChange = {
                                val newInt = it.roundToInt()
                                if (newInt != currentLevel) {
                                    currentLevel = newInt
                                    VibrationHelper.tick(context)
                                }
                            },
                            valueRange = 0f..100f,
                            steps = 99,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.primaryAccent,
                                activeTrackColor = tokens.primaryAccent,
                                inactiveTrackColor = tokens.timelineTrackColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Automotive Analog Gauge with direct touch/drag rotatable red needle
                        AnalogFuelGauge(
                            level = currentLevel,
                            onLevelChange = { currentLevel = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                VibrationHelper.click(context)
                                onDismiss(false)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = strings.cancel,
                                color = tokens.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                VibrationHelper.click(context)
                                saveDirection = AnimationDirection.fromLevels(initialLevel, currentLevel)
                                isSaving = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
                        ) {
                            Text(
                                text = strings.save,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
