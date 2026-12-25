package com.example.ui.components.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper

object DashboardFuelGaugeUtils {
    fun calculateActiveSegments(level: Int): Int {
        if (level <= 0) return 0
        if (level >= 100) return 8
        return ((level + 6) / 12.5).toInt().coerceIn(1, 8)
    }
}

@Composable
fun DashboardFuelGauge(
    initialLevel: Int,
    targetLevel: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current

    val animatedLevel = remember(initialLevel) { Animatable(initialLevel.toFloat()) }
    var lastSegmentCount by remember(initialLevel) { mutableIntStateOf(DashboardFuelGaugeUtils.calculateActiveSegments(initialLevel)) }

    LaunchedEffect(targetLevel) {
        animatedLevel.animateTo(
            targetValue = targetLevel.toFloat(),
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
        )
    }

    val currentDisplayLevel = animatedLevel.value.toInt()
    val activeSegments = DashboardFuelGaugeUtils.calculateActiveSegments(currentDisplayLevel)

    // Trigger haptic tick whenever a segment lights up or shuts down
    LaunchedEffect(activeSegments) {
        if (activeSegments != lastSegmentCount) {
            VibrationHelper.tick(context)
            lastSegmentCount = activeSegments
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(220.dp, 130.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.size(200.dp, 200.dp)) {
                val strokeWidthPx = 16.dp.toPx()
                val diameter = size.minDimension - strokeWidthPx
                val topLeft = Offset(strokeWidthPx / 2f, strokeWidthPx / 2f)
                val arcSize = Size(diameter, diameter)

                val numSegments = 8
                val spacingDeg = 4f
                val totalArc = 180f
                val segmentSweep = (totalArc - (numSegments - 1) * spacingDeg) / numSegments

                for (i in 0 until numSegments) {
                    val startAngle = 180f + i * (segmentSweep + spacingDeg)
                    val isActive = i < activeSegments

                    val segmentColor = when {
                        !isActive -> tokens.timelineTrackColor.copy(alpha = 0.35f)
                        i == 0 -> tokens.statusRed // First tacca is reserve red
                        i < 3 -> Color(0xFFF59E0B) // Amber for low
                        else -> tokens.primaryAccent // Accent for healthy/full
                    }

                    drawArc(
                        color = segmentColor,
                        startAngle = startAngle,
                        sweepAngle = segmentSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    )
                }
            }

            // Center Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalGasStation,
                    contentDescription = "Fuel Pump",
                    tint = if (activeSegments <= 1) tokens.statusRed else tokens.primaryAccent,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "$currentDisplayLevel%",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.textPrimary
                )
            }
        }

        // Dashboard tick labels: 0, 1/2, 1/1
        Row(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.statusRed
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "1/2",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "1/1",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.primaryAccent
            )
        }
    }
}
