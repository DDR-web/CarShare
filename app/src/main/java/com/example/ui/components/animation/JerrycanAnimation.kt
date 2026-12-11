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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTheme
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.theme.CarShareTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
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

/**
 * Resolved gradient color palette for the fuel liquid inside the translucent jerrycan.
 */
data class FuelLiquidPalette(
    val startColor: Color,
    val endColor: Color,
    val surfaceHighlight: Color,
    val sideWallTint: Color
)

/**
 * Anchor colors for the three fuel liquid bands of an [AppTheme].
 */
data class FuelThemeAnchors(
    val fullStart: Color,
    val fullEnd: Color,
    val midStart: Color,
    val midEnd: Color,
    val reserveStart: Color,
    val reserveEnd: Color,
    val wallShadowBase: Color
)

/**
 * Pure math and color interpolation helpers for [JerrycanAnimation].
 */
object FuelAnimationMath {
    // Standard theme default anchors (60%-100%: Emerald-to-Cyan, 25%-59%: Amber-to-Emerald, 0%-24%: Coral-to-Orange)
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

    /**
     * Smoothly interpolates the fuel gradient across reserve (0-24%), mid (25-59%),
     * and full (60-100%) ranges adapted to the active [appTheme].
     */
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

    /**
     * Computes a rolling counter value (in 0.0..50.0 liters scale) for the gas pump display.
     */
    fun pumpCounterValue(currentPercentage: Float, basePercentage: Float, rollingLoop: Float): Float {
        val delta = (clampPercentage(currentPercentage) - clampPercentage(basePercentage)).coerceAtLeast(0f)
        val litersFromDelta = delta * 0.5f
        return if (litersFromDelta > 0.05f) {
            litersFromDelta
        } else {
            // Keep odometer visibly alive during continuous preview/steady-state refueling
            (rollingLoop * 9.9f)
        }
    }
}

internal data class SceneThemeColors(
    val isDark: Boolean,
    val glassOutline: Color,
    val glassShellTop: Color,
    val glassShellBottom: Color,
    val glassSideTint: Color,
    val glassHighlight: Color,
    val glassEmbossStroke: Color,
    val glassEmbossHighlight: Color,
    val glassInnerDepth: Color,
    val glassEmbossFill: Color,
    val groundShadow: Color,
    val whitePaint: Color,
    val whitePaintShadow: Color,
    val structureOutline: Color,
    val darkSlate: Color,
    val midSlate: Color,
    val glassWindowTop: Color,
    val glassWindowBottom: Color,
    val smokeFill: Color,
    val smokeRim: Color,
    val roadStreak: Color,
    val spoutThroat: Color,
    val carBodyLight: Color,
    val carBodyMid: Color,
    val carBodyDark: Color,
    val carChinTop: Color,
    val carChinBottom: Color,
    val carRockerShadow: Color,
    val carMirror: Color,
    val pumpWaveTop: Color,
    val pumpWaveBottom: Color,
    val miniNozzle: Color,
    val consoleButton: Color,
    val nozzleLight: Color,
    val nozzleMid: Color,
    val nozzleDark: Color,
    val nozzleHighlight: Color,
    val arcStart: Color,
    val arcEnd: Color,
    val arcBead: Color,
    val sparkleLight: Color,
    val sparkleMid: Color,
    val dropletAccent: Color
)

internal fun resolveSceneThemeColors(appTheme: AppTheme): SceneThemeColors = when (appTheme) {
    AppTheme.STANDARD -> SceneThemeColors(
        isDark = false,
        glassOutline = Color(0xFF4F6478),
        glassShellTop = Color(0xFFF3F8FC).copy(alpha = 0.72f),
        glassShellBottom = Color(0xFFBFD3E3).copy(alpha = 0.62f),
        glassSideTint = Color(0xFFD5E3EE).copy(alpha = 0.68f),
        glassHighlight = Color.White.copy(alpha = 0.78f),
        glassEmbossStroke = Color(0xFF536B80).copy(alpha = 0.78f),
        glassEmbossHighlight = Color.White.copy(alpha = 0.72f),
        glassInnerDepth = Color(0xFFAEC5D8).copy(alpha = 0.14f),
        glassEmbossFill = Color(0xFF7FA0BA).copy(alpha = 0.16f),
        groundShadow = Color(0xFF1F3042).copy(alpha = 0.13f),
        whitePaint = Color(0xFFF6F9FC),
        whitePaintShadow = Color(0xFFCFDCE7),
        structureOutline = Color(0xFF3A4E5F),
        darkSlate = Color(0xFF334351),
        midSlate = Color(0xFF546879),
        glassWindowTop = Color(0xFF6B869C),
        glassWindowBottom = Color(0xFF3F566A),
        smokeFill = Color(0xFFE6EEF4),
        smokeRim = Color(0xFF9EB3C5),
        roadStreak = Color(0xFF95AABA).copy(alpha = 0.45f),
        spoutThroat = Color(0xFF1F4D57),
        carBodyLight = Color(0xFF7AF2D8),
        carBodyMid = Color(0xFF28C6B0),
        carBodyDark = Color(0xFF15948A),
        carChinTop = Color(0xFF5AE8CC),
        carChinBottom = Color(0xFF1AA698),
        carRockerShadow = Color(0xFF0E6E68),
        carMirror = Color(0xFF45DFC2),
        pumpWaveTop = Color(0xFF34C9B8),
        pumpWaveBottom = Color(0xFF179287),
        miniNozzle = Color(0xFF20B2A4),
        consoleButton = Color(0xFF28C9B7),
        nozzleLight = Color(0xFF4BE2C8),
        nozzleMid = Color(0xFF1EB4A3),
        nozzleDark = Color(0xFF137F77),
        nozzleHighlight = Color(0xFFA7F7E8),
        arcStart = Color(0xFF28B8A6),
        arcEnd = Color(0xFF4AD9C7),
        arcBead = Color(0xFF00C9B7),
        sparkleLight = Color(0xFF4AD3C1),
        sparkleMid = Color(0xFF28B8A6),
        dropletAccent = Color(0xFF39D4C2)
    )
    AppTheme.PRINCESS -> SceneThemeColors(
        isDark = false,
        glassOutline = Color(0xFF735362),
        glassShellTop = Color(0xFFFFF7FA).copy(alpha = 0.78f),
        glassShellBottom = Color(0xFFEBC8D7).copy(alpha = 0.62f),
        glassSideTint = Color(0xFFF4D7E4).copy(alpha = 0.68f),
        glassHighlight = Color.White.copy(alpha = 0.82f),
        glassEmbossStroke = Color(0xFF7D5B6B).copy(alpha = 0.72f),
        glassEmbossHighlight = Color.White.copy(alpha = 0.76f),
        glassInnerDepth = Color(0xFFD9B2C3).copy(alpha = 0.16f),
        glassEmbossFill = Color(0xFFB08598).copy(alpha = 0.14f),
        groundShadow = Color(0xFF4A1D33).copy(alpha = 0.13f),
        whitePaint = Color(0xFFFFFBFD),
        whitePaintShadow = Color(0xFFEAD8E0),
        structureOutline = Color(0xFF5C3D4C),
        darkSlate = Color(0xFF462E3A),
        midSlate = Color(0xFF6D4E5D),
        glassWindowTop = Color(0xFF8F6A7B),
        glassWindowBottom = Color(0xFF5B3E4C),
        smokeFill = Color(0xFFF7E8EF),
        smokeRim = Color(0xFFC9A4B5),
        roadStreak = Color(0xFFC49CAE).copy(alpha = 0.45f),
        spoutThroat = Color(0xFF5E1D38),
        carBodyLight = Color(0xFFFFA6C9),
        carBodyMid = Color(0xFFEC407A),
        carBodyDark = Color(0xFFAD1457),
        carChinTop = Color(0xFFFF80AB),
        carChinBottom = Color(0xFFD81B60),
        carRockerShadow = Color(0xFF7B1142),
        carMirror = Color(0xFFFF70A6),
        pumpWaveTop = Color(0xFFF06292),
        pumpWaveBottom = Color(0xFFC2185B),
        miniNozzle = Color(0xFFD81B60),
        consoleButton = Color(0xFFEC407A),
        nozzleLight = Color(0xFFFF85B3),
        nozzleMid = Color(0xFFE91E63),
        nozzleDark = Color(0xFFA8124B),
        nozzleHighlight = Color(0xFFFFD6E6),
        arcStart = Color(0xFFE91E63),
        arcEnd = Color(0xFFFF80AB),
        arcBead = Color(0xFFF06292),
        sparkleLight = Color(0xFFF06292),
        sparkleMid = Color(0xFFE91E63),
        dropletAccent = Color(0xFFFF6FA5)
    )
    AppTheme.YELLOW_OLED -> SceneThemeColors(
        isDark = true,
        glassOutline = Color(0xFFB4B4B4),
        glassShellTop = Color(0xFFE8E8E8).copy(alpha = 0.22f),
        glassShellBottom = Color(0xFF7A7A7A).copy(alpha = 0.26f),
        glassSideTint = Color(0xFFA0A0A0).copy(alpha = 0.22f),
        glassHighlight = Color.White.copy(alpha = 0.44f),
        glassEmbossStroke = Color(0xFF363636).copy(alpha = 0.70f),
        glassEmbossHighlight = Color(0xFFF2F2F2).copy(alpha = 0.42f),
        glassInnerDepth = Color(0xFF0D0D0D).copy(alpha = 0.30f),
        glassEmbossFill = Color(0xFFDCDCDC).copy(alpha = 0.10f),
        groundShadow = Color.Black.copy(alpha = 0.56f),
        whitePaint = Color(0xFFEDEDED),
        whitePaintShadow = Color(0xFFBDBDBD),
        structureOutline = Color(0xFF9A9A9A),
        darkSlate = Color(0xFF242424),
        midSlate = Color(0xFF404040),
        glassWindowTop = Color(0xFF666666),
        glassWindowBottom = Color(0xFF333333),
        smokeFill = Color(0xFFC8C8C8),
        smokeRim = Color(0xFF8C8C8C),
        roadStreak = Color(0xFF9A9A9A).copy(alpha = 0.36f),
        spoutThroat = Color(0xFF42360A),
        carBodyLight = Color(0xFFFFF275),
        carBodyMid = Color(0xFFFFDE03),
        carBodyDark = Color(0xFFC79500),
        carChinTop = Color(0xFFFFE94D),
        carChinBottom = Color(0xFFD4A100),
        carRockerShadow = Color(0xFF7A5900),
        carMirror = Color(0xFFFFE63B),
        pumpWaveTop = Color(0xFFFFE135),
        pumpWaveBottom = Color(0xFFC49200),
        miniNozzle = Color(0xFFE6BE00),
        consoleButton = Color(0xFFFFDE03),
        nozzleLight = Color(0xFFFFF176),
        nozzleMid = Color(0xFFFFDE03),
        nozzleDark = Color(0xFFB88600),
        nozzleHighlight = Color(0xFFFFFBD1),
        arcStart = Color(0xFFF5C400),
        arcEnd = Color(0xFFFFF066),
        arcBead = Color(0xFFFFDE03),
        sparkleLight = Color(0xFFFFF066),
        sparkleMid = Color(0xFFFFDE03),
        dropletAccent = Color(0xFFFFE63B)
    )
    AppTheme.DARK_BLUE -> SceneThemeColors(
        isDark = true,
        glassOutline = Color(0xFF8FA8BE),
        glassShellTop = Color(0xFFBBD3E8).copy(alpha = 0.22f),
        glassShellBottom = Color(0xFF6B8AA6).copy(alpha = 0.28f),
        glassSideTint = Color(0xFF8CA8C2).copy(alpha = 0.24f),
        glassHighlight = Color.White.copy(alpha = 0.42f),
        glassEmbossStroke = Color(0xFF283A4B).copy(alpha = 0.65f),
        glassEmbossHighlight = Color(0xFFE3F1FC).copy(alpha = 0.44f),
        glassInnerDepth = Color(0xFF0E1B26).copy(alpha = 0.25f),
        glassEmbossFill = Color(0xFFCCE3F5).copy(alpha = 0.10f),
        groundShadow = Color.Black.copy(alpha = 0.46f),
        whitePaint = Color(0xFFE4ECF4),
        whitePaintShadow = Color(0xFFB6C6D6),
        structureOutline = Color(0xFF7B93A9),
        darkSlate = Color(0xFF2B3946),
        midSlate = Color(0xFF475B6D),
        glassWindowTop = Color(0xFF64829A),
        glassWindowBottom = Color(0xFF394F63),
        smokeFill = Color(0xFFC9D8E6),
        smokeRim = Color(0xFF8FA5B8),
        roadStreak = Color(0xFF8CA5BA).copy(alpha = 0.36f),
        spoutThroat = Color(0xFF123652),
        carBodyLight = Color(0xFF7DD3FC),
        carBodyMid = Color(0xFF38BDF8),
        carBodyDark = Color(0xFF0284C7),
        carChinTop = Color(0xFF60C5FA),
        carChinBottom = Color(0xFF0369A1),
        carRockerShadow = Color(0xFF0C4A6E),
        carMirror = Color(0xFF56CCF2),
        pumpWaveTop = Color(0xFF38BDF8),
        pumpWaveBottom = Color(0xFF0284C7),
        miniNozzle = Color(0xFF0EA5E9),
        consoleButton = Color(0xFF38BDF8),
        nozzleLight = Color(0xFF7DD3FC),
        nozzleMid = Color(0xFF38BDF8),
        nozzleDark = Color(0xFF0284C7),
        nozzleHighlight = Color(0xFFBAE6FD),
        arcStart = Color(0xFF0EA5E9),
        arcEnd = Color(0xFF7DD3FC),
        arcBead = Color(0xFF38BDF8),
        sparkleLight = Color(0xFF7DD3FC),
        sparkleMid = Color(0xFF38BDF8),
        dropletAccent = Color(0xFF56CCF2)
    )
}

