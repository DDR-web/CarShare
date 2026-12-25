package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.ui.AppTheme

data class ThemeTokens(
    val screenBackground: Color,
    val cardBackground: Color,
    val primaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val statusGreen: Color,
    val statusRed: Color,
    val statusCardBg: Color,
    val headerGradient: List<Color>,
    val user1PillBg: Color,
    val user1PillText: Color,
    val user2PillBg: Color,
    val user2PillText: Color,
    val timelineNowMarker: Color,
    val timelineTrackColor: Color,
    val bottomBarBg: Color,
    val bottomBarIcon: Color,
    val isDark: Boolean = false,
    val appTheme: AppTheme = AppTheme.STANDARD
) {
    val onPrimaryAccent: Color
        get() = if (isDark) Color.Black else Color.White

    val surfaceBorder: Color
        get() = when (appTheme) {
            AppTheme.STANDARD -> Color(0xFF0F172A).copy(alpha = 0.08f)
            AppTheme.PRINCESS -> Color(0xFF831843).copy(alpha = 0.10f)
            AppTheme.YELLOW_OLED -> Color(0xFFFFFFFF).copy(alpha = 0.12f)
            AppTheme.DARK_BLUE -> Color(0xFF94A3B8).copy(alpha = 0.16f)
        }

    val hairlineColor: Color
        get() = textSecondary.copy(alpha = if (isDark) 0.18f else 0.16f)

    val subtleSurface: Color
        get() = when (appTheme) {
            AppTheme.STANDARD -> Color(0xFFEDF0F6)
            AppTheme.PRINCESS -> Color(0xFFFDEEF3)
            AppTheme.YELLOW_OLED -> Color(0xFF1F1F1F)
            AppTheme.DARK_BLUE -> Color(0xFF1B2436)
        }

    val accentSoftBg: Color
        get() = primaryAccent.copy(alpha = if (isDark) 0.16f else 0.10f)

    val heroSpotColor: Color
        get() = when (appTheme) {
            AppTheme.STANDARD -> Color(0xFF10B981).copy(alpha = 0.18f)
            AppTheme.PRINCESS -> Color(0xFFE91E63).copy(alpha = 0.18f)
            AppTheme.YELLOW_OLED -> Color(0xFFFFDE03).copy(alpha = 0.18f)
            AppTheme.DARK_BLUE -> Color(0xFF38BDF8).copy(alpha = 0.22f)
        }

    companion object {
        fun forTheme(theme: AppTheme): ThemeTokens = when (theme) {
            AppTheme.STANDARD -> ThemeTokens(
                screenBackground = CarShareColors.StandardBackground,
                cardBackground = CarShareColors.StandardCard,
                primaryAccent = CarShareColors.StandardPrimaryBlue,
                textPrimary = CarShareColors.StandardTextPrimary,
                textSecondary = CarShareColors.StandardTextSecondary,
                statusGreen = CarShareColors.StandardStatusGreen,
                statusRed = CarShareColors.StandardStatusRed,
                statusCardBg = CarShareColors.StandardCard,
                headerGradient = listOf(
                    CarShareColors.StandardMintStart,
                    CarShareColors.StandardMintMid1,
                    CarShareColors.StandardMintMid2,
                    CarShareColors.StandardMintEnd
                ),
                user1PillBg = CarShareColors.StandardUser1Bg,
                user1PillText = CarShareColors.StandardUser1Text,
                user2PillBg = CarShareColors.StandardUser2Bg,
                user2PillText = CarShareColors.StandardUser2Text,
                timelineNowMarker = Color(0xFF64748B),
                timelineTrackColor = Color(0xFFE2E8F0),
                bottomBarBg = CarShareColors.StandardCard,
                bottomBarIcon = Color(0xFF475569),
                isDark = false,
                appTheme = AppTheme.STANDARD
            )
            AppTheme.PRINCESS -> ThemeTokens(
                screenBackground = CarShareColors.PrincessBackground,
                cardBackground = CarShareColors.PrincessCard,
                primaryAccent = CarShareColors.PrincessAccent,
                textPrimary = CarShareColors.PrincessTextPrimary,
                textSecondary = CarShareColors.PrincessTextSecondary,
                statusGreen = CarShareColors.StandardStatusGreen,
                statusRed = CarShareColors.PrincessAccent,
                statusCardBg = Color.White,
                headerGradient = listOf(
                    CarShareColors.PrincessPinkStart,
                    CarShareColors.PrincessPinkMid1,
                    CarShareColors.PrincessPinkMid2,
                    CarShareColors.PrincessPinkEnd
                ),
                user1PillBg = CarShareColors.PrincessUser1Bg,
                user1PillText = CarShareColors.PrincessUser1Text,
                user2PillBg = CarShareColors.PrincessUser2Bg,
                user2PillText = CarShareColors.PrincessUser2Text,
                timelineNowMarker = Color(0xFFB07D92),
                timelineTrackColor = Color(0xFFFCE7F0),
                bottomBarBg = Color.White,
                bottomBarIcon = Color(0xFF8A6676),
                isDark = false,
                appTheme = AppTheme.PRINCESS
            )
            AppTheme.YELLOW_OLED -> ThemeTokens(
                screenBackground = CarShareColors.OledBackground,
                cardBackground = CarShareColors.OledCard,
                primaryAccent = CarShareColors.OledYellow,
                textPrimary = CarShareColors.OledTextPrimary,
                textSecondary = CarShareColors.OledTextSecondary,
                statusGreen = CarShareColors.OledStatusGreen,
                statusRed = CarShareColors.OledStatusRed,
                statusCardBg = Color(0xFF1E1E1E),
                headerGradient = listOf(
                    CarShareColors.OledHeaderStart,
                    CarShareColors.OledHeaderMid1,
                    CarShareColors.OledHeaderMid2,
                    CarShareColors.OledHeaderEnd
                ),
                user1PillBg = CarShareColors.OledUser1Bg,
                user1PillText = CarShareColors.OledUser1Text,
                user2PillBg = CarShareColors.OledUser2Bg,
                user2PillText = CarShareColors.OledUser2Text,
                timelineNowMarker = Color(0xFFFFDE03),
                timelineTrackColor = Color(0xFF2E2E2E),
                bottomBarBg = Color(0xFF151515),
                bottomBarIcon = Color(0xFFE0E0E0),
                isDark = true,
                appTheme = AppTheme.YELLOW_OLED
            )
            AppTheme.DARK_BLUE -> ThemeTokens(
                screenBackground = CarShareColors.DarkBlueBackground,
                cardBackground = CarShareColors.DarkBlueCard,
                primaryAccent = CarShareColors.DarkBlueAccent,
                textPrimary = CarShareColors.DarkBlueTextPrimary,
                textSecondary = CarShareColors.DarkBlueTextSecondary,
                statusGreen = CarShareColors.DarkBlueStatusGreen,
                statusRed = CarShareColors.DarkBlueStatusRed,
                statusCardBg = Color(0xFF1E293B),
                headerGradient = listOf(
                    CarShareColors.DarkBlueHeaderStart,
                    CarShareColors.DarkBlueHeaderMid1,
                    CarShareColors.DarkBlueHeaderMid2,
                    CarShareColors.DarkBlueHeaderEnd
                ),
                user1PillBg = CarShareColors.DarkBlueUser1Bg,
                user1PillText = CarShareColors.DarkBlueUser1Text,
                user2PillBg = CarShareColors.DarkBlueUser2Bg,
                user2PillText = CarShareColors.DarkBlueUser2Text,
                timelineNowMarker = CarShareColors.DarkBlueAccent,
                timelineTrackColor = Color(0xFF26334D),
                bottomBarBg = CarShareColors.DarkBlueCard,
                bottomBarIcon = Color(0xFFE2E8F0),
                isDark = true,
                appTheme = AppTheme.DARK_BLUE
            )
        }
    }
}

val LocalThemeTokens = staticCompositionLocalOf {
    ThemeTokens.forTheme(AppTheme.STANDARD)
}

@Composable
fun CarShareTheme(
    appTheme: AppTheme = AppTheme.STANDARD,
    content: @Composable () -> Unit
) {
    val tokens = ThemeTokens.forTheme(appTheme)
    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.primaryAccent,
            background = tokens.screenBackground,
            surface = tokens.cardBackground,
            onPrimary = Color.Black,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    } else {
        lightColorScheme(
            primary = tokens.primaryAccent,
            background = tokens.screenBackground,
            surface = tokens.cardBackground,
            onPrimary = Color.White,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !tokens.isDark
            controller.isAppearanceLightNavigationBars = !tokens.isDark
        }
    }

    CompositionLocalProvider(LocalThemeTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
