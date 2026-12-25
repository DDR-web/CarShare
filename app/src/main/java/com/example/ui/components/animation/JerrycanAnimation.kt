package com.example.ui.components.animation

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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTheme
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animated visual states supported by [JerrycanAnimation].
 */
enum class FuelAnimationState {
    IDLE,
    DRAINING,
    REFUELING;

    companion object {
        fun fromDirection(direction: AnimationDirection): FuelAnimationState = when (direction) {
            AnimationDirection.INCREASE -> REFUELING
            AnimationDirection.DECREASE -> DRAINING
            AnimationDirection.SAME -> IDLE
        }

        fun fromLevels(initialPercentage: Float, targetPercentage: Float): FuelAnimationState = when {
            targetPercentage > initialPercentage -> REFUELING
            targetPercentage < initialPercentage -> DRAINING
            else -> IDLE
        }
    }
}

data class FuelLiquidPalette(
    val startColor: Color,
    val endColor: Color,
    val surfaceHighlight: Color,
    val sideWallTint: Color
)

data class FuelThemeAnchors(
    val fullStart: Color,
    val fullEnd: Color,
    val midStart: Color,
    val midEnd: Color,
    val reserveStart: Color,
    val reserveEnd: Color,
    val wallShadowBase: Color
)

object FuelAnimationMath {
    val FullStart = Color(0xFF00B488)
    val FullEnd = Color(0xFF00C9B7)

    val MidStart = Color(0xFFD6A110)
    val MidEnd = Color(0xFF00B488)

    val ReserveStart = Color(0xFFFF4D4D)
    val ReserveEnd = Color(0xFFFF823A)

    fun liquidAnchorsFor(appTheme: AppTheme = AppTheme.STANDARD): FuelThemeAnchors = when (appTheme) {
        AppTheme.STANDARD -> FuelThemeAnchors(
            fullStart = FullStart,
            fullEnd = FullEnd,
            midStart = MidStart,
            midEnd = MidEnd,
            reserveStart = ReserveStart,
            reserveEnd = ReserveEnd,
            wallShadowBase = Color(0xFF0F2933)
        )
        AppTheme.PRINCESS -> FuelThemeAnchors(
            fullStart = Color(0xFFE91E63),
            fullEnd = Color(0xFFFF70A6),
            midStart = Color(0xFFB86BFF),
            midEnd = Color(0xFFF06292),
            reserveStart = Color(0xFFD81B48),
            reserveEnd = Color(0xFFFF6B6B),
            wallShadowBase = Color(0xFF4A1028)
        )
        AppTheme.YELLOW_OLED -> FuelThemeAnchors(
            fullStart = Color(0xFFEAB308),
            fullEnd = Color(0xFFFFDE03),
            midStart = Color(0xFFFF7A00),
            midEnd = Color(0xFFFACC15),
            reserveStart = Color(0xFFFF1744),
            reserveEnd = Color(0xFFFF6D00),
            wallShadowBase = Color(0xFF3D2E00)
        )
        AppTheme.DARK_BLUE -> FuelThemeAnchors(
            fullStart = Color(0xFF0284C7),
            fullEnd = Color(0xFF38BDF8),
            midStart = Color(0xFF6366F1),
            midEnd = Color(0xFF38BDF8),
            reserveStart = Color(0xFFF43F5E),
            reserveEnd = Color(0xFFFB923C),
            wallShadowBase = Color(0xFF08243E)
        )
    }

    fun clampPercentage(percentage: Float): Float =
        if (percentage.isNaN()) 0f else percentage.coerceIn(0f, 100f)

    fun normalizeFillFraction(percentage: Float): Float =
        clampPercentage(percentage) / 100f

    fun liquidPaletteFor(
        percentage: Float,
        appTheme: AppTheme = AppTheme.STANDARD
    ): FuelLiquidPalette {
        val anchors = liquidAnchorsFor(appTheme)
        val p = clampPercentage(percentage)
        val (start, end) = when {
            p <= 21f -> anchors.reserveStart to anchors.reserveEnd
            p < 27f -> {
                val t = (p - 21f) / 6f
                lerp(anchors.reserveStart, anchors.midStart, t) to lerp(anchors.reserveEnd, anchors.midEnd, t)
            }
            p <= 56f -> anchors.midStart to anchors.midEnd
            p < 62f -> {
                val t = (p - 56f) / 6f
                lerp(anchors.midStart, anchors.fullStart, t) to lerp(anchors.midEnd, anchors.fullEnd, t)
            }
            else -> anchors.fullStart to anchors.fullEnd
        }

        val surfaceHighlight = lerp(end, Color.White, 0.42f)
        val sideWallTint = lerp(start, anchors.wallShadowBase, 0.22f)
        return FuelLiquidPalette(
            startColor = start,
            endColor = end,
            surfaceHighlight = surfaceHighlight,
            sideWallTint = sideWallTint
        )
    }

    fun pumpCounterValue(currentPercentage: Float, basePercentage: Float, rollingLoop: Float): Float {
        val delta = (clampPercentage(currentPercentage) - clampPercentage(basePercentage)).coerceAtLeast(0f)
        val litersFromDelta = delta * 0.5f
        return if (litersFromDelta > 0.05f) {
            litersFromDelta
        } else {
            (rollingLoop * 9.9f)
        }
    }
}

