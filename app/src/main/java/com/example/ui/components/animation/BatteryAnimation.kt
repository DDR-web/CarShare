package com.example.ui.components.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper

@Composable
fun BatteryAnimation(
    initialLevel: Int,
    targetLevel: Int,
    direction: AnimationDirection,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val animatedLevel = remember { Animatable(initialLevel.toFloat()) }

    LaunchedEffect(targetLevel, direction) {
        if (direction == AnimationDirection.SAME) {
            animatedLevel.snapTo(targetLevel.toFloat())
        } else {
            animatedLevel.animateTo(
                targetValue = targetLevel.toFloat(),
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
        }
    }

    val currentDisplayLevel = animatedLevel.value.toInt()
    val progress = (animatedLevel.value / 100f).coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "batteryGlow")
    val boltGlow by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "boltGlow"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Battery Body Dimensions
                val batteryLeft = w * 0.28f
                val batteryTop = h * 0.20f
                val batteryWidth = w * 0.44f
                val batteryHeight = h * 0.65f

                // Positive Terminal Knob at the top
                val knobWidth = batteryWidth * 0.36f
                val knobHeight = 12f
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(batteryLeft + (batteryWidth - knobWidth) / 2f, batteryTop - knobHeight),
                    size = Size(knobWidth, knobHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                // Battery Shell Outline
                drawRoundRect(
                    color = tokens.textPrimary,
                    topLeft = Offset(batteryLeft, batteryTop),
                    size = Size(batteryWidth, batteryHeight),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 6f)
                )

                // Battery Inner Cells (5 segments for 20% steps)
                val totalSegments = 5
                val activeSegments = (progress * totalSegments).toInt().coerceIn(0, totalSegments)
                val segmentSpacing = 4f
                val segmentHeight = (batteryHeight - 20f - (totalSegments - 1) * segmentSpacing) / totalSegments

                val segmentColor = when {
                    progress < 0.20f -> tokens.statusRed
                    progress < 0.50f -> Color(0xFFF59E0B)
                    else -> tokens.statusGreen
                }

                for (i in 0 until activeSegments) {
                    val segIndexFromBottom = totalSegments - 1 - i
                    val segTop = batteryTop + 10f + segIndexFromBottom * (segmentHeight + segmentSpacing)
                    drawRoundRect(
                        color = segmentColor,
                        topLeft = Offset(batteryLeft + 8f, segTop),
                        size = Size(batteryWidth - 16f, segmentHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                // Electric Lightning Bolt in Center (when Charging)
                if (direction == AnimationDirection.INCREASE) {
                    val boltCenterX = batteryLeft + batteryWidth / 2f
                    val boltCenterY = batteryTop + batteryHeight / 2f
                    val boltPath = Path().apply {
                        moveTo(boltCenterX + 6f, boltCenterY - 26f)
                        lineTo(boltCenterX - 14f, boltCenterY + 2f)
                        lineTo(boltCenterX - 2f, boltCenterY + 2f)
                        lineTo(boltCenterX - 6f, boltCenterY + 26f)
                        lineTo(boltCenterX + 14f, boltCenterY - 2f)
                        lineTo(boltCenterX + 2f, boltCenterY - 2f)
                        close()
                    }

                    drawPath(
                        boltPath,
                        color = Color(0xFFFACC15).copy(alpha = boltGlow)
                    )
                }
            }
        }
    }
}
