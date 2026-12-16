package com.example.ui.components.parking

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.location.DirectionHint
import com.example.data.location.ParkingFinderMath
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Apple AirTag-inspired directional finder compass:
 * - Concentric animated radar rings that glow green/accent when aligned within +-15 deg
 * - Sculpted upward-pointing arrow smoothly rotated along the shortest circular arc
 * - Haptic tick upon entering alignment
 * - Large tabular distance readout + human-readable direction hint
 */
@Composable
fun AirTagCompassCanvas(
    distanceMeters: Double?,
    relativeAngleDeg: Float?,
    gpsAccuracyMeters: Float?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current

    val isAligned = relativeAngleDeg != null && ParkingFinderMath.isAlignedWithTarget(relativeAngleDeg)
    val hint = relativeAngleDeg?.let { ParkingFinderMath.directionHintFor(it) }

    // Continuous shortest-arc angle accumulation so Compose animateFloatAsState never spins 350° across +-180°
    var continuousTargetAngle by remember { mutableFloatStateOf(relativeAngleDeg ?: 0f) }
    LaunchedEffect(relativeAngleDeg) {
        if (relativeAngleDeg != null) {
            val currentMod = ParkingFinderMath.relativeArrowAngle(continuousTargetAngle, 0f)
            val delta = ParkingFinderMath.relativeArrowAngle(relativeAngleDeg, currentMod)
            continuousTargetAngle += delta
        }
    }

    val animatedArrowAngle by animateFloatAsState(
        targetValue = continuousTargetAngle,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "airtagArrowRotation"
    )

    // Subtle haptic tick when entering alignment with the car
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            VibrationHelper.tick(context)
        }
        wasAligned = isAligned
    }

    val accentColor by animateColorAsState(
        targetValue = if (isAligned) tokens.statusGreen else tokens.primaryAccent,
        animationSpec = tween(durationMillis = 280),
        label = "airtagAccentColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "airtagRadar")
    val radarPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarPulse"
    )
    val alignmentGlow by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alignmentGlow"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(216.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f - 8f

                // Ambient glow when aligned with the car
                if (isAligned) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.28f * alignmentGlow),
                                accentColor.copy(alpha = 0.08f * alignmentGlow),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = center
                    )
                }

                // Expanding radar ripple wave
                val pulseR = maxR * (0.36f + radarPulse * 0.64f)
                val pulseAlpha = (1f - radarPulse) * (if (isAligned) 0.42f else 0.24f)
                drawCircle(
                    color = accentColor.copy(alpha = pulseAlpha),
                    radius = pulseR,
                    center = center,
                    style = Stroke(width = 2.5f)
                )

                // Outer static compass ring
                drawCircle(
                    color = tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.85f else 0.9f),
                    radius = maxR * 0.92f,
                    center = center,
                    style = Stroke(width = 2f)
                )

                // Inner subtle ring
                drawCircle(
                    color = accentColor.copy(alpha = 0.14f),
                    radius = maxR * 0.62f,
                    center = center
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = maxR * 0.62f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )

                // 24 compass dial tick marks around the perimeter
                for (i in 0 until 24) {
                    val deg = i * 15f
                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                    val isCardinal = i % 6 == 0
                    val innerFrac = if (isCardinal) 0.82f else 0.87f
                    val outerFrac = 0.92f
                    val start = Offset(
                        center.x + (maxR * innerFrac * cos(rad)).toFloat(),
                        center.y + (maxR * innerFrac * sin(rad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (maxR * outerFrac * cos(rad)).toFloat(),
                        center.y + (maxR * outerFrac * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = if (i == 0 && isAligned) {
                            accentColor
                        } else {
                            tokens.textSecondary.copy(alpha = if (isCardinal) 0.65f else 0.28f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isCardinal) 3f else 1.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Target indicator dot riding on the outer compass ring
                if (relativeAngleDeg != null) {
                    rotate(degrees = animatedArrowAngle, pivot = center) {
                        // Orbiting beacon dot at the top of the ring
                        drawCircle(
                            color = accentColor,
                            radius = 6f,
                            center = Offset(center.x, center.y - maxR * 0.92f)
                        )

                        // Sculpted Apple AirTag-style directional arrow
                        val arrowTopY = center.y - maxR * 0.44f
                        val arrowBottomY = center.y + maxR * 0.36f
                        val arrowHalfW = maxR * 0.30f
                        val notchY = center.y + maxR * 0.17f

                        val arrowPath = Path().apply {
                            moveTo(center.x, arrowTopY)
                            lineTo(center.x + arrowHalfW, arrowBottomY)
                            quadraticTo(center.x + arrowHalfW * 0.42f, notchY, center.x, notchY)
                            quadraticTo(center.x - arrowHalfW * 0.42f, notchY, center.x - arrowHalfW, arrowBottomY)
                            close()
                        }

                        drawPath(
                            path = arrowPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor,
                                    accentColor.copy(alpha = 0.78f)
                                ),
                                startY = arrowTopY,
                                endY = arrowBottomY
                            )
                        )
                        drawPath(
                            path = arrowPath,
                            color = Color.White.copy(alpha = if (tokens.isDark) 0.35f else 0.55f),
                            style = Stroke(width = 2.2f, join = StrokeJoin.Round)
                        )
                    }
                } else {
                    // Waiting for GPS fix: pulsing center dot
                    drawCircle(
                        color = accentColor.copy(alpha = 0.75f * alignmentGlow),
                        radius = 12f,
                        center = center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Large live distance readout
        Text(
            text = distanceMeters?.let { ParkingFinderMath.formatDistance(it) } ?: "--",
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tokens.textPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Human-readable directional cue
        val hintText = when (hint) {
            DirectionHint.AHEAD -> strings.parkingDirectionAhead
            DirectionHint.SLIGHT_RIGHT -> strings.parkingDirectionSlightRight
            DirectionHint.RIGHT -> strings.parkingDirectionRight
            DirectionHint.SLIGHT_LEFT -> strings.parkingDirectionSlightLeft
            DirectionHint.LEFT -> strings.parkingDirectionLeft
            DirectionHint.BEHIND -> strings.parkingDirectionBehind
            null -> strings.parkingWaitingGps
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = hintText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isAligned) tokens.statusGreen else tokens.textSecondary
            )
        }

        if (gpsAccuracyMeters != null && gpsAccuracyMeters > 0f) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.55f else 0.65f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${strings.parkingGpsAccuracyPrefix}: ±${gpsAccuracyMeters.roundToInt()} m",
                    fontSize = 11.sp,
                    color = tokens.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
