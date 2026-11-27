package com.example.ui.components.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dialogs.AnimationDirection
import kotlin.math.sin

@Composable
fun JerrycanAnimation(
    direction: AnimationDirection,
    targetLevel: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "fuelAnimation")

    // Progress animation 0f to 1f
    val fillProgress by infiniteTransition.animateFloat(
        initialValue = if (direction == AnimationDirection.DECREASE) 1f else 0.2f,
        targetValue = if (direction == AnimationDirection.DECREASE) 0.2f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fillProgress"
    )

    // Wave ripple phase
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    // Canister tilt angle (for pouring)
    val tiltAngle by infiniteTransition.animateFloat(
        initialValue = if (direction == AnimationDirection.DECREASE) -18f else 0f,
        targetValue = if (direction == AnimationDirection.DECREASE) -28f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tiltAngle"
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

                rotate(
                    degrees = if (direction == AnimationDirection.DECREASE) tiltAngle else 0f,
                    pivot = Offset(w * 0.5f, h * 0.5f)
                ) {
                    // Draw Jerrycan Body
                    val canisterLeft = w * 0.26f
                    val canisterTop = h * 0.28f
                    val canisterWidth = w * 0.48f
                    val canisterHeight = h * 0.58f

                val bodyPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = canisterLeft,
                            top = canisterTop,
                            right = canisterLeft + canisterWidth,
                            bottom = canisterTop + canisterHeight,
                            cornerRadius = CornerRadius(16f, 16f)
                        )
                    )
                }

                // Handle at the top
                val handleLeft = w * 0.36f
                val handleTop = h * 0.16f
                val handleWidth = w * 0.28f
                val handleHeight = h * 0.12f

                // Clip fluid inside the canister body
                clipPath(bodyPath) {
                    // Fluid color (amber golden / petrol red)
                    val fluidColor = if (direction == AnimationDirection.DECREASE) {
                        Color(0xFFE53935)
                    } else {
                        Color(0xFFF59E0B)
                    }

                    // Fluid level Y
                    val currentFluidHeight = canisterHeight * fillProgress
                    val fluidTopY = (canisterTop + canisterHeight) - currentFluidHeight

                    // Wave surface path
                    val wavePath = Path().apply {
                        moveTo(canisterLeft - 10f, canisterTop + canisterHeight + 10f)
                        lineTo(canisterLeft - 10f, fluidTopY)
                        val steps = 20
                        val stepWidth = (canisterWidth + 20f) / steps
                        for (i in 0..steps) {
                            val x = canisterLeft - 10f + i * stepWidth
                            val y = fluidTopY + sin(wavePhase + i * 0.5f) * 6f
                            lineTo(x, y)
                        }
                        lineTo(canisterLeft + canisterWidth + 10f, canisterTop + canisterHeight + 10f)
                        close()
                    }

                    drawPath(wavePath, color = fluidColor)

                    // Draw bubbles
                    drawCircle(
                        color = Color.White.copy(alpha = 0.4f),
                        radius = 4f,
                        center = Offset(canisterLeft + canisterWidth * 0.35f, fluidTopY + currentFluidHeight * 0.5f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.4f),
                        radius = 6f,
                        center = Offset(canisterLeft + canisterWidth * 0.65f, fluidTopY + currentFluidHeight * 0.35f)
                    )
                }

                // Canister outline
                val outlineColor = Color(0xFFDC2626) // Classic Red jerrycan
                drawPath(
                    bodyPath,
                    color = outlineColor,
                    style = Stroke(width = 6f)
                )

                // Handle
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(handleLeft, handleTop),
                    size = Size(handleWidth, handleHeight),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 5f)
                )

                // Spout cap
                drawRoundRect(
                    color = Color(0xFF475569),
                    topLeft = Offset(canisterLeft + 8f, canisterTop - 12f),
                    size = Size(w * 0.14f, 14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                // Stream when filling or pouring
                if (direction == AnimationDirection.INCREASE) {
                    // Refill stream from above
                    drawLine(
                        color = Color(0xFFF59E0B),
                        start = Offset(canisterLeft + 18f, 0f),
                        end = Offset(canisterLeft + 18f, canisterTop),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                } else if (direction == AnimationDirection.DECREASE) {
                    // Pouring stream out from spout
                    drawLine(
                        color = Color(0xFFE53935),
                        start = Offset(canisterLeft + 8f, canisterTop - 6f),
                        end = Offset(canisterLeft - 24f, canisterTop + 30f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "$targetLevel%",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E293B)
        )
    }
}
