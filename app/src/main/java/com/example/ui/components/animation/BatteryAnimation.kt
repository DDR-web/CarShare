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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * v3 Next-Gen EV Core Battery animation — completely redesigned:
 * - Sleek vertical glass blade core with 10 crisp illuminated cells & metallic terminal cap.
 * - INCREASE (Charging): glowing induction base rings, upward plasma chevrons, core lightning bolt,
 *   rising electric particles.
 * - DECREASE (Discharging / Empty): downward discharge drain pulses, receding meniscus, warning
 *   heartbeat halo when below 20%.
 */
@Composable
fun BatteryAnimation(
    initialLevel: Int,
    targetLevel: Int,
    direction: AnimationDirection,
    modifier: Modifier = Modifier,
    showAnimatedLabel: Boolean = false,
    staticProgressOverride: Float? = null
) {
    val tokens = LocalThemeTokens.current
    val anchors = remember(tokens.appTheme) { FuelAnimationMath.liquidAnchorsFor(tokens.appTheme) }
    val context = LocalContext.current
    val clampedStart = initialLevel.coerceIn(0, 100)
    val clampedTarget = targetLevel.coerceIn(0, 100)
    val animatedLevel = remember(clampedStart, direction) { Animatable(clampedStart.toFloat()) }
    var lastHapticStep by remember(clampedStart, direction) { mutableIntStateOf(clampedStart / 15) }

    LaunchedEffect(clampedTarget, direction) {
        if (staticProgressOverride != null) return@LaunchedEffect
        if (direction == AnimationDirection.SAME) {
            animatedLevel.snapTo(clampedTarget.toFloat())
        } else {
            animatedLevel.animateTo(
                targetValue = clampedTarget.toFloat(),
                animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing)
            )
        }
    }

    val effectiveVal = staticProgressOverride?.let {
        clampedStart + (clampedTarget - clampedStart) * it.coerceIn(0f, 1f)
    } ?: animatedLevel.value
    val currentDisplayLevel = effectiveVal.roundToInt().coerceIn(0, 100)
    val progress = (effectiveVal / 100f).coerceIn(0f, 1f)

    LaunchedEffect(currentDisplayLevel / 15) {
        if (direction != AnimationDirection.SAME && staticProgressOverride == null) {
            val step = currentDisplayLevel / 15
            if (step != lastHapticStep) {
                lastHapticStep = step
                VibrationHelper.tick(context)
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "v3BatteryCore")
    val pulseAnim by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val waveAnim by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )
    val loopAnim by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Restart),
        label = "loop"
    )

    val pulse = if (staticProgressOverride != null) 0.9f else pulseAnim
    val wave = staticProgressOverride?.let { it * 2f * PI.toFloat() } ?: waveAnim
    val loop = staticProgressOverride ?: loopAnim
    val delta = clampedTarget - clampedStart

    val palette = FuelAnimationMath.liquidPaletteFor(effectiveVal, tokens.appTheme)
    val energyColor = when {
        progress < 0.20f -> anchors.reserveStart
        progress < 0.50f -> palette.startColor
        else -> palette.endColor
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.38f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val scale = min(w / 300f, h / 215f)
                val cx = w / 2f
                val cy = h / 2f

                val batW = 102f * scale
                val batH = 148f * scale
                val batL = cx - batW / 2f
                val batT = cy - batH / 2f + 4f * scale

                // Radial ambient core glow
                val auraColor = when {
                    direction == AnimationDirection.INCREASE -> energyColor
                    direction == AnimationDirection.DECREASE -> if (progress < 0.25f) anchors.reserveStart else palette.startColor
                    else -> tokens.primaryAccent
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor.copy(alpha = 0.26f * pulse), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 122f * scale
                    ),
                    radius = 122f * scale,
                    center = Offset(cx, cy)
                )

                // Induction rings at base when charging
                if (direction == AnimationDirection.INCREASE) {
                    val baseY = batT + batH + 10f * scale
                    for (i in 0..1) {
                        val rt = (loop + i * 0.5f) % 1f
                        val rw = (46f + rt * 52f) * scale
                        val rh = (10f + rt * 10f) * scale
                        drawOval(
                            color = energyColor.copy(alpha = (1f - rt) * 0.65f),
                            topLeft = Offset(cx - rw / 2f, baseY - rh / 2f),
                            size = Size(rw, rh),
                            style = Stroke(width = 2.2f * scale)
                        )
                    }
                }

                // Metallic terminal cap
                val capW = 40f * scale
                val capH = 12f * scale
                drawRoundRect(
                    color = tokens.textSecondary.copy(alpha = 0.55f),
                    topLeft = Offset(cx - capW / 2f, batT - capH + 2f * scale),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(4f * scale, 4f * scale)
                )

                // Outer frame
                val outerR = 20f * scale
                val outerPath = Path().apply {
                    addRoundRect(
                        RoundRect(batL, batT, batL + batW, batT + batH, CornerRadius(outerR, outerR))
                    )
                }
                drawPath(
                    outerPath,
                    color = tokens.subtleSurface
                )

                // Inner glass cavity
                val inset = 8f * scale
                val inL = batL + inset
                val inT = batT + inset
                val inW = batW - inset * 2f
                val inH = batH - inset * 2f
                val innerPath = Path().apply {
                    addRoundRect(
                        RoundRect(inL, inT, inL + inW, inT + inH, CornerRadius(13f * scale, 13f * scale))
                    )
                }

                drawPath(
                    innerPath,
                    color = if (tokens.isDark) Color.Black.copy(alpha = 0.45f) else tokens.timelineTrackColor.copy(alpha = 0.55f)
                )

                clipPath(innerPath) {
                    val fillH = inH * progress
                    val topY = inT + inH - fillH
                    if (fillH > 2f * scale) {
                        val amp = if (direction == AnimationDirection.SAME) 1.8f * scale else 4.5f * scale
                        val fillPath = Path().apply {
                            moveTo(inL - 4f, inT + inH + 4f)
                            for (i in 0..24) {
                                val f = i / 24f
                                val x = inL - 4f + (inW + 8f) * f
                                val y = topY + sin(wave + f * 2f * PI.toFloat()) * amp
                                lineTo(x, y)
                            }
                            lineTo(inL + inW + 4f, inT + inH + 4f)
                            close()
                        }
                        drawPath(
                            fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lerp(energyColor, Color.White, 0.25f), energyColor, palette.sideWallTint),
                                startY = topY,
                                endY = inT + inH
                            )
                        )

                        // Rising electric sparks while charging
                        if (direction == AnimationDirection.INCREASE) {
                            listOf(0.24f to 0f, 0.52f to 0.35f, 0.76f to 0.68f).forEach { (xf, off) ->
                                val t = (loop + off) % 1f
                                drawCircle(
                                    color = Color(0xFFFEF08A).copy(alpha = 0.9f * (1f - t)),
                                    radius = (3.8f - t * 1.4f) * scale,
                                    center = Offset(inL + inW * xf, inT + inH - fillH * t)
                                )
                            }
                        }
                    }

                    // 10 crisp high-density cell dividers
                    for (i in 1 until 10) {
                        val ly = inT + (inH / 10f) * i
                        drawLine(
                            color = tokens.cardBackground.copy(alpha = if (tokens.isDark) 0.55f else 0.70f),
                            start = Offset(inL, ly),
                            end = Offset(inL + inW, ly),
                            strokeWidth = 2.4f * scale
                        )
                    }

                    // Vertical front specular reflection streak
                    drawLine(
                        color = Color.White.copy(alpha = if (tokens.isDark) 0.16f else 0.45f),
                        start = Offset(inL + 11f * scale, inT + 10f * scale),
                        end = Offset(inL + 11f * scale, inT + inH - 10f * scale),
                        strokeWidth = 3.2f * scale,
                        cap = StrokeCap.Round
                    )
                }

                // Frame stroke (pulses crimson if draining into reserve)
                drawPath(
                    outerPath,
                    color = if (direction == AnimationDirection.DECREASE && progress < 0.22f) {
                        lerp(tokens.textPrimary, anchors.reserveStart, pulse)
                    } else {
                        tokens.textPrimary
                    },
                    style = Stroke(width = 2.6f * scale)
                )

                // Center icon overlays: bolt for charging, sweeping chevrons for discharging
                if (direction == AnimationDirection.INCREASE) {
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.26f * pulse),
                        radius = 28f * scale,
                        center = Offset(cx, cy + 4f * scale)
                    )
                    val bolt = Path().apply {
                        moveTo(cx + 6f * scale, cy - 22f * scale)
                        lineTo(cx - 14f * scale, cy + 6f * scale)
                        lineTo(cx - 2f * scale, cy + 6f * scale)
                        lineTo(cx - 6f * scale, cy + 30f * scale)
                        lineTo(cx + 14f * scale, cy + 2f * scale)
                        lineTo(cx + 2f * scale, cy + 2f * scale)
                        close()
                    }
                    drawPath(bolt, Color(0xFFFEF08A).copy(alpha = 0.95f))
                    drawPath(bolt, Color(0xFFCA8A04), style = Stroke(width = 1.6f * scale))

                    // Flanking upward charge chevrons
                    for (side in listOf(-1f, 1f)) {
                        for (i in 0..1) {
                            val t = (loop + i * 0.5f) % 1f
                            val chX = cx + side * 78f * scale
                            val chY = batT + batH - 22f * scale - t * 100f * scale
                            val a = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                            drawLine(energyColor.copy(alpha = a), Offset(chX - 7f * scale, chY + 4f * scale), Offset(chX, chY - 4f * scale), 2.6f * scale, StrokeCap.Round)
                            drawLine(energyColor.copy(alpha = a), Offset(chX + 7f * scale, chY + 4f * scale), Offset(chX, chY - 4f * scale), 2.6f * scale, StrokeCap.Round)
                        }
                    }
                } else if (direction == AnimationDirection.DECREASE) {
                    val dCol = if (progress < 0.25f) anchors.reserveStart else palette.startColor
                    for (side in listOf(-1f, 1f)) {
                        for (i in 0..1) {
                            val t = (loop + i * 0.5f) % 1f
                            val chX = cx + side * 78f * scale
                            val chY = batT + 22f * scale + t * 100f * scale
                            val a = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                            drawLine(dCol.copy(alpha = a), Offset(chX - 7f * scale, chY - 4f * scale), Offset(chX, chY + 4f * scale), 2.6f * scale, StrokeCap.Round)
                            drawLine(dCol.copy(alpha = a), Offset(chX + 7f * scale, chY - 4f * scale), Offset(chX, chY + 4f * scale), 2.6f * scale, StrokeCap.Round)
                        }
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
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(energyColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$currentDisplayLevel%",
                    style = TextStyle(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        color = tokens.textPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (delta != 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    val isPositive = delta > 0
                    val deltaColor = if (isPositive) tokens.statusGreen else tokens.statusRed
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .border(1.dp, deltaColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPositive) "⚡ +$delta%" else "▼ $delta%",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = deltaColor,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }
    }
}
