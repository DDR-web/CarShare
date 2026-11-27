package com.example.ui.util

import org.junit.Assert.assertNotNull
import org.junit.Test

class VibrationHelperTest {
    @Test
    fun testVibrationHelperMethodsExist() {
        assertNotNull(VibrationHelper::class.java.getMethod("tick", android.content.Context::class.java))
        assertNotNull(VibrationHelper::class.java.getMethod("click", android.content.Context::class.java))
        assertNotNull(VibrationHelper::class.java.getMethod("confirm", android.content.Context::class.java))
    }
}
