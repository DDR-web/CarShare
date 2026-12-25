package com.example.ui.dialogs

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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.vehicle.PropulsionType
import com.example.ui.components.animation.AnalogFuelGauge
import com.example.ui.components.animation.BatteryAnimation
import com.example.ui.components.animation.FuelAnimationState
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
    var currentLevel by remember(initialLevel) { mutableIntStateOf(initialLevel.coerceIn(0, 100)) }
    var isSaving by remember { mutableStateOf(false) }
    var saveDirection by remember { mutableStateOf(AnimationDirection.SAME) }

    val label = if (propulsionType == PropulsionType.BATTERY) strings.battery else strings.fuel
    val delta = currentLevel - initialLevel.coerceIn(0, 100)
    val cardShape = RoundedCornerShape(26.dp)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .clip(cardShape)
                .background(tokens.cardBackground)
                .border(1.dp, tokens.surfaceBorder, cardShape)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row with icon tile & live delta pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.accentSoftBg)
                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (propulsionType == PropulsionType.BATTERY) {
                                    Icons.Default.BatteryChargingFull
                                } else {
                                    Icons.Default.LocalGasStation
                                },
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.adjustLevel.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = label,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                color = tokens.textPrimary
                            )
                        }
                    }

                    if (delta != 0) {
                        val badgeColor = if (delta > 0) tokens.statusGreen else tokens.statusRed
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(badgeColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                                .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta%" else "$delta%",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeColor,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stage Surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(tokens.subtleSurface)
                        .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSaving) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (propulsionType == PropulsionType.BATTERY) {
                                BatteryAnimation(
                                    initialLevel = initialLevel,
                                    targetLevel = currentLevel,
                                    direction = saveDirection,
                                    showAnimatedLabel = true
                                )
                            } else {
                                JerrycanAnimation(
                                    percentage = initialLevel.toFloat(),
                                    targetPercentage = currentLevel.toFloat(),
                                    state = FuelAnimationState.fromDirection(saveDirection)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.saving.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = tokens.textSecondary
                            )
                        }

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
                            val remaining = (1950 - elapsed).coerceAtLeast(0)
                            if (remaining > 0) delay(remaining)
                            if (saveSuccess) VibrationHelper.confirm(context)
                            onDismiss(saveSuccess)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (propulsionType == PropulsionType.BATTERY) {
                                BatteryAnimation(
                                    initialLevel = currentLevel,
                                    targetLevel = currentLevel,
                                    direction = AnimationDirection.SAME,
                                    showAnimatedLabel = true
                                )
                                Spacer(modifier = Modifier.height(6.dp))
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                )
                            } else {
                                AnalogFuelGauge(
                                    level = currentLevel,
                                    onLevelChange = { currentLevel = it }
                                )
                            }
                        }
                    }
                }

                if (!isSaving) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick-preset telemetry chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 25, 50, 75, 100).forEach { preset ->
                            val selected = currentLevel == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) tokens.primaryAccent else tokens.subtleSurface)
                                    .border(
                                        1.dp,
                                        if (selected) tokens.primaryAccent else tokens.surfaceBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        VibrationHelper.click(context)
                                        currentLevel = preset
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$preset%",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) tokens.onPrimaryAccent else tokens.textSecondary,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.subtleSurface)
                                .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    VibrationHelper.click(context)
                                    onDismiss(false)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.cancel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textSecondary
                            )
                        }

                        Button(
                            onClick = {
                                VibrationHelper.click(context)
                                saveDirection = AnimationDirection.fromLevels(initialLevel, currentLevel)
                                isSaving = true
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.primaryAccent,
                                contentColor = tokens.onPrimaryAccent
                            )
                        ) {
                            Text(
                                text = strings.save,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