internal data class SceneThemeColors(
    val isDark: Boolean,
    val glassOutline: Color,
    val glassShellTop: Color,
    val glassShellBottom: Color,
    val carBodyMid: Color,
    val nozzleMid: Color
)

internal fun resolveSceneThemeColors(appTheme: AppTheme): SceneThemeColors = when (appTheme) {
    AppTheme.STANDARD -> SceneThemeColors(
        isDark = false,
        glassOutline = Color(0xFF475569),
        glassShellTop = Color(0xFFF8FAFC).copy(alpha = 0.85f),
        glassShellBottom = Color(0xFFCBD5E1).copy(alpha = 0.55f),
        carBodyMid = Color(0xFF28C6B0),
        nozzleMid = Color(0xFF1EB4A3)
    )
    AppTheme.PRINCESS -> SceneThemeColors(
        isDark = false,
        glassOutline = Color(0xFF831843).copy(alpha = 0.72f),
        glassShellTop = Color(0xFFFFF5F8).copy(alpha = 0.88f),
        glassShellBottom = Color(0xFFFBCFE8).copy(alpha = 0.52f),
        carBodyMid = Color(0xFFEC407A),
        nozzleMid = Color(0xFFE91E63)
    )
    AppTheme.YELLOW_OLED -> SceneThemeColors(
        isDark = true,
        glassOutline = Color(0xFFE5E5E5).copy(alpha = 0.65f),
        glassShellTop = Color(0xFF2A2A2A).copy(alpha = 0.70f),
        glassShellBottom = Color(0xFF0A0A0A).copy(alpha = 0.85f),
        carBodyMid = Color(0xFFFFDE03),
        nozzleMid = Color(0xFFFFDE03)
    )
    AppTheme.DARK_BLUE -> SceneThemeColors(
        isDark = true,
        glassOutline = Color(0xFF94A3B8).copy(alpha = 0.68f),
        glassShellTop = Color(0xFF1E293B).copy(alpha = 0.72f),
        glassShellBottom = Color(0xFF0F172A).copy(alpha = 0.88f),
        carBodyMid = Color(0xFF38BDF8),
        nozzleMid = Color(0xFF38BDF8)
    )
}

/**
 * v3 Precision Fuel Cell animation — completely redesigned from scratch:
 * - Calibrated cylindrical glass fuel capsule with dual-layer harmonic waves & specular meniscus.
 * - REFUELING: pressurized overhead pouring arc with animated velocity beads, splash ripples,
 *   aerated rising micro-bubbles, breathing glow halo, and live liters telemetry pill.
 * - DRAINING: bottom siphon vortex with concave wave dip, draining outflow stream & descending
 *   droplets, warning heartbeat halo below 25%, and crisp delta readout.
 * - IDLE: calm breathing meniscus with glass reflection sheen.
 */
