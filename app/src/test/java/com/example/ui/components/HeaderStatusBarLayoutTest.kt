package com.example.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HeaderStatusBarLayoutTest {
    @Test
    fun testCarOverlapExtraIsCompacted() {
        assertEquals(42.dp, CarOverlapExtra)
    }
}
