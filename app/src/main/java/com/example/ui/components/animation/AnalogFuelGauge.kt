package com.example.ui.components.animation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGasStation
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object AnalogFuelGaugeMath {
    fun calculatePercentage(touchX: Float, touchY: Float, centerX: Float, centerY: Float): Int {
        val dx = touchX - centerX
        val dy = touchY - centerY
        if (dy > 0f) return if (dx <= 0f) 0 else 100
        if (dy == 0f && dx <= 0f) return 0
        val angleRad = Math.atan2(dy.toDouble(), dx.toDouble())
        var angleDeg = Math.toDegrees(angleRad)
        if (angleDeg > 0) angleDeg = if (dx <= 0) -180.0 else 0.0
        val fraction = (angleDeg + 180.0) / 180.0
        return (fraction * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun percentageToAngleDegrees(percentage: Int): Float =
        -180f + (percentage.coerceIn(0, 100) / 100f) * 180f
}

/**
 * v3 Digital-Analog Instrument Cluster Fuel Gauge with glowing active sweep arc,
 * 17 calibrated micro/major ticks, tapered illuminated needle, and tabular percentage readout.
 */
@Composable
fun AnalogFuelGauge(
    level: Int,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    var lastHapticLevel by remember { mutableIntStateOf(level) }

    LaunchedEffect(level) {
        if (level != lastHapticLevel) {
            lastHapticLevel = level
            VibrationHelper.tick(context)
        }
    }

    val palette = FuelAnimationMath.liquidPaletteFor(level.toFloat(), tokens.appTheme)
    val reserveRed = tokens.statusRed
    val activeColor = when {
        level <= 20 -> reserveRed
        level <= 50 -> palette.startColor
        else -> palette.endColor
    }
    val gasPumpPainter = rememberVectorPainter(Icons.Default.LocalGasStation)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(292.dp, 176.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height - 20.dp.toPx()
                            onLevelChange(AnalogFuelGaugeMath.calculatePercentage(offset.x, offset.y, cx, cy))
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height - 20.dp.toPx()
                            onLevelChange(AnalogFuelGaugeMath.calculatePercentage(change.position.x, change.position.y, cx, cy))
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height - 20.dp.toPx()
                val radius = size.width / 2f - 28.dp.toPx()
                val arcTopLeft = Offset(cx - radius, cy - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Soft track halo
                drawArc(
                    color = tokens.timelineTrackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle reserve indicator zone (0% -> 18%)
                drawArc(
                    color = reserveRed.copy(alpha = 0.35f),
                    startAngle = 180f,
                    sweepAngle = 32f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active glowing sweep arc up to current level
                val sweepDeg = (level.coerceIn(0, 100) / 100f) * 180f
                if (sweepDeg > 0.5f) {
                    drawArc(
                        color = activeColor.copy(alpha = 0.25f),
                        startAngle = 180f,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.horizontalGradient(
                            colors = listOf(if (level <= 20) reserveRed else palette.startColor, activeColor),
                            startX = cx - radius,
                            endX = cx + radius
                        ),
                        startAngle = 180f,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 17 precision inner ticks (major every 25%)
                val tickOuterR = radius - 14.dp.toPx()
                for (i in 0..16) {
                    val deg = -180f + i * (180f / 16f)
                    val rad = deg * (PI / 180.0)
                    val isMajor = i % 4 == 0
                    val isLit = (i / 16f) * 100f <= level + 0.1f
                    val len = if (isMajor) 12.dp.toPx() else 6.dp.toPx()
                    val color = when {
                        i <= 2 -> reserveRed
                        isLit -> activeColor
                        else -> tokens.textSecondary.copy(alpha = 0.35f)
                    }
                    drawLine(
                        color = color,
                        start = Offset(cx + (tickOuterR - len) * cos(rad).toFloat(), cy + (tickOuterR - len) * sin(rad).toFloat()),
                        end = Offset(cx + tickOuterR * cos(rad).toFloat(), cy + tickOuterR * sin(rad).toFloat()),
                        strokeWidth = (if (isMajor) 2.8.dp else 1.5.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Center Fuel Icon
                val iconSize = 24.dp.toPx()
                translate(left = cx - iconSize / 2f, top = cy - radius * 0.50f - iconSize / 2f) {
                    with(gasPumpPainter) {
                        draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(activeColor))
                    }
                }

                // Tapered illuminated needle
                val needleAngle = AnalogFuelGaugeMath.percentageToAngleDegrees(level)
                rotate(degrees = needleAngle, pivot = Offset(cx, cy)) {
                    val needleLen = radius - 6.dp.toPx()
                    val needlePath = Path().apply {
                        moveTo(cx - 10.dp.toPx(), cy - 3.dp.toPx())
                        lineTo(cx + needleLen, cy - 1.2.dp.toPx())
                        lineTo(cx + needleLen + 4.dp.toPx(), cy)
                        lineTo(cx + needleLen, cy + 1.2.dp.toPx())
                        lineTo(cx - 10.dp.toPx(), cy + 3.dp.toPx())
                        close()
                    }
                    drawPath(needlePath, activeColor)
                }

                // Brushed center hub
                drawCircle(color = tokens.cardBackground, radius = 12.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = activeColor, radius = 12.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 3.dp.toPx()))
                drawCircle(color = tokens.textPrimary, radius = 4.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("E", fontSize = 16.sp, fontWeight = FontWeight.Black, color = reserveRed)
            Text(
                text = "$level%",
                style = TextStyle(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    color = tokens.textPrimary,
                    fontFeatureSettings = "tnum"
                )
            )
            Text("F", fontSize = 16.sp, fontWeight = FontWeight.Black, color = tokens.statusGreen)
        }
    }
}