@Composable
fun JerrycanAnimation(
    percentage: Float,
    state: FuelAnimationState,
    modifier: Modifier = Modifier,
    targetPercentage: Float = percentage,
    showPercentageLabel: Boolean = true,
    animationDurationMillis: Int = 1600,
    staticProgressOverride: Float? = null
) {
    val tokens = LocalThemeTokens.current
    val appTheme = tokens.appTheme
    val isDark = tokens.isDark
    val sceneColors = remember(appTheme) { resolveSceneThemeColors(appTheme) }
    val anchors = remember(appTheme) { FuelAnimationMath.liquidAnchorsFor(appTheme) }
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 12)

    val clampedStart = FuelAnimationMath.clampPercentage(percentage)
    val clampedTarget = FuelAnimationMath.clampPercentage(targetPercentage)

    var levelGoal by remember(clampedStart, clampedTarget, state) {
        mutableFloatStateOf(
            if (state == FuelAnimationState.IDLE || clampedStart == clampedTarget) clampedTarget else clampedStart
        )
    }
    LaunchedEffect(clampedStart, clampedTarget, state) {
        levelGoal = clampedTarget
    }

    val animatedPercentageRaw by animateFloatAsState(
        targetValue = levelGoal,
        animationSpec = tween(
            durationMillis = if (state == FuelAnimationState.IDLE) 450 else animationDurationMillis,
            easing = FastOutSlowInEasing
        ),
        label = "v3FuelLevel"
    )
    val animatedPercentage = staticProgressOverride?.let {
        clampedStart + (clampedTarget - clampedStart) * it.coerceIn(0f, 1f)
    } ?: animatedPercentageRaw

    val displayLevel = animatedPercentage.roundToInt().coerceIn(0, 100)
    val fillFraction = FuelAnimationMath.normalizeFillFraction(animatedPercentage)
    val palette = FuelAnimationMath.liquidPaletteFor(animatedPercentage, appTheme)

    var lastHapticBucket by remember(clampedStart) { mutableIntStateOf(clampedStart.roundToInt() / 12) }
    LaunchedEffect(displayLevel / 12) {
        if (state != FuelAnimationState.IDLE && staticProgressOverride == null) {
            val bucket = displayLevel / 12
            if (bucket != lastHapticBucket) {
                lastHapticBucket = bucket
                VibrationHelper.tick(context)
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "v3FuelLoop")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val flowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(820, easing = LinearEasing), RepeatMode.Restart),
        label = "flowPhase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val delta = clampedTarget.roundToInt() - clampedStart.roundToInt()
    val effectiveFlowPhase = staticProgressOverride ?: flowPhase
    val effectiveWavePhase = staticProgressOverride?.let { it * 2f * PI.toFloat() } ?: wavePhase
    val effectivePulse = if (staticProgressOverride != null) 0.85f else pulse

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
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val w = size.width
                val h = size.height
                val scale = min(w / 320f, h / 230f)
                val ox = (w - 320f * scale) / 2f
                val oy = (h - 230f * scale) / 2f

                // Ambient glow aura behind capsule
                val auraCenter = Offset(
                    ox + (if (state == FuelAnimationState.REFUELING) 136f else 160f) * scale,
                    oy + 118f * scale
                )
                val auraColor = when {
                    state == FuelAnimationState.DRAINING && animatedPercentage <= 25f -> anchors.reserveStart
                    state == FuelAnimationState.DRAINING -> palette.endColor
                    state == FuelAnimationState.REFUELING -> palette.endColor
                    else -> tokens.primaryAccent
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            auraColor.copy(alpha = (if (state == FuelAnimationState.IDLE) 0.14f else 0.28f) * effectivePulse),
                            Color.Transparent
                        ),
                        center = auraCenter,
                        radius = 122f * scale
                    ),
                    radius = 122f * scale,
                    center = auraCenter
                )

                // Capsule dimensions (shift left cleanly during REFUELING to share stage with the full gas pump)
                val tankW = 104f * scale
                val tankH = 142f * scale
                val tankT = oy + 48f * scale
                val tankL = ox + (if (state == FuelAnimationState.REFUELING) 58f else 108f) * scale
                val tankR = 26f * scale
                val tankPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = tankL,
                            top = tankT,
                            right = tankL + tankW,
                            bottom = tankT + tankH,
                            cornerRadius = CornerRadius(tankR, tankR)
                        )
                    )
                }

                // Ground shadow
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isDark) 0.55f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(tankL + tankW / 2f, tankT + tankH + 14f * scale),
                        radius = 66f * scale
                    ),
                    topLeft = Offset(tankL - 10f * scale, tankT + tankH + 4f * scale),
                    size = Size(tankW + 20f * scale, 22f * scale)
                )

                // Calibrated precision scale ticks on left side of tank
                val tickLabels = listOf("F" to 0f, "¾" to 0.25f, "½" to 0.5f, "¼" to 0.75f, "E" to 1f)
                tickLabels.forEach { (label, frac) ->
                    val y = tankT + 14f * scale + (tankH - 28f * scale) * frac
                    val isReserveTick = frac == 1f
                    drawLine(
                        color = if (isReserveTick) anchors.reserveStart else tokens.textSecondary.copy(alpha = 0.55f),
                        start = Offset(tankL - 14f * scale, y),
                        end = Offset(tankL - 5f * scale, y),
                        strokeWidth = (if (frac == 0f || frac == 0.5f || frac == 1f) 2.2f else 1.4f) * scale,
                        cap = StrokeCap.Round
                    )
                    val measured = textMeasurer.measure(
                        text = label,
                        style = TextStyle(
                            fontSize = (9.5f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isReserveTick) anchors.reserveStart else tokens.textSecondary.copy(alpha = 0.78f)
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(tankL - 28f * scale - measured.size.width / 2f, y - measured.size.height / 2f)
                    )
                }

                // Brushed intake neck cap at top
                drawRoundRect(
                    color = sceneColors.glassOutline.copy(alpha = 0.35f),
                    topLeft = Offset(tankL + tankW * 0.33f, tankT - 12f * scale),
                    size = Size(tankW * 0.34f, 16f * scale),
                    cornerRadius = CornerRadius(6f * scale, 6f * scale)
                )
                drawRoundRect(
                    color = sceneColors.glassOutline,
                    topLeft = Offset(tankL + tankW * 0.33f, tankT - 12f * scale),
                    size = Size(tankW * 0.34f, 16f * scale),
                    cornerRadius = CornerRadius(6f * scale, 6f * scale),
                    style = Stroke(width = 1.8f * scale)
                )

                // Back glass cavity
                drawPath(
                    path = tankPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(sceneColors.glassShellTop, sceneColors.glassShellBottom),
                        startY = tankT,
                        endY = tankT + tankH
                    )
                )

                // Clipped fluid engine
                clipPath(tankPath) {
                    val fillH = tankH * fillFraction
                    val surfaceY = tankT + tankH - fillH
                    val waveAmp = when (state) {
                        FuelAnimationState.REFUELING -> 6.5f * scale
                        FuelAnimationState.DRAINING -> 4.5f * scale
                        FuelAnimationState.IDLE -> 2.4f * scale
                    }

                    if (fillH > 1.5f * scale) {
                        // Back secondary harmonic wave crest
                        val backWave = buildWavePath(
                            left = tankL - 6f * scale,
                            width = tankW + 12f * scale,
                            bottom = tankT + tankH + 6f * scale,
                            surfaceY = surfaceY - 2f * scale,
                            amp = waveAmp * 0.85f,
                            phase = effectiveWavePhase + 1.6f,
                            frequency = 1.6f,
                            drainDip = if (state == FuelAnimationState.DRAINING) 7f * scale else 0f
                        )
                        drawPath(
                            path = backWave,
                            color = palette.startColor.copy(alpha = 0.48f)
                        )

                        // Primary rich fluid body
                        val frontWave = buildWavePath(
                            left = tankL - 6f * scale,
                            width = tankW + 12f * scale,
                            bottom = tankT + tankH + 6f * scale,
                            surfaceY = surfaceY,
                            amp = waveAmp,
                            phase = effectiveWavePhase,
                            frequency = 1.25f,
                            drainDip = if (state == FuelAnimationState.DRAINING) 9f * scale else 0f
                        )
                        drawPath(
                            path = frontWave,
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.endColor, palette.startColor, palette.sideWallTint),
                                startY = surfaceY - waveAmp,
                                endY = tankT + tankH
                            )
                        )

                        // Luminous meniscus top highlight curve
                        val meniscus = buildWaveStrokePath(
                            left = tankL - 2f * scale,
                            width = tankW + 4f * scale,
                            surfaceY = surfaceY,
                            amp = waveAmp,
                            phase = effectiveWavePhase,
                            frequency = 1.25f,
                            drainDip = if (state == FuelAnimationState.DRAINING) 9f * scale else 0f
                        )
                        drawPath(
                            path = meniscus,
                            color = palette.surfaceHighlight.copy(alpha = 0.92f),
                            style = Stroke(width = 2.6f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Aerated rising bubbles when REFUELING
                        if (state == FuelAnimationState.REFUELING) {
                            val bubbleSeeds = listOf(
                                Triple(0.22f, 0.0f, 3.8f),
                                Triple(0.42f, 0.25f, 2.9f),
                                Triple(0.55f, 0.48f, 4.2f),
                                Triple(0.70f, 0.65f, 2.6f),
                                Triple(0.35f, 0.80f, 3.2f),
                                Triple(0.80f, 0.14f, 2.4f)
                            )
                            bubbleSeeds.forEach { (xFrac, phaseOff, rad) ->
                                val t = (effectiveFlowPhase + phaseOff) % 1f
                                val wobble = sin(t * 2f * PI.toFloat() + xFrac * 10f) * 5f * scale
                                val bx = tankL + tankW * xFrac + wobble
                                val by = tankT + tankH - 8f * scale - (fillH - 12f * scale).coerceAtLeast(8f) * t
                                if (by > surfaceY) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.72f * (1f - t * 0.65f)),
                                        radius = rad * scale,
                                        center = Offset(bx, by)
                                    )
                                }
                            }
                        }

                        // Downward vortex droplets when DRAINING
                        if (state == FuelAnimationState.DRAINING) {
                            val drainSeeds = listOf(0.0f, 0.28f, 0.56f, 0.82f)
                            drainSeeds.forEachIndexed { idx, phaseOff ->
                                val t = (effectiveFlowPhase + phaseOff) % 1f
                                val startX = tankL + tankW * (0.28f + idx * 0.14f)
                                val cx = startX + (tankL + tankW * 0.5f - startX) * t
                                val cy = (surfaceY + 4f * scale) + (tankT + tankH - surfaceY) * t
                                drawCircle(
                                    color = palette.surfaceHighlight.copy(alpha = 0.78f * (1f - t * 0.5f)),
                                    radius = (2.8f + (1f - t) * 1.6f) * scale,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }

                    // Internal glass cylindrical side shading
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
                                0.14f to Color.White.copy(alpha = 0.04f),
                                0.84f to Color.Transparent,
                                1f to Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f)
                            ),
                            startX = tankL,
                            endX = tankL + tankW
                        ),
                        topLeft = Offset(tankL, tankT),
                        size = Size(tankW, tankH)
                    )

                    // Crisp front diagonal specular glass reflection
                    drawLine(
                        color = Color.White.copy(alpha = if (isDark) 0.22f else 0.60f),
                        start = Offset(tankL + 16f * scale, tankT + 18f * scale),
                        end = Offset(tankL + 16f * scale, tankT + tankH - 22f * scale),
                        strokeWidth = 4.2f * scale,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (isDark) 0.20f else 0.55f),
                        radius = 2.4f * scale,
                        center = Offset(tankL + 16f * scale, tankT + tankH - 12f * scale)
                    )

                    // Subtle reserve warning banner inside empty tank
                    if (animatedPercentage <= 15f) {
                        val warnColor = anchors.reserveStart.copy(alpha = 0.22f + 0.16f * effectivePulse)
                        drawRect(
                            color = warnColor,
                            topLeft = Offset(tankL, tankT + tankH - 26f * scale),
                            size = Size(tankW, 26f * scale)
                        )
                    }
                }

                // Crisp outer glass shell frame
                drawPath(
                    path = tankPath,
                    color = if (state == FuelAnimationState.DRAINING && animatedPercentage <= 22f) {
                        lerp(sceneColors.glassOutline, anchors.reserveStart, effectivePulse)
                    } else {
                        sceneColors.glassOutline
                    },
                    style = Stroke(width = 2.2f * scale)
                )

                // =========================================================================
                // REFUELING OVERLAY: Modern Gas Pump Dispenser + Flexible Hose + Pistol Nozzle
                // =========================================================================
                if (state == FuelAnimationState.REFUELING) {
                    val pumpX = ox + 220f * scale
                    val pumpW = 66f * scale
                    val pumpTop = oy + 58f * scale
                    val pumpBottom = tankT + tankH
                    val mouth = Offset(tankL + tankW / 2f, tankT - 8f * scale)
                    val spoutTip = Offset(mouth.x, tankT - 2f * scale)
                    val nozzleRear = Offset(mouth.x + 50f * scale, oy + 18f * scale)
                    val hosePort = Offset(pumpX + 2f * scale, pumpTop + 86f * scale)

                    // 1. Modern Gas Station Dispenser Cabinet
                    drawModernFuelDispenser(
                        left = pumpX,
                        top = pumpTop,
                        width = pumpW,
                        bottom = pumpBottom,
                        accent = palette.endColor,
                        accentDark = palette.startColor,
                        outline = sceneColors.glassOutline,
                        isDark = isDark,
                        cardBg = tokens.cardBackground,
                        subtleBg = tokens.subtleSurface,
                        flowPhase = effectiveFlowPhase,
                        pulse = effectivePulse,
                        scale = scale
                    )

                    // 2. Curved Flexible Rubber Hose from Dispenser Port to Pistol Grip
                    val hosePath = Path().apply {
                        moveTo(hosePort.x, hosePort.y)
                        cubicTo(
                            hosePort.x - 36f * scale, hosePort.y + 42f * scale,
                            nozzleRear.x + 42f * scale, nozzleRear.y + 92f * scale,
                            nozzleRear.x + 28f * scale, nozzleRear.y + 18f * scale
                        )
                        quadraticTo(
                            nozzleRear.x + 18f * scale, nozzleRear.y + 4f * scale,
                            nozzleRear.x, nozzleRear.y
                        )
                    }
                    // Outer dark rubber hose
                    drawPath(
                        path = hosePath,
                        color = if (isDark) Color(0xFF0A0F18) else Color(0xFF1E293B),
                        style = Stroke(width = 9.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Mid matte hose body
                    drawPath(
                        path = hosePath,
                        color = if (isDark) Color(0xFF334155) else Color(0xFF475569),
                        style = Stroke(width = 6.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Subtle animated flow pulse travelling up the hose
                    drawPath(
                        path = hosePath,
                        color = palette.endColor.copy(alpha = 0.45f),
                        style = Stroke(
                            width = 2.4f * scale,
                            cap = StrokeCap.Round,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                intervals = floatArrayOf(12f * scale, 18f * scale),
                                phase = effectiveFlowPhase * 30f * scale
                            )
                        )
                    )

                    // 3. Sculpted Ergonomic Pistol Nozzle positioned cleanly above Tank Mouth
                    drawSculptedFuelNozzle(
                        mouth = mouth,
                        rear = nozzleRear,
                        nozzleAccent = palette.endColor,
                        nozzleDark = palette.startColor,
                        outline = sceneColors.glassOutline,
                        isDark = isDark,
                        pulse = effectivePulse,
                        scale = scale
                    )

                    // 4. Pressurized Pouring Liquid Stream straight into the liquid surface
                    val liquidSurfaceY = (tankT + tankH - tankH * fillFraction).coerceIn(tankT + 8f * scale, tankT + tankH - 4f * scale)
                    // Soft stream glow
                    drawLine(
                        color = palette.endColor.copy(alpha = 0.35f),
                        start = spoutTip,
                        end = Offset(mouth.x, liquidSurfaceY),
                        strokeWidth = 10f * scale,
                        cap = StrokeCap.Round
                    )
                    // Solid stream core
                    drawLine(
                        color = palette.endColor,
                        start = spoutTip,
                        end = Offset(mouth.x, liquidSurfaceY),
                        strokeWidth = 5.4f * scale,
                        cap = StrokeCap.Round
                    )

                    // Travelling luminous velocity droplets inside stream
                    for (i in 0..3) {
                        val t = (effectiveFlowPhase + i * 0.25f) % 1f
                        val dy = spoutTip.y + (liquidSurfaceY - spoutTip.y) * t
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = 2.3f * scale,
                            center = Offset(mouth.x, dy)
                        )
                    }

                    // Impact ripple ellipse & splashing crown droplets at wave surface
                    val rippleT = effectiveFlowPhase % 1f
                    drawOval(
                        color = palette.surfaceHighlight.copy(alpha = (1f - rippleT) * 0.85f),
                        topLeft = Offset(mouth.x - (6f + 16f * rippleT) * scale, liquidSurfaceY - (2f + 3f * rippleT) * scale),
                        size = Size((12f + 32f * rippleT) * scale, (4f + 6f * rippleT) * scale),
                        style = Stroke(width = 1.6f * scale)
                    )
                    for (dir in listOf(-1f, 1f)) {
                        val splashT = (effectiveFlowPhase * 1.35f + if (dir > 0) 0.22f else 0f) % 1f
                        val sx = mouth.x + dir * (9f + 22f * splashT) * scale
                        val sy = liquidSurfaceY - sin(splashT * PI.toFloat()) * 15f * scale
                        drawCircle(
                            color = palette.surfaceHighlight.copy(alpha = 1f - splashT),
                            radius = (3.2f - 1.4f * splashT) * scale,
                            center = Offset(sx, sy)
                        )
                    }
                }

                // =========================================================================
                // DRAINING / EMPTY OVERLAY: Bottom Siphon Outflow + Falling Droplets
                // =========================================================================
                if (state == FuelAnimationState.DRAINING) {
                    val outletTop = Offset(tankL + tankW / 2f, tankT + tankH)
                    val outletBot = Offset(outletTop.x, tankT + tankH + 28f * scale)
                    val drainColor = if (animatedPercentage <= 25f) anchors.reserveStart else palette.startColor

                    // Bottom siphon spout
                    drawRoundRect(
                        color = sceneColors.glassOutline,
                        topLeft = Offset(outletTop.x - 10f * scale, outletTop.y - 2f * scale),
                        size = Size(20f * scale, 10f * scale),
                        cornerRadius = CornerRadius(3f * scale, 3f * scale)
                    )

                    // Outflow stream
                    drawLine(
                        color = drainColor.copy(alpha = 0.35f),
                        start = outletTop.copy(y = outletTop.y + 6f * scale),
                        end = outletBot,
                        strokeWidth = 9f * scale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = drainColor,
                        start = outletTop.copy(y = outletTop.y + 6f * scale),
                        end = outletBot,
                        strokeWidth = 4.5f * scale,
                        cap = StrokeCap.Round
                    )

                    // Falling droplet beads disappearing below outlet
                    for (i in 0..2) {
                        val t = (effectiveFlowPhase + i * 0.33f) % 1f
                        val dy = outletTop.y + 8f * scale + t * 28f * scale
                        val rad = (4.2f * (1f - t * 0.45f)) * scale
                        drawCircle(
                            color = drainColor.copy(alpha = 1f - t),
                            radius = rad,
                            center = Offset(outletTop.x, dy)
                        )
                    }

                    // Animated downward chevron indicators on right side
                    for (i in 0..2) {
                        val t = (effectiveFlowPhase + i * 0.33f) % 1f
                        val cy = tankT + 38f * scale + t * 76f * scale
                        val cx = ox + 252f * scale
                        val a = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                        drawLine(
                            color = drainColor.copy(alpha = a),
                            start = Offset(cx - 8f * scale, cy - 5f * scale),
                            end = Offset(cx, cy + 3f * scale),
                            strokeWidth = 2.8f * scale,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = drainColor.copy(alpha = a),
                            start = Offset(cx + 8f * scale, cy - 5f * scale),
                            end = Offset(cx, cy + 3f * scale),
                            strokeWidth = 2.8f * scale,
                            cap = StrokeCap.Round
                        )
                    }

                    // Low fuel warning chip when <= 25%
                    if (animatedPercentage <= 25f) {
                        drawTelemetryChip(
                            textMeasurer = textMeasurer,
                            label = "LOW",
                            center = Offset(ox + 264f * scale, oy + 162f * scale),
                            accent = anchors.reserveStart,
                            bg = tokens.cardBackground,
                            scale = scale * 0.86f
                        )
                    }
                }

                // Subtle idle floating percentage indicator dot right on tank side
                if (state == FuelAnimationState.IDLE) {
                    val y = tankT + tankH - tankH * fillFraction
                    drawCircle(
                        color = palette.endColor,
                        radius = 4f * scale,
                        center = Offset(tankL + tankW + 14f * scale, y.coerceIn(tankT + 8f * scale, tankT + tankH - 8f * scale))
                    )
                    drawLine(
                        color = palette.endColor.copy(alpha = 0.5f),
                        start = Offset(tankL + tankW + 4f * scale, y.coerceIn(tankT + 8f * scale, tankT + tankH - 8f * scale)),
                        end = Offset(tankL + tankW + 14f * scale, y.coerceIn(tankT + 8f * scale, tankT + tankH - 8f * scale)),
                        strokeWidth = 1.6f * scale,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (showPercentageLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.startColor, palette.endColor)))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$displayLevel%",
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
                    val badgeColor = if (isPositive) {
                        if (isDark) anchors.fullEnd else anchors.fullStart
                    } else {
                        anchors.reserveStart
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPositive) "▲ +$delta%" else "▼ $delta%",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun buildWavePath(
    left: Float,
    width: Float,
    bottom: Float,
    surfaceY: Float,
    amp: Float,
    phase: Float,
    frequency: Float,
    drainDip: Float
): Path = Path().apply {
    val steps = 28
    moveTo(left, bottom)
    for (i in 0..steps) {
        val f = i.toFloat() / steps
        val x = left + width * f
        val dip = if (drainDip > 0f) sin(f * PI.toFloat()) * drainDip else 0f
        val y = surfaceY + sin(phase + f * 2f * PI.toFloat() * frequency) * amp + dip
        lineTo(x, y)
    }
    lineTo(left + width, bottom)
    close()
}

private fun buildWaveStrokePath(
    left: Float,
    width: Float,
    surfaceY: Float,
    amp: Float,
    phase: Float,
    frequency: Float,
    drainDip: Float
): Path = Path().apply {
    val steps = 28
    for (i in 0..steps) {
        val f = i.toFloat() / steps
        val x = left + width * f
        val dip = if (drainDip > 0f) sin(f * PI.toFloat()) * drainDip else 0f
        val y = surfaceY + sin(phase + f * 2f * PI.toFloat() * frequency) * amp + dip
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
}

private fun DrawScope.drawModernFuelDispenser(
    left: Float,
    top: Float,
    width: Float,
    bottom: Float,
    accent: Color,
    accentDark: Color,
    outline: Color,
    isDark: Boolean,
    cardBg: Color,
    subtleBg: Color,
    flowPhase: Float,
    pulse: Float,
    scale: Float
) {
    val bodyHeight = bottom - top - 12f * scale
    val bodyBottom = top + bodyHeight

    // Ground shadow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = if (isDark) 0.52f else 0.14f), Color.Transparent),
            center = Offset(left + width / 2f, bottom + 10f * scale),
            radius = width * 0.72f
        ),
        topLeft = Offset(left - 10f * scale, bottom + 2f * scale),
        size = Size(width + 20f * scale, 18f * scale)
    )

    // Left nozzle holster port bracket
    drawRoundRect(
        color = if (isDark) Color(0xFF334155) else Color(0xFF64748B),
        topLeft = Offset(left - 6f * scale, top + 78f * scale),
        size = Size(10f * scale, 16f * scale),
        cornerRadius = CornerRadius(4f * scale, 4f * scale)
    )

    // Main cabinet body with sleek vertical depth shading
    val cabinetPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = left,
                top = top,
                right = left + width,
                bottom = bodyBottom + 6f * scale,
                topLeftCornerRadius = CornerRadius(14f * scale, 14f * scale),
                topRightCornerRadius = CornerRadius(14f * scale, 14f * scale),
                bottomLeftCornerRadius = CornerRadius(4f * scale, 4f * scale),
                bottomRightCornerRadius = CornerRadius(4f * scale, 4f * scale)
            )
        )
    }
    drawPath(
        path = cabinetPath,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to if (isDark) Color(0xFF283244) else Color.White,
                0.72f to if (isDark) Color(0xFF1C2433) else subtleBg,
                1f to if (isDark) Color(0xFF111722) else Color(0xFFCBD5E1)
            ),
            startX = left,
            endX = left + width
        )
    )

    // Accent side stripe wrapping right bevel
    clipPath(cabinetPath) {
        drawRect(
            brush = Brush.verticalGradient(listOf(accent, accentDark)),
            topLeft = Offset(left, top),
            size = Size(width, 20f * scale)
        )
        // Subtle vertical specular highlight on cabinet
        drawRect(
            color = Color.White.copy(alpha = if (isDark) 0.08f else 0.55f),
            topLeft = Offset(left + 7f * scale, top + 24f * scale),
            size = Size(6f * scale, bodyHeight - 28f * scale)
        )
    }

    // Glowing LED status bar under top canopy
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f + 0.35f * pulse),
        topLeft = Offset(left + 12f * scale, top + 8f * scale),
        size = Size(width - 24f * scale, 4f * scale),
        cornerRadius = CornerRadius(2f * scale, 2f * scale)
    )

    // Outer cabinet border
    drawPath(
        path = cabinetPath,
        color = outline,
        style = Stroke(width = 2f * scale)
    )

    // Recessed dark LCD display panel (animated flowing bars, NO liters text!)
    val lcdL = left + 10f * scale
    val lcdT = top + 28f * scale
    val lcdW = width - 20f * scale
    val lcdH = 34f * scale
    drawRoundRect(
        color = if (isDark) Color(0xFF060A10) else Color(0xFF0F172A),
        topLeft = Offset(lcdL, lcdT),
        size = Size(lcdW, lcdH),
        cornerRadius = CornerRadius(6f * scale, 6f * scale)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(lcdL, lcdT),
        size = Size(lcdW, lcdH),
        cornerRadius = CornerRadius(6f * scale, 6f * scale),
        style = Stroke(width = 1.2f * scale)
    )
    // 5 animated backlit telemetry bars sweeping left -> right
    val barCount = 5
    val barGap = 4f * scale
    val innerPad = 6f * scale
    val barW = (lcdW - innerPad * 2f - barGap * (barCount - 1)) / barCount
    val activePos = flowPhase * (barCount + 1)
    for (i in 0 until barCount) {
        val dist = kotlin.math.abs(activePos - i)
        val alpha = (1f - dist * 0.38f).coerceIn(0.22f, 1f)
        val bh = (8f + i * 3.2f) * scale
        drawRoundRect(
            color = accent.copy(alpha = alpha),
            topLeft = Offset(lcdL + innerPad + i * (barW + barGap), lcdT + lcdH - 6f * scale - bh),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(2f * scale, 2f * scale)
        )
    }

    // Minimal decorative panel line + stylized fuel drop emblem
    val dropCx = left + width / 2f
    val dropCy = top + 90f * scale
    drawCircle(
        color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
        radius = 12f * scale,
        center = Offset(dropCx, dropCy)
    )
    val dropPath = Path().apply {
        moveTo(dropCx, dropCy - 7f * scale)
        cubicTo(dropCx + 6f * scale, dropCy, dropCx + 6f * scale, dropCy + 6f * scale, dropCx, dropCy + 6f * scale)
        cubicTo(dropCx - 6f * scale, dropCy + 6f * scale, dropCx - 6f * scale, dropCy, dropCx, dropCy - 7f * scale)
        close()
    }
    drawPath(dropPath, accent)

    // Lower dispenser accent strip
    drawRoundRect(
        color = accent.copy(alpha = 0.28f),
        topLeft = Offset(left + 12f * scale, bodyBottom - 16f * scale),
        size = Size(width - 24f * scale, 5f * scale),
        cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale)
    )

    // Weighted bevelled plinth base
    val plinthTop = bodyBottom + 1f * scale
    drawRoundRect(
        color = if (isDark) Color(0xFF334155) else Color(0xFF64748B),
        topLeft = Offset(left - 6f * scale, plinthTop),
        size = Size(width + 12f * scale, 11f * scale),
        cornerRadius = CornerRadius(4f * scale, 4f * scale)
    )
    drawRoundRect(
        color = cardBg.copy(alpha = 0.22f),
        topLeft = Offset(left - 5f * scale, plinthTop + 1f * scale),
        size = Size(width + 10f * scale, 3f * scale),
        cornerRadius = CornerRadius(2f * scale, 2f * scale)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(left - 6f * scale, plinthTop),
        size = Size(width + 12f * scale, 11f * scale),
        cornerRadius = CornerRadius(4f * scale, 4f * scale),
        style = Stroke(width = 1.6f * scale)
    )
}