/**
 * Interactive, 60fps Jetpack Compose Canvas fuel animation component inspired by translucent
 * glassmorphic jerrycan telemetry:
 * - [FuelAnimationState.DRAINING]: driving teal hatchback with spinning alloy wheels, subtle body
 *   bounce, continuous exhaust smoke puffs, and a flowing dashed energy arc.
 * - [FuelAnimationState.REFUELING]: isometric gas pump with rolling counter digits, curved hose,
 *   inserted teal nozzle, pouring liquid stream, active surface splashes, and rising bubbles.
 * - [FuelAnimationState.IDLE]: centered translucent frosted-glass jerrycan resting calmly with
 *   a gentle surface wave ripple.
 *
 * @param percentage Starting or current fuel level in `0f..100f`.
 * @param state Active animation scene state ([FuelAnimationState]).
 * @param modifier Layout modifier for the component.
 * @param targetPercentage Target fuel level in `0f..100f` to animate smoothly toward.
 * @param showPercentageLabel Whether to display the animated percentage readout and delta pill below.
 * @param animationDurationMillis Duration of the smooth level fill/drain transition.
 */
@Composable
fun JerrycanAnimation(
    percentage: Float,
    state: FuelAnimationState,
    modifier: Modifier = Modifier,
    targetPercentage: Float = percentage,
    showPercentageLabel: Boolean = true,
    animationDurationMillis: Int = 1600
) {
    val tokens = LocalThemeTokens.current
    val appTheme = tokens.appTheme
    val isDark = tokens.isDark
    val sceneColors = remember(appTheme) { resolveSceneThemeColors(appTheme) }
    val themeAnchors = remember(appTheme) { FuelAnimationMath.liquidAnchorsFor(appTheme) }
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 16)

    val clampedStart = FuelAnimationMath.clampPercentage(percentage)
    val clampedTarget = FuelAnimationMath.clampPercentage(targetPercentage)

    var levelGoal by remember(clampedStart, clampedTarget, state) {
        mutableFloatStateOf(
            if (state == FuelAnimationState.IDLE || clampedStart == clampedTarget) {
                clampedTarget
            } else {
                clampedStart
            }
        )
    }

    LaunchedEffect(clampedStart, clampedTarget, state) {
        levelGoal = clampedTarget
    }

    val animatedPercentage by animateFloatAsState(
        targetValue = levelGoal,
        animationSpec = tween(
            durationMillis = if (state == FuelAnimationState.IDLE) 500 else animationDurationMillis,
            easing = FastOutSlowInEasing
        ),
        label = "fuelLevelPercentage"
    )

    val canOriginX by animateFloatAsState(
        targetValue = if (state == FuelAnimationState.IDLE) 110f else 198f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "jerrycanOriginX"
    )

    val drainingAlpha by animateFloatAsState(
        targetValue = if (state == FuelAnimationState.DRAINING) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "drainingSceneAlpha"
    )

    val refuelingAlpha by animateFloatAsState(
        targetValue = if (state == FuelAnimationState.REFUELING) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "refuelingSceneAlpha"
    )

    val displayLevel = animatedPercentage.roundToInt().coerceIn(0, 100)
    val fillFraction = FuelAnimationMath.normalizeFillFraction(animatedPercentage)
    val palette = FuelAnimationMath.liquidPaletteFor(animatedPercentage, appTheme)

    // Haptic tick feedback during level changes
    var lastHapticBucket by remember(clampedStart) { mutableIntStateOf(clampedStart.roundToInt() / 12) }
    LaunchedEffect(displayLevel / 12) {
        if (state != FuelAnimationState.IDLE) {
            val bucket = displayLevel / 12
            if (bucket != lastHapticBucket) {
                lastHapticBucket = bucket
                VibrationHelper.tick(context)
            }
        }
    }

    // 60fps continuous animation clocks
    val infiniteTransition = rememberInfiniteTransition(label = "jerrycanSceneLoop")

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquidWavePhase"
    )

    val fastFlowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastFlowPhase"
    )

    val slowLoopPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slowLoopPhase"
    )

    val wheelRotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheelSpin"
    )

    val carBouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "carBodyBounce"
    )

    val sparklePulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparklePulse"
    )

    val delta = clampedTarget.roundToInt() - clampedStart.roundToInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.48f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas

                val artboardW = 360f
                val artboardH = 240f
                val uniformScale = min(size.width / artboardW, size.height / artboardH)
                val offsetX = (size.width - artboardW * uniformScale) / 2f
                val offsetY = (size.height - artboardH * uniformScale) / 2f

                translate(left = offsetX, top = offsetY) {
                    scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
                        val canOriginY = 24f

                        // 1. Draining state elements: teal hatchback, exhaust smoke, dashed energy arc
                        if (drainingAlpha > 0.01f) {
                            drawDrainingEnergyArc(
                                canOriginX = canOriginX,
                                canOriginY = canOriginY,
                                flowPhase = fastFlowPhase,
                                theme = sceneColors,
                                alpha = drainingAlpha
                            )
                            drawExhaustSmokePuffs(
                                origin = Offset(153f, 171f),
                                smokePhase = slowLoopPhase,
                                theme = sceneColors,
                                alpha = drainingAlpha
                            )
                            drawStylizedHatchbackCar(
                                wheelAngleDeg = wheelRotationDeg,
                                bouncePhase = carBouncePhase,
                                roadPhase = fastFlowPhase,
                                theme = sceneColors,
                                alpha = drainingAlpha
                            )
                        }

                        // 2. Refueling state background elements: gas pump + flexible hose (behind jerrycan spout rim)
                        if (refuelingAlpha > 0.01f) {
                            val counterVal = FuelAnimationMath.pumpCounterValue(
                                currentPercentage = animatedPercentage,
                                basePercentage = clampedStart,
                                rollingLoop = slowLoopPhase
                            )
                            drawGasPumpStation(
                                counterValue = counterVal,
                                textMeasurer = textMeasurer,
                                theme = sceneColors,
                                alpha = refuelingAlpha
                            )
                        }

                        // 3. Hero translucent frosted-glass jerrycan (with liquid, waves, bubbles, embossed X)
                        drawGlassJerrycan(
                            originX = canOriginX,
                            originY = canOriginY,
                            fillFraction = fillFraction,
                            palette = palette,
                            state = state,
                            wavePhase = wavePhase,
                            flowPhase = fastFlowPhase,
                            bubblePhase = slowLoopPhase,
                            refuelingAlpha = refuelingAlpha,
                            theme = sceneColors
                        )

                        // 4. Refueling foreground nozzle + hose + spout rim overlay & sparkles
                        if (refuelingAlpha > 0.01f) {
                            drawRefuelingHoseAndNozzle(
                                canOriginX = canOriginX,
                                canOriginY = canOriginY,
                                flowPhase = fastFlowPhase,
                                sparklePulse = sparklePulse,
                                theme = sceneColors,
                                alpha = refuelingAlpha
                            )
                            drawOpenSpoutFrontLipOverlay(
                                canOriginX = canOriginX,
                                canOriginY = canOriginY,
                                theme = sceneColors,
                                alpha = refuelingAlpha
                            )
                        }
                    }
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
                        .background(
                            Brush.linearGradient(
                                colors = listOf(palette.startColor, palette.endColor)
                            )
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$displayLevel%",
                    style = TextStyle(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (delta != 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    val isPositive = delta > 0
                    val badgeColor = if (isPositive) {
                        if (isDark) themeAnchors.fullEnd else themeAnchors.fullStart
                    } else {
                        themeAnchors.reserveStart
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPositive) "+$delta%" else "$delta%",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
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

// =================================================================================================
// HERO ELEMENT: TRANSLUCENT FROSTED-GLASS CLASSIC JERRYCAN
// =================================================================================================

private fun DrawScope.drawGlassJerrycan(
    originX: Float,
    originY: Float,
    fillFraction: Float,
    palette: FuelLiquidPalette,
    state: FuelAnimationState,
    wavePhase: Float,
    flowPhase: Float,
    bubblePhase: Float,
    refuelingAlpha: Float,
    theme: SceneThemeColors
) {
    translate(left = originX, top = originY) {
        // 1. Soft grounding shadow below the isometric jerrycan base
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(theme.groundShadow, Color.Transparent),
                center = Offset(68f, 198f),
                radius = 74f
            ),
            topLeft = Offset(2f, 182f),
            size = Size(134f, 26f)
        )

        // 2. Outer 3/4 isometric jerrycan shell path
        val outerSilhouette = Path().apply {
            // Start at top-left shoulder bevel
            moveTo(20f, 48f)
            // Angled shoulder up to triple-bar handle front-left root
            lineTo(42f, 24f)
            quadraticTo(47f, 15f, 56f, 13f)
            // Top-back ridge sloping up-right
            lineTo(95f, 4f)
            quadraticTo(103f, 3f, 111f, 7f)
            lineTo(123f, 14f)
            quadraticTo(132f, 19f, 132f, 31f)
            // Right vertical wall
            lineTo(132f, 165f)
            quadraticTo(132f, 177f, 120f, 181f)
            // Front bottom edge sloping down-left in 3/4 perspective
            lineTo(41f, 199f)
            quadraticTo(33f, 201f, 25f, 196f)
            // Left bottom bevel sloping up-left
            lineTo(14f, 188f)
            quadraticTo(7f, 182f, 7f, 172f)
            // Left vertical wall
            lineTo(7f, 64f)
            quadraticTo(7f, 54f, 20f, 48f)
            close()
        }

        // Handle cutout holes (true alpha cutouts through the translucent body)
        val mainHandleHole = Path().apply {
            moveTo(64f, 36f)
            lineTo(111f, 25f)
            quadraticTo(116f, 24f, 114f, 30f)
            lineTo(109f, 41f)
            quadraticTo(107f, 45f, 102f, 46f)
            lineTo(62f, 55f)
            quadraticTo(58f, 56f, 59f, 51f)
            lineTo(61f, 40f)
            quadraticTo(62f, 37f, 64f, 36f)
            close()
        }

        val rearSlot1 = Path().apply {
            moveTo(56f, 18f)
            lineTo(95f, 9f)
            quadraticTo(98f, 8.5f, 97f, 11.5f)
            lineTo(95f, 13.5f)
            lineTo(56f, 22.5f)
            quadraticTo(53f, 23f, 54f, 20f)
            close()
        }

        val rearSlot2 = Path().apply {
            moveTo(63f, 25f)
            lineTo(106f, 15f)
            quadraticTo(109f, 14.5f, 108f, 17.5f)
            lineTo(106f, 19.5f)
            lineTo(63f, 29.5f)
            quadraticTo(60f, 30f, 61f, 27f)
            close()
        }

        val allHandleHoles = Path().apply {
            addPath(mainHandleHole)
            addPath(rearSlot1)
            addPath(rearSlot2)
        }

        val piercedBody = Path.combine(PathOperation.Difference, outerSilhouette, allHandleHoles)

        // 3. Back translucent glass shell fill
        drawPath(
            path = piercedBody,
            brush = Brush.linearGradient(
                colors = listOf(theme.glassShellTop, theme.glassShellBottom),
                start = Offset(10f, 10f),
                end = Offset(130f, 196f)
            )
        )

        // Left 3/4 side wall shading plane
        val leftSideWall = Path().apply {
            moveTo(7f, 64f)
            quadraticTo(7f, 54f, 20f, 48f)
            lineTo(34f, 55f)
            lineTo(34f, 198f)
            quadraticTo(29f, 198f, 25f, 196f)
            lineTo(14f, 188f)
            quadraticTo(7f, 182f, 7f, 172f)
            close()
        }
        drawPath(path = leftSideWall, color = theme.glassSideTint)

        // 4. Inner liquid chamber (inset slightly inside the frosted glass wall thickness)
        val liquidChamber = Path().apply {
            moveTo(14f, 68f)
            quadraticTo(14f, 61f, 24f, 56f)
            lineTo(35f, 61f)
            lineTo(123f, 42f)
            quadraticTo(125f, 42f, 125f, 46f)
            lineTo(125f, 164f)
            quadraticTo(125f, 172f, 117f, 174f)
            lineTo(39f, 191f)
            quadraticTo(34f, 192f, 29f, 189f)
            lineTo(18f, 181f)
            quadraticTo(14f, 177f, 14f, 171f)
            close()
        }

        // Subtle interior frosted chamber depth
        drawPath(
            path = liquidChamber,
            color = theme.glassInnerDepth
        )

        // 5. Clipped dynamic 3D fuel liquid, pouring stream, splashes, and bubbles
        val clampedFill = fillFraction.coerceIn(0f, 1f)
        val minYLeft = 65f
        val maxYLeft = 188f
        val minYRight = 47f
        val maxYRight = 170f

        val frontLeftSurfaceY = maxYLeft - (maxYLeft - minYLeft) * clampedFill
        val frontRightSurfaceY = maxYRight - (maxYRight - minYRight) * clampedFill

        val waveAmplitude = when {
            clampedFill <= 0.015f || clampedFill >= 0.99f -> 0.8f
            state == FuelAnimationState.REFUELING -> 4.2f
            state == FuelAnimationState.DRAINING -> 2.7f
            else -> 1.6f
        }

        clipPath(liquidChamber) {
            if (clampedFill > 0.004f) {
                // Back 3D liquid meniscus surface (perspective plane receding behind front wave)
                val backMeniscus = Path().apply {
                    val steps = 24
                    val startX = 12f
                    val endX = 127f
                    val dx = (endX - startX) / steps

                    // Rear-left to rear-right curved edge
                    moveTo(startX, frontLeftSurfaceY - 12f)
                    for (i in 0..steps) {
                        val x = startX + i * dx
                        val frac = ((x - 34f) / (125f - 34f)).coerceIn(0f, 1f)
                        val baseY = if (x < 34f) {
                            frontLeftSurfaceY - 11f - (34f - x) * 0.14f
                        } else {
                            frontLeftSurfaceY - 11f + (frontRightSurfaceY - frontLeftSurfaceY) * frac
                        }
                        val splashLift = if (state == FuelAnimationState.REFUELING) {
                            val dist = (x - 58f) / 14f
                            sin(wavePhase * 2f + i * 0.55f) * (2.6f / (1f + dist * dist))
                        } else {
                            0f
                        }
                        val y = baseY + sin(wavePhase + 1.8f + i * 0.36f) * (waveAmplitude * 0.7f) + splashLift
                        lineTo(x, y)
                    }
                    // Connect down to bottom
                    lineTo(endX, 198f)
                    lineTo(startX, 198f)
                    close()
                }
                drawPath(
                    path = backMeniscus,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.surfaceHighlight.copy(alpha = 0.72f),
                            palette.endColor.copy(alpha = 0.80f),
                            palette.surfaceHighlight.copy(alpha = 0.65f)
                        ),
                        startX = 14f,
                        endX = 125f
                    )
                )

                // Front glossy 3D liquid body
                val frontLiquid = Path().apply {
                    val steps = 28
                    val startX = 12f
                    val endX = 127f
                    val dx = (endX - startX) / steps
                    moveTo(startX, 198f)
                    for (i in 0..steps) {
                        val x = startX + i * dx
                        val baseY = if (x < 34f) {
                            // Left side-wall perspective slope
                            frontLeftSurfaceY - (34f - x) * 0.36f
                        } else {
                            val frac = (x - 34f) / (125f - 34f)
                            frontLeftSurfaceY + (frontRightSurfaceY - frontLeftSurfaceY) * frac
                        }
                        val secondaryWave = sin(wavePhase * 1.4f - i * 0.52f) * (waveAmplitude * 0.35f)
                        val splashDip = if (state == FuelAnimationState.REFUELING) {
                            val d = (x - 58f) / 11f
                            -cos(wavePhase * 2f) * (3.2f / (1f + d * d))
                        } else {
                            0f
                        }
                        val y = baseY + sin(wavePhase + i * 0.38f) * waveAmplitude + secondaryWave + splashDip
                        lineTo(x, y)
                    }
                    lineTo(endX, 198f)
                    close()
                }

                drawPath(
                    path = frontLiquid,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.endColor.copy(alpha = 0.90f),
                            palette.startColor.copy(alpha = 0.95f)
                        ),
                        start = Offset(40f, frontRightSurfaceY),
                        end = Offset(115f, 186f)
                    )
                )

                // Left-wall liquid perspective depth tint (gives crisp 3D volume around the corner seam)
                clipPath(frontLiquid) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.sideWallTint.copy(alpha = 0.42f),
                                palette.sideWallTint.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            startX = 12f,
                            endX = 38f
                        ),
                        topLeft = Offset(12f, 40f),
                        size = Size(28f, 160f)
                    )
                }

                // Bright shimmering meniscus crest line across the front wave
                val crestPath = Path().apply {
                    val steps = 26
                    val startX = 14f
                    val endX = 125f
                    val dx = (endX - startX) / steps
                    for (i in 0..steps) {
                        val x = startX + i * dx
                        val baseY = if (x < 34f) {
                            frontLeftSurfaceY - (34f - x) * 0.36f
                        } else {
                            val frac = (x - 34f) / (125f - 34f)
                            frontLeftSurfaceY + (frontRightSurfaceY - frontLeftSurfaceY) * frac
                        }
                        val y = baseY + sin(wavePhase + i * 0.38f) * waveAmplitude
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = crestPath,
                    color = Color.White.copy(alpha = 0.62f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )

                // Rising translucent floating bubbles inside the liquid
                val liquidDepth = (186f - frontLeftSurfaceY).coerceAtLeast(0f)
                if (liquidDepth > 12f) {
                    val bubbleSpecs = if (state == FuelAnimationState.REFUELING) {
                        listOf(
                            Triple(46f, 0.00f, 3.2f),
                            Triple(58f, 0.22f, 4.0f),
                            Triple(65f, 0.48f, 2.7f),
                            Triple(82f, 0.14f, 3.4f),
                            Triple(99f, 0.66f, 2.6f),
                            Triple(111f, 0.82f, 2.2f),
                            Triple(53f, 0.74f, 2.4f)
                        )
                    } else {
                        listOf(
                            Triple(48f, 0.10f, 2.8f),
                            Triple(74f, 0.45f, 3.3f),
                            Triple(102f, 0.78f, 2.4f),
                            Triple(62f, 0.62f, 1.9f)
                        )
                    }

                    for ((bx, phaseOffset, baseRadius) in bubbleSpecs) {
                        val life = (bubblePhase + phaseOffset) % 1f
                        val frac = ((bx - 34f) / (125f - 34f)).coerceIn(0f, 1f)
                        val localSurfaceY = frontLeftSurfaceY + (frontRightSurfaceY - frontLeftSurfaceY) * frac + 4f
                        val localBottomY = 186f - frac * 14f
                        val travel = (localBottomY - localSurfaceY).coerceAtLeast(0f)
                        if (travel > 6f) {
                            val by = localBottomY - travel * life
                            val wobbleX = bx + sin(life * 2f * PI.toFloat() + phaseOffset * 6f) * 2.2f
                            val fadeAlpha = when {
                                life < 0.12f -> life / 0.12f
                                life > 0.85f -> (1f - life) / 0.15f
                                else -> 1f
                            }.coerceIn(0f, 1f)
                            val r = baseRadius * (0.75f + 0.35f * life)

                            drawCircle(
                                color = Color.White.copy(alpha = 0.28f * fadeAlpha),
                                radius = r,
                                center = Offset(wobbleX, by)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.68f * fadeAlpha),
                                radius = r,
                                center = Offset(wobbleX, by),
                                style = Stroke(width = 0.9f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f * fadeAlpha),
                                radius = r * 0.32f,
                                center = Offset(wobbleX - r * 0.3f, by - r * 0.3f)
                            )
                        }
                    }
                }
            }
        }

        // 6. Pouring liquid stream & turbulent surface splashes (clipped to full interior so stream
        //    visibly emerges from the open spout neck through the upper glass shoulder into the liquid)
        if (refuelingAlpha > 0.01f) {
            val streamClipPath = Path().apply {
                addPath(liquidChamber)
                moveTo(16f, 52f)
                lineTo(36f, 40f)
                lineTo(54f, 64f)
                lineTo(14f, 74f)
                close()
            }
            clipPath(streamClipPath) {
                val streamStart = Offset(27f, 41f)
                val impactX = 58f
                val impactFrac = ((impactX - 34f) / (125f - 34f)).coerceIn(0f, 1f)
                val impactY = if (clampedFill > 0.01f) {
                    (frontLeftSurfaceY + (frontRightSurfaceY - frontLeftSurfaceY) * impactFrac).coerceAtLeast(62f)
                } else {
                    183f
                }

                val streamCtrl = Offset(48f, (streamStart.y + impactY) * 0.45f)
                val streamPath = Path().apply {
                    moveTo(streamStart.x, streamStart.y)
                    quadraticTo(streamCtrl.x, streamCtrl.y, impactX, impactY + 4f)
                }

                // Translucent outer liquid stream
                drawPath(
                    path = streamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.surfaceHighlight.copy(alpha = 0.88f * refuelingAlpha),
                            palette.endColor.copy(alpha = 0.94f * refuelingAlpha),
                            palette.startColor.copy(alpha = 0.96f * refuelingAlpha)
                        ),
                        startY = streamStart.y,
                        endY = impactY + 6f
                    ),
                    style = Stroke(width = 7.2f, cap = StrokeCap.Round)
                )

                // Flowing bright glossy core ribbon inside the stream
                drawPath(
                    path = streamPath,
                    color = Color.White.copy(alpha = 0.65f * refuelingAlpha),
                    style = Stroke(
                        width = 2.3f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(12f, 10f),
                            phase = -flowPhase * 22f
                        )
                    )
                )

                // Underwater aerated bubble plume beneath the impact point
                if (clampedFill > 0.08f) {
                    val plumeDepth = min(28f, (184f - impactY).coerceAtLeast(6f))
                    for (k in 0..4) {
                        val t = (flowPhase + k * 0.21f) % 1f
                        val px = impactX + sin(t * 7f + k * 2.1f) * (6.5f * t + 1.5f)
                        val py = impactY + 4f + plumeDepth * t * 0.85f
                        val pr = (4.6f - t * 2.4f).coerceAtLeast(1.2f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.52f * (1f - t) * refuelingAlpha),
                            radius = pr,
                            center = Offset(px, py)
                        )
                    }
                }

                // Lively surface splash droplets & crown arcs above the impact point
                val splashDrops = listOf(
                    Triple(-15f, -14f, 0.0f),
                    Triple(-8f, -19f, 0.35f),
                    Triple(10f, -17f, 0.18f),
                    Triple(18f, -12f, 0.62f),
                    Triple(26f, -18f, 0.80f),
                    Triple(-2f, -12f, 0.50f)
                )
                for ((dx, peakDy, offset) in splashDrops) {
                    val t = (flowPhase + offset) % 1f
                    val parabola = 4f * t * (1f - t) // 0 -> 1 -> 0 arc
                    val sx = impactX + dx * t
                    val sy = impactY - 2f + peakDy * parabola
                    val alpha = (1f - t * 0.85f) * refuelingAlpha
                    drawCircle(
                        color = palette.surfaceHighlight.copy(alpha = 0.90f * alpha),
                        radius = 2.6f * (1f - 0.4f * t),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.82f * alpha),
                        radius = 1.2f,
                        center = Offset(sx - 0.5f, sy - 0.5f)
                    )
                }

                // Frothy splash crest crown right at impact
                val crownW = 14f + sin(wavePhase * 2f) * 3f
                drawOval(
                    color = Color.White.copy(alpha = 0.65f * refuelingAlpha),
                    topLeft = Offset(impactX - crownW, impactY - 3.5f),
                    size = Size(crownW * 2f, 7f)
                )
            }
        }

        // 7. Translucent Embossed X-Pattern (over the liquid on the front face, faithful to references)
        drawEmbossedXPattern(theme = theme)

        // 8. Frosted Glass Highlights, Corner Seam, and Triple-Bar Handle Relief
        // Vertical corner seam between left wall and front face
        drawLine(
            color = theme.glassOutline.copy(alpha = 0.58f),
            start = Offset(34f, 55f),
            end = Offset(34f, 198f),
            strokeWidth = 1.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = theme.glassHighlight.copy(alpha = 0.70f),
            start = Offset(37f, 58f),
            end = Offset(37f, 193f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )

        // Crisp left-shoulder glass specular streak
        drawRoundRect(
            color = theme.glassHighlight.copy(alpha = 0.55f),
            topLeft = Offset(11.5f, 66f),
            size = Size(4.2f, 94f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Soft upper-right front glass sheen
        val glassSheen = Path().apply {
            moveTo(45f, 63f)
            lineTo(114f, 48f)
            lineTo(106f, 68f)
            lineTo(43f, 82f)
            close()
        }
        drawPath(
            path = glassSheen,
            brush = Brush.verticalGradient(
                colors = listOf(theme.glassHighlight.copy(alpha = 0.34f), Color.Transparent),
                startY = 48f,
                endY = 82f
            )
        )

        // Frosted glass bottom rim thickness highlight
        val bottomGlassRim = Path().apply {
            moveTo(15f, 181f)
            lineTo(31f, 192f)
            quadraticTo(36f, 195f, 43f, 193f)
            lineTo(118f, 176f)
            quadraticTo(126f, 173f, 127f, 165f)
        }
        drawPath(
            path = bottomGlassRim,
            color = theme.glassHighlight.copy(alpha = 0.55f),
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Triple-bar handle subtle bevel lines & inner rim outlines
        drawLine(
            color = theme.glassHighlight.copy(alpha = 0.72f),
            start = Offset(55f, 15f),
            end = Offset(97f, 6f),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = theme.glassHighlight.copy(alpha = 0.65f),
            start = Offset(62f, 22f),
            end = Offset(108f, 12f),
            strokeWidth = 1.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = theme.glassHighlight.copy(alpha = 0.75f),
            start = Offset(68f, 31f),
            end = Offset(118f, 20f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )

        // Handle cutout strokes (clean slate rim around all 3 slots)
        drawPath(
            path = mainHandleHole,
            color = theme.glassOutline.copy(alpha = 0.85f),
            style = Stroke(width = 2.0f, join = StrokeJoin.Round)
        )
        drawPath(
            path = rearSlot1,
            color = theme.glassOutline.copy(alpha = 0.72f),
            style = Stroke(width = 1.6f, join = StrokeJoin.Round)
        )
        drawPath(
            path = rearSlot2,
            color = theme.glassOutline.copy(alpha = 0.78f),
            style = Stroke(width = 1.7f, join = StrokeJoin.Round)
        )

        // Outer glass shell crisp border stroke
        drawPath(
            path = outerSilhouette,
            color = theme.glassOutline,
            style = Stroke(width = 2.5f, join = StrokeJoin.Round)
        )

        // 9. Angled Filler Spout & Cap (closed cap in IDLE/DRAINING; open threaded mouth in REFUELING)
        drawJerrycanSpoutAndCap(
            isOpen = refuelingAlpha > 0.5f,
            refuelingAlpha = refuelingAlpha,
            theme = theme
        )
    }
}

private fun DrawScope.drawEmbossedXPattern(theme: SceneThemeColors) {
    // Classic European Jerrycan embossed X stamp tilted along the front-face perspective plane
    val xCenter = Offset(82f, 118f)

    // Four diagonal beveled arms radiating from the central rounded rectangle
    val armPaths = listOf(
        // Top-left arm
        Path().apply {
            moveTo(69f, 107f)
            lineTo(48f, 89f)
            quadraticTo(45f, 86f, 48f, 83f)
            quadraticTo(51f, 81f, 54f, 84f)
            lineTo(75f, 100f)
            close()
        },
        // Top-right arm
        Path().apply {
            moveTo(91f, 96f)
            lineTo(114f, 64f)
            quadraticTo(117f, 60f, 120f, 63f)
            quadraticTo(122f, 66f, 119f, 70f)
            lineTo(96f, 103f)
            close()
        },
        // Bottom-left arm
        Path().apply {
            moveTo(70f, 130f)
            lineTo(50f, 167f)
            quadraticTo(48f, 171f, 52f, 173f)
            quadraticTo(55f, 174f, 58f, 170f)
            lineTo(77f, 136f)
            close()
        },
        // Bottom-right arm
        Path().apply {
            moveTo(94f, 126f)
            lineTo(116f, 144f)
            quadraticTo(120f, 147f, 117f, 151f)
            quadraticTo(114f, 154f, 110f, 151f)
            lineTo(89f, 133f)
            close()
        }
    )

    // Central rounded diamond/rectangle hub of the X-emboss (perspective-tilted)
    val centerHub = Path().apply {
        moveTo(73f, 100f)
        lineTo(91f, 96f)
        quadraticTo(97f, 95f, 97f, 102f)
        lineTo(97f, 127f)
        quadraticTo(97f, 134f, 91f, 135f)
        lineTo(73f, 139f)
        quadraticTo(67f, 140f, 67f, 133f)
        lineTo(67f, 108f)
        quadraticTo(67f, 101f, 73f, 100f)
        close()
    }

    val embossUnion = Path().apply {
        addPath(centerHub)
        armPaths.forEach { addPath(it) }
    }

    // Subtle frosted recess fill
    drawPath(
        path = embossUnion,
        color = theme.glassEmbossFill
    )

    // Embossed top-left highlight offset
    translate(left = 1.2f, top = 1.2f) {
        armPaths.forEach { arm ->
            drawPath(
                path = arm,
                color = theme.glassEmbossHighlight,
                style = Stroke(width = 1.3f, join = StrokeJoin.Round)
            )
        }
        drawPath(
            path = centerHub,
            color = theme.glassEmbossHighlight,
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    }

    // Crisp slate beveled emboss outlines
    armPaths.forEach { arm ->
        drawPath(
            path = arm,
            color = theme.glassEmbossStroke,
            style = Stroke(width = 1.55f, join = StrokeJoin.Round)
        )
    }
    drawPath(
        path = centerHub,
        color = theme.glassEmbossStroke,
        style = Stroke(width = 1.75f, join = StrokeJoin.Round)
    )

    // Inner recessed window outline inside the X center rectangle
    val innerRecess = Path().apply {
        moveTo(76f, 106f)
        lineTo(88f, 103.5f)
        quadraticTo(91f, 103f, 91f, 107f)
        lineTo(91f, 124f)
        quadraticTo(91f, 128f, 88f, 128.5f)
        lineTo(76f, 131f)
        quadraticTo(73f, 131.5f, 73f, 127.5f)
        lineTo(73f, 110.5f)
        quadraticTo(73f, 106.5f, 76f, 106f)
        close()
    }
    drawPath(
        path = innerRecess,
        color = theme.glassEmbossStroke.copy(alpha = 0.58f),
        style = Stroke(width = 1.2f, join = StrokeJoin.Round)
    )

    // Subtle specular glint at center hub
    drawLine(
        color = theme.glassEmbossHighlight.copy(alpha = 0.65f),
        start = Offset(xCenter.x - 7f, xCenter.y - 12f),
        end = Offset(xCenter.x + 6f, xCenter.y - 14.5f),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawJerrycanSpoutAndCap(
    isOpen: Boolean,
    refuelingAlpha: Float,
    theme: SceneThemeColors
) {
    // Angled filler neck positioned on the sloped top-left shoulder
    val pivot = Offset(28f, 40f)
    rotate(degrees = -34f, pivot = pivot) {
        // Base flange collar seated on the jerrycan shoulder
        drawOval(
            color = theme.glassSideTint.copy(alpha = 0.92f),
            topLeft = Offset(pivot.x - 16f, pivot.y + 4f),
            size = Size(32f, 11f)
        )
        drawOval(
            color = theme.glassOutline,
            topLeft = Offset(pivot.x - 16f, pivot.y + 4f),
            size = Size(32f, 11f),
            style = Stroke(width = 1.6f)
        )

        // Threaded neck cylinder
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    theme.whitePaintShadow,
                    theme.whitePaint,
                    theme.whitePaintShadow
                ),
                startX = pivot.x - 12f,
                endX = pivot.x + 12f
            ),
            topLeft = Offset(pivot.x - 12f, pivot.y - 8f),
            size = Size(24f, 16f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = theme.glassOutline,
            topLeft = Offset(pivot.x - 12f, pivot.y - 8f),
            size = Size(24f, 16f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 1.8f)
        )

        // Screw thread ridges around the collar
        for (ty in listOf(-3f, 1f, 5f)) {
            drawLine(
                color = theme.glassOutline.copy(alpha = 0.65f),
                start = Offset(pivot.x - 11.5f, pivot.y + ty),
                end = Offset(pivot.x + 11.5f, pivot.y + ty),
                strokeWidth = 1.25f,
                cap = StrokeCap.Round
            )
        }

        if (isOpen) {
            // Open mouth rim (back half + dark throat cavity; front lip is redrawn over nozzle tip later)
            drawOval(
                color = theme.whitePaint,
                topLeft = Offset(pivot.x - 13.5f, pivot.y - 12.5f),
                size = Size(27f, 11f)
            )
            drawOval(
                color = theme.glassOutline,
                topLeft = Offset(pivot.x - 13.5f, pivot.y - 12.5f),
                size = Size(27f, 11f),
                style = Stroke(width = 1.9f)
            )
            drawOval(
                color = theme.spoutThroat.copy(alpha = 0.72f * refuelingAlpha + 0.2f),
                topLeft = Offset(pivot.x - 9.5f, pivot.y - 10.2f),
                size = Size(19f, 6.8f)
            )
        } else {
            // Closed ribbed screw cap (matching empty.jpg)
            val capLeft = pivot.x - 14.5f
            val capTop = pivot.y - 19f
            val capW = 29f
            val capH = 14f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(theme.whitePaintShadow, theme.whitePaint, theme.whitePaintShadow),
                    startX = capLeft,
                    endX = capLeft + capW
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Vertical grip flutes around the cap skirt
            for (gx in listOf(-9f, -4.5f, 0f, 4.5f, 9f)) {
                drawLine(
                    color = theme.glassOutline.copy(alpha = 0.55f),
                    start = Offset(pivot.x + gx, capTop + 5f),
                    end = Offset(pivot.x + gx, capTop + capH - 1f),
                    strokeWidth = 1.2f,
                    cap = StrokeCap.Round
                )
            }
            drawRoundRect(
                color = theme.glassOutline,
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 2.0f)
            )
            // Flat elliptical top face of the cap
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(theme.whitePaint, theme.whitePaintShadow.copy(alpha = 0.85f)),
                    start = Offset(capLeft, capTop - 3f),
                    end = Offset(capLeft + capW, capTop + 7f)
                ),
                topLeft = Offset(capLeft + 0.5f, capTop - 3.5f),
                size = Size(capW - 1f, 9.5f)
            )
            drawOval(
                color = theme.glassOutline,
                topLeft = Offset(capLeft + 0.5f, capTop - 3.5f),
                size = Size(capW - 1f, 9.5f),
                style = Stroke(width = 1.8f)
            )
        }
    }
}

private fun DrawScope.drawOpenSpoutFrontLipOverlay(
    canOriginX: Float,
    canOriginY: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    // Draws ONLY the front half-arc of the open jerrycan mouth OVER the inserted nozzle tip
    // so the metallic spout convincingly plunges inside the filler neck.
    val pivot = Offset(canOriginX + 28f, canOriginY + 40f)
    rotate(degrees = -34f, pivot = pivot) {
        drawArc(
            color = theme.whitePaint.copy(alpha = alpha),
            startAngle = 8f,
            sweepAngle = 164f,
            useCenter = false,
            topLeft = Offset(pivot.x - 13.5f, pivot.y - 12.5f),
            size = Size(27f, 11f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
        drawArc(
            color = theme.glassOutline.copy(alpha = alpha),
            startAngle = 6f,
            sweepAngle = 168f,
            useCenter = false,
            topLeft = Offset(pivot.x - 13.5f, pivot.y - 12.5f),
            size = Size(27f, 11f),
            style = Stroke(width = 1.9f, cap = StrokeCap.Round)
        )
    }
}

// =================================================================================================
// STATE 1: DRAINING — STYLIZED TEAL HATCHBACK, EXHAUST SMOKE, & DASHED ENERGY ARC (empty.jpg)
// =================================================================================================

private fun DrawScope.drawDrainingEnergyArc(
    canOriginX: Float,
    canOriginY: Float,
    flowPhase: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    val startPoint = Offset(canOriginX + 6f, canOriginY + 34f)
    val controlPoint = Offset(152f, 22f)
    val endPoint = Offset(112f, 96f)

    val arcPath = Path().apply {
        moveTo(startPoint.x, startPoint.y)
        quadraticTo(controlPoint.x, controlPoint.y, endPoint.x, endPoint.y)
    }

    // Flowing dashed energy curve streaming right-to-left (from jerrycan toward car)
    drawPath(
        path = arcPath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                theme.arcStart.copy(alpha = 0.08f * alpha),
                theme.arcStart.copy(alpha = 0.85f * alpha),
                theme.arcEnd.copy(alpha = 0.72f * alpha),
                theme.arcEnd.copy(alpha = 0.08f * alpha)
            ),
            startX = endPoint.x - 4f,
            endX = startPoint.x + 4f
        ),
        style = Stroke(
            width = 2.6f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(8f, 6f, 2.5f, 6f),
                phase = -flowPhase * 22.5f
            )
        )
    )

    // Subtle traveling energy pulse bead gliding along the Bezier curve toward the car
    val t = flowPhase
    val oneMinusT = 1f - t
    val bx = oneMinusT * oneMinusT * startPoint.x +
        2f * oneMinusT * t * controlPoint.x +
        t * t * endPoint.x
    val by = oneMinusT * oneMinusT * startPoint.y +
        2f * oneMinusT * t * controlPoint.y +
        t * t * endPoint.y
    val beadAlpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * alpha

    drawCircle(
        color = theme.arcBead.copy(alpha = 0.35f * beadAlpha),
        radius = 5.5f,
        center = Offset(bx, by)
    )
    drawCircle(
        color = theme.arcBead.copy(alpha = 0.92f * beadAlpha),
        radius = 2.4f,
        center = Offset(bx, by)
    )
}

