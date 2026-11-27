package com.example.ui.dialogs

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.roundToInt

class AnimationStateTest {
    @Test
    fun testAnimationDirectionDetermination() {
        assertEquals(AnimationDirection.INCREASE, AnimationDirection.fromLevels(oldLevel = 50, newLevel = 70))
        assertEquals(AnimationDirection.DECREASE, AnimationDirection.fromLevels(oldLevel = 50, newLevel = 30))
        assertEquals(AnimationDirection.SAME, AnimationDirection.fromLevels(oldLevel = 50, newLevel = 50))
    }

    @Test
    fun testLevelClamping() {
        assertEquals(100, 120.coerceIn(0, 100))
        assertEquals(0, (-10).coerceIn(0, 100))
        assertEquals(78, 78.coerceIn(0, 100))
    }

    @Test
    fun testSliderPrecisionRounding() {
        assertEquals(78, (77.8f).roundToInt())
        assertEquals(78, (78.2f).roundToInt())
        assertEquals(0, (0.4f).roundToInt())
        assertEquals(100, (99.6f).roundToInt())
    }
}
