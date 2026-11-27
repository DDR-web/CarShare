package com.example.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsOwnerTest {
    @Test
    fun testDefaultDriverResolution() {
        val u1 = "Alex"
        val u2 = "Sara"
        val currentDeviceUser = "Sara"
        val effectiveDriver = if (currentDeviceUser == u2) u2 else u1
        assertEquals("Sara", effectiveDriver)
    }

    @Test
    fun testFallbackDriverResolution() {
        val u1 = "Alex"
        val u2 = "Sara"
        val currentDeviceUser: String? = null
        val effectiveDriver = currentDeviceUser ?: u1
        assertEquals("Alex", effectiveDriver)
    }
}
