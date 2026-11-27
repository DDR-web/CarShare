package com.example.ui.dialogs

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TimePickerFormattingTest {
    @Test
    fun testTimeFormatting() {
        assertEquals("09:05", String.format(Locale.US, "%02d:%02d", 9, 5))
        assertEquals("00:00", String.format(Locale.US, "%02d:%02d", 0, 0))
        assertEquals("23:59", String.format(Locale.US, "%02d:%02d", 23, 59))
        assertEquals("14:30", String.format(Locale.US, "%02d:%02d", 14, 30))
    }
}