private fun DrawScope.drawExhaustSmokePuffs(
    origin: Offset,
    smokePhase: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    // 4 staggered continuous smoke clusters drifting right & slightly upward from the exhaust
    val offsets = listOf(0f, 0.25f, 0.50f, 0.75f)
    for ((idx, phaseOffset) in offsets.withIndex()) {
        val t = (smokePhase + phaseOffset) % 1f
        val driftX = origin.x + 4f + t * 34f
        val driftY = origin.y - t * t * 36f - t * 10f + sin(t * 5f + idx) * 2.5f
        val baseR = 4.5f + t * 11.5f
        val puffAlpha = when {
            t < 0.14f -> t / 0.14f
            t > 0.55f -> (1f - t) / 0.45f
            else -> 1f
        }.coerceIn(0f, 1f) * alpha

        if (puffAlpha > 0.02f) {
            // Soft volumetric multi-lobe cloud puff
            val c1 = Offset(driftX, driftY)
            val c2 = Offset(driftX + baseR * 0.55f, driftY - baseR * 0.35f)
            val c3 = Offset(driftX - baseR * 0.42f, driftY + baseR * 0.25f)

            drawCircle(
                color = theme.smokeRim.copy(alpha = 0.26f * puffAlpha),
                radius = baseR * 1.05f,
                center = Offset(c1.x, c1.y + 1.5f)
            )
            drawCircle(
                color = theme.smokeFill.copy(alpha = 0.88f * puffAlpha),
                radius = baseR,
                center = c1
            )
            drawCircle(
                color = theme.smokeFill.copy(alpha = 0.82f * puffAlpha),
                radius = baseR * 0.78f,
                center = c2
            )
            drawCircle(
                color = theme.smokeFill.copy(alpha = 0.78f * puffAlpha),
                radius = baseR * 0.65f,
                center = c3
            )
            // Crisp wispy outer outline on the trailing edge (matching empty.jpg's illustrated smoke)
            drawArc(
                color = theme.smokeRim.copy(alpha = 0.55f * puffAlpha),
                startAngle = -55f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(c2.x - baseR * 0.78f, c2.y - baseR * 0.78f),
                size = Size(baseR * 1.56f, baseR * 1.56f),
                style = Stroke(width = 1.25f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawStylizedHatchbackCar(
    wheelAngleDeg: Float,
    bouncePhase: Float,
    roadPhase: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    // 1. Ground contact shadow + gliding road motion streaks
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(theme.groundShadow.copy(alpha = theme.groundShadow.alpha * alpha), Color.Transparent),
            center = Offset(86f, 193f),
            radius = 74f
        ),
        topLeft = Offset(14f, 181f),
        size = Size(146f, 22f)
    )

    // Animated horizontal road speed lines gliding left -> right (car drives left)
    for (i in 0..2) {
        val t = (roadPhase + i * 0.34f) % 1f
        val lineY = 197f + i * 4.5f
        val startX = 36f + t * 92f
        val len = 18f + (1f - t) * 16f
        val lineAlpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * alpha
        drawLine(
            color = theme.roadStreak.copy(alpha = theme.roadStreak.alpha * lineAlpha),
            start = Offset(startX, lineY),
            end = Offset(startX + len, lineY - 2.2f),
            strokeWidth = 1.5f,
            cap = StrokeCap.Round
        )
    }

    // Subtle chassis suspension bounce while driving
    val bodyBounceY = sin(bouncePhase) * 1.55f

    translate(left = 0f, top = bodyBounceY) {
        // 2. Far front-right tire peeking slightly below the front nose
        drawOval(
            color = theme.darkSlate.copy(alpha = alpha),
            topLeft = Offset(24f, 173f),
            size = Size(23f, 15f)
        )

        // 3. Exhaust tailpipe on rear-right corner
        drawRoundRect(
            color = theme.midSlate.copy(alpha = alpha),
            topLeft = Offset(146f, 168f),
            size = Size(10f, 5.5f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = theme.structureOutline.copy(alpha = alpha),
            topLeft = Offset(146f, 168f),
            size = Size(10f, 5.5f),
            cornerRadius = CornerRadius(2f, 2f),
            style = Stroke(width = 1.3f)
        )

        // 4. Main stylized compact hatchback body silhouette
        val carBodyPath = Path().apply {
            // Front nose & lower bumper
            moveTo(20f, 168f)
            quadraticTo(17f, 158f, 22f, 150f)
            // Swept hood line
            quadraticTo(28f, 142f, 48f, 136f)
            // Raked windshield up to roof front
            lineTo(68f, 118f)
            quadraticTo(76f, 112f, 92f, 111f)
            // Sleek hatchback roof sloping slightly down to rear spoiler
            lineTo(128f, 113f)
            quadraticTo(138f, 114f, 143f, 122f)
            // Sporty rear hatch back
            lineTo(151f, 138f)
            quadraticTo(155f, 148f, 154f, 164f)
            quadraticTo(153f, 171f, 146f, 173f)
            // Rear wheel arch cutout & lower side rocker panel
            lineTo(86f, 185f)
            lineTo(60f, 187f)
            quadraticTo(32f, 186f, 22f, 178f)
            quadraticTo(18f, 174f, 20f, 168f)
            close()
        }

        // Themed lower body fill
        drawPath(
            path = carBodyPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    theme.carBodyLight.copy(alpha = alpha),
                    theme.carBodyMid.copy(alpha = alpha),
                    theme.carBodyDark.copy(alpha = alpha)
                ),
                start = Offset(40f, 132f),
                end = Offset(146f, 182f)
            )
        )

        // White-silver painted hood, front nose, and roof crown clipped cleanly to the car body
        clipPath(carBodyPath) {
            val whiteUpperPaint = Path().apply {
                moveTo(14f, 106f)
                lineTo(148f, 108f)
                lineTo(148f, 122f)
                lineTo(116f, 121f)
                lineTo(86f, 146f)
                lineTo(54f, 178f)
                lineTo(14f, 178f)
                close()
            }
            drawPath(
                path = whiteUpperPaint,
                brush = Brush.linearGradient(
                    colors = listOf(
                        theme.whitePaint.copy(alpha = alpha),
                        theme.whitePaintShadow.copy(alpha = 0.86f * alpha)
                    ),
                    start = Offset(20f, 114f),
                    end = Offset(94f, 174f)
                )
            )

            // Crisp themed front lower chin accent
            val accentChin = Path().apply {
                moveTo(46f, 162f)
                lineTo(74f, 152f)
                lineTo(86f, 186f)
                lineTo(42f, 188f)
                close()
            }
            drawPath(
                path = accentChin,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        theme.carChinTop.copy(alpha = alpha),
                        theme.carChinBottom.copy(alpha = alpha)
                    ),
                    startY = 152f,
                    endY = 188f
                )
            )

            // Subtle darker lower rocker shadow strip
            drawLine(
                color = theme.carRockerShadow.copy(alpha = 0.45f * alpha),
                start = Offset(88f, 178f),
                end = Offset(136f, 169f),
                strokeWidth = 5f
            )
        }

        // 5. Windshield & Side Greenhouse Windows
        val windshield = Path().apply {
            moveTo(54f, 136f)
            lineTo(71f, 119f)
            quadraticTo(75f, 116f, 84f, 116f)
            lineTo(101f, 117f)
            lineTo(92f, 138f)
            quadraticTo(73f, 139f, 54f, 136f)
            close()
        }
        drawPath(
            path = windshield,
            brush = Brush.linearGradient(
                colors = listOf(
                    theme.glassWindowTop.copy(alpha = alpha),
                    theme.glassWindowBottom.copy(alpha = alpha)
                ),
                start = Offset(60f, 116f),
                end = Offset(92f, 139f)
            )
        )
        // Diagonal glass reflection on windshield
        drawLine(
            color = Color.White.copy(alpha = 0.28f * alpha),
            start = Offset(67f, 135f),
            end = Offset(81f, 119f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawPath(
            path = windshield,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 1.6f, join = StrokeJoin.Round)
        )

        // Side windows (front + rear separated by B-pillar)
        val sideWindows = Path().apply {
            moveTo(99f, 139f)
            lineTo(107f, 119f)
            lineTo(132f, 120f)
            quadraticTo(137f, 121f, 139f, 128f)
            lineTo(140f, 133f)
            lineTo(99f, 139f)
            close()
        }
        drawPath(
            path = sideWindows,
            brush = Brush.linearGradient(
                colors = listOf(
                    theme.glassWindowTop.copy(alpha = alpha),
                    theme.glassWindowBottom.copy(alpha = alpha)
                ),
                start = Offset(104f, 119f),
                end = Offset(138f, 138f)
            )
        )
        // B-pillar & C-pillar vertical window mullions
        drawLine(
            color = theme.darkSlate.copy(alpha = alpha),
            start = Offset(121f, 119f),
            end = Offset(120f, 136f),
            strokeWidth = 3.2f
        )
        drawLine(
            color = theme.darkSlate.copy(alpha = alpha),
            start = Offset(134f, 121f),
            end = Offset(135f, 134f),
            strokeWidth = 2.0f
        )
        drawPath(
            path = sideWindows,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 1.6f, join = StrokeJoin.Round)
        )

        // 6. Front Fascia Details: Headlights, Grille, Lower Air Intake, Side Mirror, Taillight
        // Slim dark upper grille line
        drawLine(
            color = theme.darkSlate.copy(alpha = alpha),
            start = Offset(26f, 155f),
            end = Offset(55f, 158f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        // Lower front air intake trapezoid
        val lowerGrille = Path().apply {
            moveTo(23f, 171f)
            lineTo(57f, 175f)
            lineTo(54f, 182f)
            lineTo(25f, 178f)
            close()
        }
        drawPath(path = lowerGrille, color = theme.darkSlate.copy(alpha = alpha))

        // Main left-side swept LED headlight
        val mainHeadlight = Path().apply {
            moveTo(54f, 156f)
            lineTo(75f, 152f)
            quadraticTo(76f, 158f, 70f, 161f)
            lineTo(54f, 161f)
            close()
        }
        drawPath(path = mainHeadlight, color = Color.White.copy(alpha = 0.95f * alpha))
        drawPath(
            path = mainHeadlight,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 1.5f, join = StrokeJoin.Round)
        )

        // Far-side headlight peeking on left bumper corner
        val farHeadlight = Path().apply {
            moveTo(21f, 150f)
            lineTo(29f, 154f)
            lineTo(26f, 159f)
            lineTo(19f, 156f)
            close()
        }
        drawPath(path = farHeadlight, color = Color.White.copy(alpha = 0.92f * alpha))
        drawPath(
            path = farHeadlight,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 1.3f, join = StrokeJoin.Round)
        )

        // Crisp red taillight at the rear hatch corner
        val taillight = Path().apply {
            moveTo(147f, 139f)
            lineTo(152f, 141f)
            lineTo(153f, 149f)
            lineTo(148f, 147f)
            close()
        }
        drawPath(path = taillight, color = Color(0xFFD9464F).copy(alpha = alpha))
        drawPath(
            path = taillight,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 1.2f, join = StrokeJoin.Round)
        )

        // Door seam & handles
        drawLine(
            color = theme.structureOutline.copy(alpha = 0.45f * alpha),
            start = Offset(120f, 137f),
            end = Offset(119f, 173f),
            strokeWidth = 1.1f
        )
        drawRoundRect(
            color = theme.whitePaint.copy(alpha = 0.85f * alpha),
            topLeft = Offset(111f, 146f),
            size = Size(6.5f, 2.3f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
        drawRoundRect(
            color = theme.whitePaint.copy(alpha = 0.85f * alpha),
            topLeft = Offset(132f, 143f),
            size = Size(6f, 2.2f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )

        // Compact themed side mirror
        drawOval(
            color = theme.carMirror.copy(alpha = alpha),
            topLeft = Offset(94f, 134f),
            size = Size(10f, 6.5f)
        )
        drawOval(
            color = theme.structureOutline.copy(alpha = alpha),
            topLeft = Offset(94f, 134f),
            size = Size(10f, 6.5f),
            style = Stroke(width = 1.4f)
        )

        // Outer crisp car body stroke
        drawPath(
            path = carBodyPath,
            color = theme.structureOutline.copy(alpha = alpha),
            style = Stroke(width = 2.1f, join = StrokeJoin.Round)
        )

        // Wheel-well dark arch cutouts clipped cleanly to the car body silhouette
        clipPath(carBodyPath) {
            drawCircle(
                color = theme.darkSlate.copy(alpha = alpha),
                radius = 16.5f,
                center = Offset(84f, 179f)
            )
            drawCircle(
                color = theme.darkSlate.copy(alpha = alpha),
                radius = 14.5f,
                center = Offset(138f, 169f)
            )
        }
    }

    // 7. Spinning Front & Rear 5-Spoke Alloy Wheels (anchored cleanly to the road plane)
    drawSpinningAlloyWheel(
        center = Offset(84f, 179f),
        radius = 15.2f,
        rotationDeg = wheelAngleDeg,
        theme = theme,
        alpha = alpha
    )
    drawSpinningAlloyWheel(
        center = Offset(138f, 169f),
        radius = 13.4f,
        rotationDeg = wheelAngleDeg,
        theme = theme,
        alpha = alpha
    )
}

private fun DrawScope.drawSpinningAlloyWheel(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    // Dark rubber tire outer casing
    drawCircle(
        color = theme.darkSlate.copy(alpha = alpha),
        radius = radius,
        center = center
    )
    drawCircle(
        color = theme.structureOutline.copy(alpha = 0.85f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 1.4f)
    )
    // Subtle rubber sidewall ring
    drawCircle(
        color = theme.midSlate.copy(alpha = 0.55f * alpha),
        radius = radius * 0.82f,
        center = center,
        style = Stroke(width = 1.2f)
    )
    // Inner dark alloy barrel
    val rimRadius = radius * 0.64f
    drawCircle(
        color = Color(0xFF425464).copy(alpha = alpha),
        radius = rimRadius,
        center = center
    )

    // Rotating 5-spoke bright silver alloy star
    rotate(degrees = rotationDeg, pivot = center) {
        val spokeColor = Color(0xFFE4EEF5).copy(alpha = alpha)
        for (i in 0 until 5) {
            val angleRad = (i * 72.0) * PI / 180.0
            val end = Offset(
                center.x + cos(angleRad).toFloat() * (rimRadius - 0.8f),
                center.y + sin(angleRad).toFloat() * (rimRadius - 0.8f)
            )
            drawLine(
                color = spokeColor,
                start = center,
                end = end,
                strokeWidth = radius * 0.22f,
                cap = StrokeCap.Round
            )
        }
    }

    // Metallic rim lip + center hubcap
    drawCircle(
        color = Color(0xFFDCE7F0).copy(alpha = alpha),
        radius = rimRadius,
        center = center,
        style = Stroke(width = 1.6f)
    )
    drawCircle(
        color = theme.midSlate.copy(alpha = alpha),
        radius = radius * 0.19f,
        center = center
    )
}

// =================================================================================================
// STATE 2: REFUELING — GAS PUMP WITH ROLLING DIGITS, FLEXIBLE HOSE, & TEAL NOZZLE (fill.jpg)
// =================================================================================================

private fun DrawScope.drawGasPumpStation(
    counterValue: Float,
    textMeasurer: TextMeasurer,
    theme: SceneThemeColors,
    alpha: Float
) {
    // 1. Soft elliptical ground shadow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(theme.groundShadow.copy(alpha = theme.groundShadow.alpha * alpha), Color.Transparent),
            center = Offset(63f, 200f),
            radius = 52f
        ),
        topLeft = Offset(16f, 187f),
        size = Size(94f, 22f)
    )

    // 2. Isometric 3D dark-slate base plinth
    val baseTop = Path().apply {
        moveTo(27f, 184f)
        lineTo(54f, 198f)
        lineTo(99f, 184f)
        lineTo(72f, 171f)
        close()
    }
    val baseFront = Path().apply {
        moveTo(27f, 184f)
        lineTo(54f, 198f)
        lineTo(99f, 184f)
        lineTo(99f, 191f)
        lineTo(54f, 206f)
        lineTo(27f, 191f)
        close()
    }
    drawPath(path = baseFront, color = theme.darkSlate.copy(alpha = alpha))
    drawPath(path = baseTop, color = theme.midSlate.copy(alpha = alpha))
    drawPath(
        path = baseFront,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.7f, join = StrokeJoin.Round)
    )

    // 3. Left parked secondary nozzle & looped hose (faithful to fill.jpg's left pump detail)
    val parkedHose = Path().apply {
        moveTo(31f, 134f)
        cubicTo(20f, 152f, 22f, 180f, 34f, 178f)
        cubicTo(42f, 177f, 43f, 158f, 41f, 150f)
    }
    drawPath(
        path = parkedHose,
        color = theme.darkSlate.copy(alpha = alpha),
        style = Stroke(width = 4.2f, cap = StrokeCap.Round)
    )
    drawPath(
        path = parkedHose,
        color = theme.midSlate.copy(alpha = 0.65f * alpha),
        style = Stroke(width = 1.2f, cap = StrokeCap.Round)
    )

    // 4. Main isometric pump cabinet body
    // Left side wall (cool light grey-blue)
    val leftCabinet = Path().apply {
        moveTo(34f, 89f)
        quadraticTo(34f, 83f, 41f, 81f)
        lineTo(55f, 87f)
        lineTo(55f, 193f)
        lineTo(35f, 183f)
        close()
    }
    drawPath(path = leftCabinet, color = theme.whitePaintShadow.copy(alpha = alpha))

    // Recessed holster bay on the left wall
    drawRoundRect(
        color = theme.midSlate.copy(alpha = alpha),
        topLeft = Offset(38f, 106f),
        size = Size(10f, 36f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Tiny teal parked nozzle handle in the holster
    val miniNozzle = Path().apply {
        moveTo(30f, 128f)
        lineTo(38f, 114f)
        lineTo(44f, 118f)
        lineTo(37f, 132f)
        close()
    }
    drawPath(path = miniNozzle, color = theme.miniNozzle.copy(alpha = alpha))
    drawPath(
        path = miniNozzle,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.2f, join = StrokeJoin.Round)
    )

    // Front cabinet face (crisp pearl-white with rounded top crown)
    val frontCabinet = Path().apply {
        moveTo(55f, 87f)
        quadraticTo(55f, 80f, 64f, 77f)
        lineTo(84f, 73f)
        quadraticTo(94f, 71f, 94f, 80f)
        lineTo(94f, 183f)
        lineTo(55f, 193f)
        close()
    }
    // Top 3D crown bevel
    val topCrown = Path().apply {
        moveTo(35f, 85f)
        quadraticTo(37f, 78f, 48f, 75f)
        lineTo(74f, 70f)
        quadraticTo(86f, 68f, 93f, 75f)
        lineTo(56f, 87f)
        close()
    }
    drawPath(path = topCrown, color = theme.whitePaint.copy(alpha = alpha))
    drawPath(path = frontCabinet, color = theme.whitePaint.copy(alpha = alpha))

    // Lower front decorative sweeping emerald-teal graphic wave (from fill.jpg)
    clipPath(frontCabinet) {
        val tealWave = Path().apply {
            moveTo(55f, 144f)
            quadraticTo(68f, 168f, 94f, 165f)
            lineTo(94f, 190f)
            lineTo(55f, 196f)
            close()
        }
        drawPath(
            path = tealWave,
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.pumpWaveTop.copy(alpha = alpha),
                    theme.pumpWaveBottom.copy(alpha = alpha)
                ),
                startY = 144f,
                endY = 195f
            )
        )
    }

    // Crisp cabinet strokes
    drawPath(
        path = leftCabinet,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.8f, join = StrokeJoin.Round)
    )
    drawPath(
        path = topCrown,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.7f, join = StrokeJoin.Round)
    )
    drawPath(
        path = frontCabinet,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.9f, join = StrokeJoin.Round)
    )

    // 5. Upper Console Bezel with Rolling Mechanical Odometer Display
    val consolePath = Path().apply {
        moveTo(59f, 93f)
        lineTo(89f, 86f)
        quadraticTo(91f, 86f, 91f, 89f)
        lineTo(91f, 129f)
        quadraticTo(91f, 132f, 89f, 133f)
        lineTo(59f, 140f)
        quadraticTo(57f, 140f, 57f, 137f)
        lineTo(57f, 96f)
        quadraticTo(57f, 94f, 59f, 93f)
        close()
    }
    drawPath(path = consolePath, color = theme.midSlate.copy(alpha = alpha))
    drawPath(
        path = consolePath,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.4f, join = StrokeJoin.Round)
    )

    // Rolling counter odometer reels inside the pump console
    drawRollingPumpCounter(
        counterValue = counterValue,
        textMeasurer = textMeasurer,
        alpha = alpha
    )

    // Small status bars & teal indicator button below counter
    drawLine(
        color = Color.White.copy(alpha = 0.65f * alpha),
        start = Offset(61f, 125f),
        end = Offset(70f, 123f),
        strokeWidth = 1.5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.45f * alpha),
        start = Offset(61f, 129f),
        end = Offset(68f, 127.5f),
        strokeWidth = 1.3f,
        cap = StrokeCap.Round
    )
    // Bright themed start/active button on console
    drawRoundRect(
        color = theme.consoleButton.copy(alpha = alpha),
        topLeft = Offset(81f, 117f),
        size = Size(6.5f, 7.5f),
        cornerRadius = CornerRadius(1.5f, 1.5f)
    )
    // Miniature pump emblem in middle of console
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f * alpha),
        topLeft = Offset(72.5f, 119f),
        size = Size(5.5f, 7.5f),
        cornerRadius = CornerRadius(1.2f, 1.2f)
    )
    // Card reader slot below console
    drawRoundRect(
        color = theme.darkSlate.copy(alpha = alpha),
        topLeft = Offset(82f, 138f),
        size = Size(5.5f, 10f),
        cornerRadius = CornerRadius(1.2f, 1.2f)
    )
}

