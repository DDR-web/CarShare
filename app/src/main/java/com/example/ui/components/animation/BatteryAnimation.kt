package com.example.ui.components.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BatteryAnimation(
    initialLevel: Int,
    targetLevel: Int,
    direction: AnimationDirection,
    modifier: Modifier = Modifier,
    showAnimatedLabel: Boolean = false
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val clampedStart = initialLevel.coerceIn(0, 100)
    val clampedTarget = targetLevel.coerceIn(0, 100)
    val animatedLevel = remember(clampedStart, direction) { Animatable(clampedStart.toFloat()) }
    var lastHapticStep by remember(clampedStart, direction) { mutableIntStateOf(clampedStart / 15) }

    LaunchedEffect(clampedTarget, direction) {
        if (direction == AnimationDirection.SAME) {
            animatedLevel.snapTo(clampedTarget.toFloat())
        } else {
            animatedLevel.animateTo(
                targetValue = clampedTarget.toFloat(),
                animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing)
            )
        }
    }

    val currentDisplayLevel = animatedLevel.value.roundToInt().coerceIn(0, 100)
    val progress = (animatedLevel.value / 100f).coerceIn(0f, 1f)

    LaunchedEffect(currentDisplayLevel / 15) {
        if (direction != AnimationDirection.SAME) {
            val step = currentDisplayLevel / 15
            if (step != lastHapticStep) {
                lastHapticStep = step
                VibrationHelper.tick(context)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "batteryEnergy")
    val boltGlow by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "boltGlow"
    )
    val energyWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "energyWave"
    )
    val sparkLoop by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkLoop"
    )

    val delta = clampedTarget - clampedStart

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(172.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val batteryLeft = w * 0.27f
                val batteryTop = h * 0.18f
                val batteryWidth = w * 0.46f
                val batteryHeight = h * 0.68f

                val energyColor = when {
                    progress < 0.20f -> tokens.statusRed
                    progress < 0.50f -> Color(0xFFF59E0B)
                    else -> tokens.statusGreen
                }

                // Ambient glow when charging or discharging
                if (direction != AnimationDirection.SAME) {
                    val glowColor = if (direction == AnimationDirection.INCREASE) {
                        tokens.statusGreen.copy(alpha = 0.24f * boltGlow)
                    } else {
                        tokens.statusRed.copy(alpha = 0.20f * boltGlow)
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.52f),
                            radius = w * 0.48f
                        ),
                        radius = w * 0.48f,
                        center = Offset(w * 0.5f, h * 0.52f)
                    )
                }

                // Positive Terminal Knob
                val knobWidth = batteryWidth * 0.38f
                val knobHeight = 13f
                drawRoundRect(
                    color = tokens.textSecondary,
                    topLeft = Offset(batteryLeft + (batteryWidth - knobWidth) / 2f, batteryTop - knobHeight),
                    size = Size(knobWidth, knobHeight),
                    cornerRadius = CornerRadius(5f, 5f)
                )

                // Battery Inner Cavity
                val innerInset = 8f
                val innerLeft = batteryLeft + innerInset
                val innerTop = batteryTop + innerInset
                val innerWidth = batteryWidth - innerInset * 2f
                val innerHeight = batteryHeight - innerInset * 2f
                val innerPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = innerLeft,
                            top = innerTop,
                            right = innerLeft + innerWidth,
                            bottom = innerTop + innerHeight,
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    )
                }

                drawPath(innerPath, color = tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.45f else 0.6f))

                // Smooth animated liquid-energy fill clipped inside battery cavity
                clipPath(innerPath) {
                    val fillH = innerHeight * progress
                    val topY = (innerTop + innerHeight) - fillH
                    if (fillH > 2f) {
                        val amp = if (direction == AnimationDirection.SAME) 2f else 5.5f
                        val fillPath = Path().apply {
                            moveTo(innerLeft - 6f, innerTop + innerHeight + 6f)
                            lineTo(innerLeft - 6f, topY)
                            val steps = 20
                            val stepW = (innerWidth + 12f) / steps
                            for (i in 0..steps) {
                                val x = innerLeft - 6f + i * stepW
                                val y = topY + sin(energyWave + i * 0.5f) * amp
                                lineTo(x, y)
                            }
                            lineTo(innerLeft + innerWidth + 6f, innerTop + innerHeight + 6f)
                            close()
                        }
                        drawPath(
                            fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(energyColor.copy(alpha = 0.92f), energyColor),
                                startY = topY,
                                endY = innerTop + innerHeight
                            )
                        )

                        // Rising electric sparks while charging
                        if (direction == AnimationDirection.INCREASE) {
                            val s1 = sparkLoop
                            val s2 = (sparkLoop + 0.35f) % 1f
                            val s3 = (sparkLoop + 0.68f) % 1f
                            val baseY = innerTop + innerHeight - 6f
                            drawCircle(
                                Color(0xFFFEF08A).copy(alpha = 0.85f * (1f - s1)),
                                radius = 4f,
                                center = Offset(innerLeft + innerWidth * 0.28f, baseY - fillH * s1)
                            )
                            drawCircle(
                                Color.White.copy(alpha = 0.8f * (1f - s2)),
                                radius = 3.2f,
                                center = Offset(innerLeft + innerWidth * 0.72f, baseY - fillH * s2)
                            )
                            drawCircle(
                                Color(0xFFFEF08A).copy(alpha = 0.75f * (1f - s3)),
                                radius = 3.5f,
                                center = Offset(innerLeft + innerWidth * 0.52f, baseY - fillH * s3)
                            )
                        }
                    }

                    // Crisp 5-cell horizontal divider lines
                    val totalSegments = 5
                    for (i in 1 until totalSegments) {
                        val lineY = innerTop + (innerHeight / totalSegments) * i
                        drawLine(
                            color = tokens.cardBackground.copy(alpha = 0.75f),
                            start = Offset(innerLeft, lineY),
                            end = Offset(innerLeft + innerWidth, lineY),
                            strokeWidth = 3.5f
                        )
                    }
                }

                // Battery Shell Outline
                drawRoundRect(
                    color = tokens.textPrimary,
                    topLeft = Offset(batteryLeft, batteryTop),
                    size = Size(batteryWidth, batteryHeight),
                    cornerRadius = CornerRadius(15f, 15f),
                    style = Stroke(width = 6f)
                )

                val centerX = batteryLeft + batteryWidth / 2f
                val centerY = batteryTop + batteryHeight / 2f

                // Electric Lightning Bolt when charging
                if (direction == AnimationDirection.INCREASE) {
                    drawCircle(
                        color = Color(0xFFFACC15).copy(alpha = 0.28f * boltGlow),
                        radius = 30f,
                        center = Offset(centerX, centerY)
                    )
                    val boltPath = Path().apply {
                        moveTo(centerX + 7f, centerY - 28f)
                        lineTo(centerX - 15f, centerY + 2f)
                        lineTo(centerX - 2f, centerY + 2f)
                        lineTo(centerX - 7f, centerY + 28f)
                        lineTo(centerX + 15f, centerY - 2f)
                        lineTo(centerX + 2f, centerY - 2f)
                        close()
                    }
                    drawPath(boltPath, color = Color(0xFFFEF08A).copy(alpha = boltGlow))
                    drawPath(boltPath, color = Color(0xFFCA8A04), style = Stroke(width = 2f))
                } else if (direction == AnimationDirection.DECREASE) {
                    // Animated downward drain chevrons
                    val shift = sparkLoop * 16f
                    val alpha = (1f - sparkLoop).coerceIn(0.2f, 1f)
                    val drainColor = Color.White.copy(alpha = alpha * 0.9f)
                    for (offsetIdx in listOf(-10f, 8f)) {
                        val cy = centerY + offsetIdx + shift - 8f
                        drawLine(
                            color = drainColor,
                            start = Offset(centerX - 12f, cy - 6f),
                            end = Offset(centerX, cy + 4f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = drainColor,
                            start = Offset(centerX + 12f, cy - 6f),
                            end = Offset(centerX, cy + 4f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        if (showAnimatedLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$currentDisplayLevel%",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.textPrimary
                )
                if (delta != 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    val isPositive = delta > 0
                    val deltaColor = if (isPositive) tokens.statusGreen else tokens.statusRed
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPositive) "+$delta%" else "$delta%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor
                        )
                    }
                }
            }
        }
    }
}