private fun DrawScope.drawSculptedFuelNozzle(
    mouth: Offset,
    rear: Offset,
    nozzleAccent: Color,
    nozzleDark: Color,
    outline: Color,
    isDark: Boolean,
    pulse: Float,
    scale: Float
) {
    val elbow = Offset(mouth.x + 8f * scale, mouth.y - 22f * scale)

    // Brushed metallic steel spout barrel entering tank mouth
    drawLine(
        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
        start = elbow,
        end = Offset(mouth.x, mouth.y + 4f * scale),
        strokeWidth = 8.5f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(elbow.x - 1.5f * scale, elbow.y),
        end = Offset(mouth.x - 1.5f * scale, mouth.y + 2f * scale),
        strokeWidth = 2f * scale,
        cap = StrokeCap.Round
    )

    // Ergonomic trigger guard loop underneath nozzle body
    val guardPath = Path().apply {
        moveTo(elbow.x + 4f * scale, elbow.y + 4f * scale)
        lineTo(rear.x - 12f * scale, rear.y + 16f * scale)
        lineTo(rear.x - 2f * scale, rear.y + 14f * scale)
        lineTo(rear.x + 2f * scale, rear.y + 4f * scale)
    }
    drawPath(
        path = guardPath,
        color = if (isDark) Color(0xFF1E293B) else Color(0xFF334155),
        style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Micro squeezing trigger lever
    val squeeze = pulse * 1.4f * scale
    drawLine(
        color = nozzleAccent,
        start = Offset(elbow.x + 12f * scale, elbow.y + 2f * scale),
        end = Offset(rear.x - 14f * scale, rear.y + 10f * scale - squeeze),
        strokeWidth = 3f * scale,
        cap = StrokeCap.Round
    )

    // Colored molded pistol shroud body
    val bodyPath = Path().apply {
        moveTo(elbow.x - 4f * scale, elbow.y - 4f * scale)
        lineTo(rear.x - 2f * scale, rear.y - 10f * scale)
        lineTo(rear.x + 6f * scale, rear.y + 2f * scale)
        lineTo(elbow.x + 8f * scale, elbow.y + 8f * scale)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(listOf(nozzleAccent, nozzleDark))
    )
    // Top specular highlight ridge
    drawLine(
        color = Color.White.copy(alpha = 0.6f),
        start = Offset(elbow.x + 2f * scale, elbow.y - 3f * scale),
        end = Offset(rear.x - 4f * scale, rear.y - 7f * scale),
        strokeWidth = 2f * scale,
        cap = StrokeCap.Round
    )
    drawPath(
        path = bodyPath,
        color = outline,
        style = Stroke(width = 1.6f * scale, join = StrokeJoin.Round)
    )

    // Brass collar coupling where flexible hose attaches to nozzle grip
    drawCircle(
        color = if (isDark) Color(0xFF64748B) else Color(0xFF475569),
        radius = 5.5f * scale,
        center = rear
    )
    drawCircle(
        color = outline,
        radius = 5.5f * scale,
        center = rear,
        style = Stroke(width = 1.4f * scale)
    )
}

private fun DrawScope.drawTelemetryChip(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    label: String,
    center: Offset,
    accent: Color,
    bg: Color,
    scale: Float
) {
    val layout = textMeasurer.measure(
        text = label,
        style = TextStyle(
            fontSize = (11f * scale).sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            fontFeatureSettings = "tnum"
        )
    )
    val padX = 9f * scale
    val padY = 5f * scale
    val chipW = layout.size.width + padX * 2f
    val chipH = layout.size.height + padY * 2f
    val tl = Offset(center.x - chipW / 2f, center.y - chipH / 2f)
    drawRoundRect(
        color = bg.copy(alpha = 0.94f),
        topLeft = tl,
        size = Size(chipW, chipH),
        cornerRadius = CornerRadius(chipH / 2f, chipH / 2f)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.55f),
        topLeft = tl,
        size = Size(chipW, chipH),
        cornerRadius = CornerRadius(chipH / 2f, chipH / 2f),
        style = Stroke(width = 1.4f * scale)
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(tl.x + padX, tl.y + padY)
    )
}