private fun DrawScope.drawRollingPumpCounter(
    counterValue: Float,
    textMeasurer: TextMeasurer,
    alpha: Float
) {
    val windowLeft = 61f
    val windowTop = 96f
    val windowW = 26f
    val windowH = 14.5f

    // Recessed dark frame
    drawRoundRect(
        color = Color(0xFF273440).copy(alpha = alpha),
        topLeft = Offset(windowLeft - 1.5f, windowTop - 1.5f),
        size = Size(windowW + 3f, windowH + 3f),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )

    // 3 rolling white mechanical drum reels (tens, ones, tenths)
    val safeVal = counterValue.coerceAtLeast(0f)
    val tenthsTotal = safeVal * 10f
    val digit0 = (floor(safeVal / 10f).toInt()) % 10
    val digit1 = (floor(safeVal).toInt()) % 10
    val digit2Base = floor(tenthsTotal).toInt() % 10
    val digit2Frac = tenthsTotal - floor(tenthsTotal)

    // Cascade fractional carry smoothly into the ones reel right before wraparound
    val digit1Frac = if (digit2Base == 9) digit2Frac else 0f
    val digit0Frac = if (digit1 == 9 && digit2Base == 9) digit2Frac else 0f

    val reels = listOf(
        digit0 to digit0Frac,
        digit1 to digit1Frac,
        digit2Base to digit2Frac
    )

    val reelW = windowW / 3f
    // Density & fontScale-independent font sizing so digits always fit the 14.5-unit artboard reel
    val digitStyle = TextStyle(
        color = Color(0xFF1F2D3A).copy(alpha = alpha),
        fontSize = 9.5f.toSp(),
        fontWeight = FontWeight.ExtraBold
    )

    reels.forEachIndexed { index, (digit, frac) ->
        val rx = windowLeft + index * reelW
        // Slight perspective tilt matching the isometric pump face
        val ry = windowTop - index * 1.15f

        clipRect(
            left = rx + 0.4f,
            top = ry,
            right = rx + reelW - 0.4f,
            bottom = ry + windowH
        ) {
            // Cylindrical white drum shading
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFCBD7E2).copy(alpha = alpha),
                        Color(0xFFFFFFFF).copy(alpha = alpha),
                        Color(0xFFF3F7FA).copy(alpha = alpha),
                        Color(0xFFB7C5D3).copy(alpha = alpha)
                    ),
                    startY = ry,
                    endY = ry + windowH
                ),
                topLeft = Offset(rx, ry),
                size = Size(reelW, windowH)
            )

            // Current digit rolling upward + next digit entering from bottom
            val currText = digit.toString()
            val nextText = ((digit + 1) % 10).toString()
            val currLayout = textMeasurer.measure(currText, digitStyle)
            val nextLayout = textMeasurer.measure(nextText, digitStyle)

            val centerOffsetX = rx + (reelW - currLayout.size.width) / 2f
            val baseCenterY = ry + (windowH - currLayout.size.height) / 2f
            val travel = windowH * 0.88f

            drawText(
                textLayoutResult = currLayout,
                topLeft = Offset(centerOffsetX, baseCenterY - frac * travel)
            )
            if (frac > 0.01f) {
                drawText(
                    textLayoutResult = nextLayout,
                    topLeft = Offset(centerOffsetX, baseCenterY + (1f - frac) * travel)
                )
            }
        }
        // Subtle metallic divider hairline between mechanical reels
        if (index > 0) {
            drawLine(
                color = Color(0xFF3E4E5E).copy(alpha = 0.6f * alpha),
                start = Offset(rx, ry),
                end = Offset(rx, ry + windowH),
                strokeWidth = 0.8f
            )
        }
    }
}

