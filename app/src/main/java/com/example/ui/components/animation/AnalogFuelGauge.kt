package com.example.ui.components.animation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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

        // If touching below or on the horizon with dx <= 0
        if (dy > 0f) {
            return if (dx <= 0f) 0 else 100
        }
        if (dy == 0f && dx <= 0f) {
            return 0
        }

        val angleRad = Math.atan2(dy.toDouble(), dx.toDouble())
        var angleDeg = Math.toDegrees(angleRad)
        if (angleDeg > 0) {
            angleDeg = if (dx <= 0) -180.0 else 0.0
        }

        val fraction = (angleDeg + 180.0) / 180.0
        val percent = (fraction * 100.0).roundToInt()
        return percent.coerceIn(0, 100)
    }

    fun percentageToAngleDegrees(percentage: Int): Float {
        val clamped = percentage.coerceIn(0, 100)
        return -180f + (clamped / 100f) * 180f
    }
}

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

    val arcColor = tokens.textPrimary
    val reserveRed = Color(0xFFD32F2F)
    val needleRed = Color(0xFFE53935)
    val hubColor = if (tokens.isDark) Color(0xFF1E1E1E) else Color(0xFF212121)
    val gasPumpPainter = rememberVectorPainter(Icons.Default.LocalGasStation)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(290.dp, 175.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val centerX = size.width / 2f
                            val centerY = size.height - 22.dp.toPx()
                            val newPercent = AnalogFuelGaugeMath.calculatePercentage(
                                offset.x, offset.y, centerX, centerY
                            )
                            onLevelChange(newPercent)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val centerX = size.width / 2f
                            val centerY = size.height - 22.dp.toPx()
                            val newPercent = AnalogFuelGaugeMath.calculatePercentage(
                                change.position.x, change.position.y, centerX, centerY
                            )
                            onLevelChange(newPercent)
                        }
                    }
            ) {
                val canvasW = size.width
                val canvasH = size.height
                val centerX = canvasW / 2f
                val centerY = canvasH - 22.dp.toPx()
                val radius = canvasW / 2f - 32.dp.toPx()

                val arcRectTopLeft = Offset(centerX - radius, centerY - radius)
                val arcRectSize = Size(radius * 2, radius * 2)

                // 1. Base arc (180 deg sweep)
                drawArc(
                    color = arcColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // 2. Red reserve arc section (first segment 0% to 12.5% -> 0 to 22.5 deg)
                drawArc(
                    color = reserveRed,
                    startAngle = 180f,
                    sweepAngle = 22.5f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Butt)
                )

                // 3. 8-segment tick marks (9 main ticks: 0/8, 1/8, ..., 8/8)
                for (i in 0..8) {
                    val tickAngleDeg = -180f + i * (180f / 8f)
                    val tickAngleRad = tickAngleDeg * (PI / 180.0)

                    val isReserve = i == 0
                    val isHalf = i == 4
                    val isFull = i == 8

                    val tickLen = when {
                        isHalf -> 24.dp.toPx()
                        isReserve || isFull -> 20.dp.toPx()
                        else -> 16.dp.toPx()
                    }
                    val tickWidth = when {
                        isReserve -> 6.dp.toPx()
                        isHalf || isFull -> 4.dp.toPx()
                        else -> 3.dp.toPx()
                    }
                    val tickColor = if (isReserve) reserveRed else arcColor

                    val outerX = centerX + radius * cos(tickAngleRad).toFloat()
                    val outerY = centerY + radius * sin(tickAngleRad).toFloat()

                    val innerX = centerX + (radius - tickLen) * cos(tickAngleRad).toFloat()
                    val innerY = centerY + (radius - tickLen) * sin(tickAngleRad).toFloat()

                    drawLine(
                        color = tickColor,
                        start = Offset(innerX, innerY),
                        end = Offset(outerX, outerY),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round
                    )
                }

                // 4. Center Gas Pump Icon (matching the LocalGasStation icon used across the app)
                val iconY = centerY - radius * 0.46f
                val iconSize = 28.dp.toPx()
                translate(
                    left = centerX - iconSize / 2f,
                    top = iconY - iconSize / 2f
                ) {
                    with(gasPumpPainter) {
                        draw(
                            size = Size(iconSize, iconSize),
                            colorFilter = ColorFilter.tint(arcColor)
                        )
                    }
                }

                // 5. Center Base Hub (dark circle)
                val hubRadius = 10.dp.toPx()
                drawCircle(
                    color = hubColor,
                    radius = hubRadius,
                    center = Offset(centerX, centerY)
                )

                // 6. Red Needle pivoting precisely around (centerX, centerY)
                val needleAngle = AnalogFuelGaugeMath.percentageToAngleDegrees(level)
                rotate(degrees = needleAngle, pivot = Offset(centerX, centerY)) {
                    val needleLen = radius - 8.dp.toPx()
                    val counterLen = 9.dp.toPx()
                    val halfWidthBase = 3.2.dp.toPx()
                    val halfWidthTip = 1.5.dp.toPx()

                    val needlePath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(centerX - counterLen, centerY - halfWidthBase)
                        lineTo(centerX + needleLen, centerY - halfWidthTip)
                        lineTo(centerX + needleLen + 3.dp.toPx(), centerY)
                        lineTo(centerX + needleLen, centerY + halfWidthTip)
                        lineTo(centerX - counterLen, centerY + halfWidthBase)
                        close()
                    }
                    drawPath(
                        path = needlePath,
                        color = needleRed
                    )

                    // Rounded base of the needle
                    drawCircle(
                        color = needleRed,
                        radius = halfWidthBase,
                        center = Offset(centerX - counterLen, centerY)
                    )

                    // Red pivot disc over the hub
                    drawCircle(
                        color = needleRed,
                        radius = 4.2.dp.toPx(),
                        center = Offset(centerX, centerY)
                    )
                }

                // 7. Center Rivet Pin
                drawCircle(
                    color = hubColor,
                    radius = 1.8.dp.toPx(),
                    center = Offset(centerX, centerY)
                )
                drawCircle(
                    color = arcColor.copy(alpha = 0.5f),
                    radius = hubRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        // 'E' and 'F' row
        Row(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "E",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = reserveRed
            )

            Text(
                text = "$level%",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary
            )

            Text(
                text = "F",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = tokens.textPrimary
            )
        }
    }
}
