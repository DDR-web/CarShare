package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.ui.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    @Test
    fun testStandardThemeColors() {
        val tokens = ThemeTokens.forTheme(AppTheme.STANDARD)
        assertEquals(Color(0xFF2554FF), tokens.primaryAccent)
        assertEquals(Color(0xFFF8F8FC), tokens.cardBackground)
        assertEquals(Color(0xFF10B981), tokens.statusGreen)
        assertEquals(Color(0xFFEF4444), tokens.statusRed)
        assertNotNull(tokens.headerGradient)
        assertTrue(tokens.headerGradient.size >= 3)
        assertEquals(tokens.screenBackground, tokens.headerGradient.last())
    }

    @Test
    fun testPrincessThemeColors() {
        val tokens = ThemeTokens.forTheme(AppTheme.PRINCESS)
        assertEquals(Color(0xFFE91E63), tokens.primaryAccent)
        assertNotNull(tokens.headerGradient)
        assertTrue(tokens.headerGradient.size >= 3)
        assertEquals(tokens.screenBackground, tokens.headerGradient.last())
    }

    @Test
    fun testYellowOledThemeColors() {
        val tokens = ThemeTokens.forTheme(AppTheme.YELLOW_OLED)
        assertEquals(Color(0xFF000000), tokens.screenBackground)
        assertEquals(Color(0xFFFFDE03), tokens.primaryAccent)
        assertTrue(tokens.headerGradient.size >= 3)
        assertEquals(tokens.screenBackground, tokens.headerGradient.last())
    }

    @Test
    fun testDarkBlueThemeIsDarkAndNonYellow() {
        val tokens = ThemeTokens.forTheme(AppTheme.DARK_BLUE)
        assertTrue(tokens.isDark)
        assertNotEquals(Color(0xFFFFDE03), tokens.primaryAccent)
        assertEquals(Color(0xFF38BDF8), tokens.primaryAccent)
        assertTrue(tokens.headerGradient.size >= 3)
        assertEquals(tokens.screenBackground, tokens.headerGradient.last())
    }

    @Test
    fun testTokensExposeMatchingAppTheme() {
        AppTheme.entries.forEach { theme ->
            assertEquals(theme, ThemeTokens.forTheme(theme).appTheme)
        }
    }
}