private fun DrawScope.drawRefuelingHoseAndNozzle(
    canOriginX: Float,
    canOriginY: Float,
    flowPhase: Float,
    sparklePulse: Float,
    theme: SceneThemeColors,
    alpha: Float
) {
    // Target spout mouth coordinates (derived directly from jerrycan origin for guaranteed lock)
    val spoutMouth = Offset(canOriginX + 24f, canOriginY + 37f)
    val nozzleCuff = Offset(137f, 44f)

    // 1. Thick curved black/slate flexible fuel hose from pump right side to nozzle coupling
    val hosePath = Path().apply {
        moveTo(93f, 165f)
        cubicTo(126f, 152f, 102f, 54f, nozzleCuff.x, nozzleCuff.y)
    }
    drawPath(
        path = hosePath,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 11.2f, cap = StrokeCap.Round)
    )
    drawPath(
        path = hosePath,
        color = theme.darkSlate.copy(alpha = alpha),
        style = Stroke(width = 8.4f, cap = StrokeCap.Round)
    )
    // Sleek glossy highlight running along the curved rubber hose
    drawPath(
        path = hosePath,
        color = Color(0xFF7B8E9F).copy(alpha = 0.55f * alpha),
        style = Stroke(width = 2.0f, cap = StrokeCap.Round)
    )

    // 2. Fuel Nozzle Assembly (rotated slightly to aim seamlessly into the jerrycan spout)
    // Ribbed metallic hose swivel collar
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD6E2EC).copy(alpha = alpha), Color(0xFF7A8E9F).copy(alpha = alpha)),
            startY = 37f,
            endY = 51f
        ),
        topLeft = Offset(134f, 38f),
        size = Size(11f, 12f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = theme.structureOutline.copy(alpha = alpha),
        topLeft = Offset(134f, 38f),
        size = Size(11f, 12f),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.6f)
    )

    // Trigger guard loop & squeezed trigger lever
    val triggerGuard = Path().apply {
        moveTo(148f, 47f)
        lineTo(154f, 67f)
        quadraticTo(156f, 72f, 162f, 70f)
        lineTo(183f, 61f)
        lineTo(181f, 54f)
        lineTo(161f, 62f)
        lineTo(155f, 46f)
        close()
    }
    drawPath(path = triggerGuard, color = theme.midSlate.copy(alpha = alpha))
    drawPath(
        path = triggerGuard,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.8f, join = StrokeJoin.Round)
    )

    // Dark rubber nozzle grip handle
    val handlePath = Path().apply {
        moveTo(143f, 37f)
        lineTo(171f, 32f)
        lineTo(173f, 46f)
        lineTo(145f, 49f)
        close()
    }
    drawPath(path = handlePath, color = theme.darkSlate.copy(alpha = alpha))
    drawPath(
        path = handlePath,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.7f, join = StrokeJoin.Round)
    )

    // Trigger lever bar
    drawLine(
        color = theme.darkSlate.copy(alpha = alpha),
        start = Offset(158f, 55f),
        end = Offset(174f, 49f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )

    // Sculpted vibrant emerald-teal nozzle body (faithful to fill.jpg)
    val nozzleBody = Path().apply {
        moveTo(166f, 28f)
        quadraticTo(172f, 24f, 181f, 26f)
        lineTo(192f, 31f)
        lineTo(199f, 40f)
        lineTo(193f, 51f)
        lineTo(185f, 50f)
        lineTo(179f, 62f)
        lineTo(174f, 59f)
        lineTo(174f, 45f)
        lineTo(165f, 35f)
        close()
    }
    drawPath(
        path = nozzleBody,
        brush = Brush.linearGradient(
            colors = listOf(
                theme.nozzleLight.copy(alpha = alpha),
                theme.nozzleMid.copy(alpha = alpha),
                theme.nozzleDark.copy(alpha = alpha)
            ),
            start = Offset(168f, 25f),
            end = Offset(196f, 56f)
        )
    )
    // Glossy top bevel highlight on nozzle housing
    drawLine(
        color = theme.nozzleHighlight.copy(alpha = 0.72f * alpha),
        start = Offset(172f, 29f),
        end = Offset(188f, 33f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = nozzleBody,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 1.9f, join = StrokeJoin.Round)
    )

    // 3. Curved ribbed metallic pouring spout inserted directly into the jerrycan mouth
    val spoutEnd = Offset(canOriginX + 25f, canOriginY + 37f)
    val spoutCtrl = Offset(214f, 44f)
    val spoutPath = Path().apply {
        moveTo(195f, 43f)
        quadraticTo(spoutCtrl.x, spoutCtrl.y, spoutEnd.x, spoutEnd.y)
    }
    drawPath(
        path = spoutPath,
        color = theme.structureOutline.copy(alpha = alpha),
        style = Stroke(width = 9.4f, cap = StrokeCap.Round)
    )
    drawPath(
        path = spoutPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE0EAF2).copy(alpha = alpha),
                Color(0xFF96AABB).copy(alpha = alpha)
            ),
            startY = 40f,
            endY = spoutEnd.y + 4f
        ),
        style = Stroke(width = 6.4f, cap = StrokeCap.Round)
    )
    // Accordion grip rings along the upper metallic spout
    val ringPositions = listOf(0.18f, 0.34f, 0.50f)
    for (rt in ringPositions) {
        val omt = 1f - rt
        val rx = omt * omt * 195f + 2f * omt * rt * spoutCtrl.x + rt * rt * spoutEnd.x
        val ry = omt * omt * 43f + 2f * omt * rt * spoutCtrl.y + rt * rt * spoutEnd.y
        drawLine(
            color = theme.structureOutline.copy(alpha = 0.78f * alpha),
            start = Offset(rx - 2.2f, ry + 3.2f),
            end = Offset(rx + 2.2f, ry - 3.2f),
            strokeWidth = 1.5f,
            cap = StrokeCap.Round
        )
    }

    // 4. Twinkling 4-point sparkle stars & playful micro-droplets around the spout
    drawFourPointSparkle(
        center = Offset(spoutMouth.x - 16f, spoutMouth.y - 34f),
        radius = 6.5f * sparklePulse,
        color = theme.sparkleLight.copy(alpha = 0.85f * alpha)
    )
    drawFourPointSparkle(
        center = Offset(spoutMouth.x - 28f, spoutMouth.y + 10f),
        radius = 4.2f * (1.35f - sparklePulse * 0.45f),
        color = theme.sparkleLight.copy(alpha = 0.78f * alpha)
    )
    drawFourPointSparkle(
        center = Offset(spoutMouth.x - 7f, spoutMouth.y - 24f),
        radius = 3.0f * (1.25f - sparklePulse * 0.3f),
        color = theme.sparkleMid.copy(alpha = 0.75f * alpha)
    )

    // Animated micro-droplet flicks near the spout opening
    val d1 = flowPhase
    val d2 = (flowPhase + 0.52f) % 1f
    val drop1Center = Offset(spoutMouth.x - 12f - d1 * 10f, spoutMouth.y - 4f - sin(d1 * PI.toFloat()) * 6f)
    val drop2Center = Offset(spoutMouth.x + 2f + d2 * 4f, spoutMouth.y - 16f - d2 * 8f)
    drawCircle(
        color = theme.dropletAccent.copy(alpha = (1f - d1) * 0.85f * alpha),
        radius = 2.4f,
        center = drop1Center
    )
    drawCircle(
        color = theme.dropletAccent.copy(alpha = (1f - d2) * 0.85f * alpha),
        radius = 2.1f,
        center = drop2Center
    )
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.28f
    val star = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.5f, center.y - inner * 0.5f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.5f, center.y + inner * 0.5f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.5f, center.y + inner * 0.5f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.5f, center.y - inner * 0.5f, center.x, center.y - radius)
        close()
    }
    drawPath(
        path = star,
        color = color,
        style = Stroke(width = 1.3f, join = StrokeJoin.Round)
    )
}

// =================================================================================================
// COMPOSE PREVIEWS (LIGHT & DARK THEMES ACROSS ALL 3 STATES)
// =================================================================================================

@Preview(name = "Refueling - Standard", showBackground = true, widthDp = 340)
@Composable
private fun JerrycanAnimationRefuelingStandardPreview() {
    CarShareTheme(appTheme = AppTheme.STANDARD) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            JerrycanAnimation(
                percentage = 42f,
                targetPercentage = 85f,
                state = FuelAnimationState.REFUELING,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Draining - Princess", showBackground = true, widthDp = 340)
@Composable
private fun JerrycanAnimationDrainingPrincessPreview() {
    CarShareTheme(appTheme = AppTheme.PRINCESS) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            JerrycanAnimation(
                percentage = 78f,
                targetPercentage = 34f,
                state = FuelAnimationState.DRAINING,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Draining - Yellow OLED", showBackground = true, widthDp = 340)
@Composable
private fun JerrycanAnimationDrainingYellowOledPreview() {
    CarShareTheme(appTheme = AppTheme.YELLOW_OLED) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            JerrycanAnimation(
                percentage = 82f,
                targetPercentage = 40f,
                state = FuelAnimationState.DRAINING,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Refueling - Dark Blue", showBackground = true, widthDp = 340)
@Composable
private fun JerrycanAnimationRefuelingDarkBluePreview() {
    CarShareTheme(appTheme = AppTheme.DARK_BLUE) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            JerrycanAnimation(
                percentage = 50f,
                targetPercentage = 88f,
                state = FuelAnimationState.REFUELING,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
