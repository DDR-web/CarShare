package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DriverProfile
import com.example.data.ParkedLocation
import com.example.data.Prenotazione
import com.example.data.settings.UserSettings
import com.example.data.vehicle.PropulsionType
import com.example.data.vehicle.VehicleCatalog
import com.example.ui.AppTheme
import com.example.ui.FirebaseSetupScreen
import com.example.ui.GroupOnboardingScreen
import com.example.ui.HomeScreenContent
import com.example.ui.UiState
import com.example.ui.components.animation.BatteryAnimation
import com.example.ui.components.animation.FuelAnimationState
import com.example.ui.components.animation.JerrycanAnimation
import com.example.ui.dialogs.AddBookingDialog
import com.example.ui.dialogs.AnimationDirection
import com.example.ui.dialogs.FuelBatteryDialog
import com.example.ui.dialogs.ParkingFinderDialog
import com.example.ui.dialogs.ProfileCustomizationDialog
import com.example.ui.dialogs.SettingsDialog
import com.example.ui.dialogs.ShareGroupDialog
import com.example.ui.dialogs.UsageStatsDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.CarShareTheme
import com.example.ui.theme.LocalThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ScreenshotGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = intent.getStringExtra("screen") ?: "home_standard"
        setContent {
            RenderShowcase(screen)
        }
    }
}

@Composable
private fun RenderShowcase(screen: String) {
    val today = LocalDate.now()
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val strings = AppStrings.forLanguage("it")

    val sampleBookings = listOf(
        Prenotazione("b1", today.format(fmt), "09:00", "11:30", "Alex", "Spesa centro", "uid-1"),
        Prenotazione("b2", today.format(fmt), "12:00", "15:00", "Sara", "Lavoro", "uid-2"),
        Prenotazione("b4", today.minusDays(2).format(fmt), "10:00", "16:00", "Sara", "Gita", "uid-2"),
        Prenotazione("b5", today.minusDays(3).format(fmt), "14:00", "19:30", "Alex", "Famiglia", "uid-1"),
        Prenotazione("b6", today.minusDays(4).format(fmt), "08:00", "11:00", "Marco", "Ufficio", "uid-3")
    )

    val sampleSettings = UserSettings(
        allUsers = listOf("Alex", "Sara", "Marco"),
        currentDeviceUser = "Alex",
        language = "it",
        theme = AppTheme.STANDARD,
        carModelId = "skoda_fabia",
        propulsionType = PropulsionType.FUEL,
        profileAvatarId = "cat",
        groupId = "demo-group",
        inviteCode = "K7M4P9",
        homeLat = 45.4642,
        homeLon = 9.1900,
        homeAddressHint = "Via Brera 12"
    )

    val sampleProfiles = listOf(
        DriverProfile("alex", "Alex", "cat", null),
        DriverProfile("sara", "Sara", "fox", null),
        DriverProfile("marco", "Marco", "dog", null)
    )

    val baseHome: @Composable (AppTheme, Boolean, PropulsionType, Int, String) -> Unit =
        { theme, avail, prop, lvl, loc ->
            CarShareTheme(appTheme = theme) {
                HomeScreenContent(
                    userName = "Alex",
                    profilePhotoUri = null,
                    profileAvatarId = "cat",
                    isAvailable = avail,
                    vehicle = VehicleCatalog.SKODA_FABIA,
                    propulsionType = prop,
                    energyLevel = lvl,
                    locationText = loc,
                    uiState = UiState.Success(sampleBookings),
                    selectedDate = today,
                    user1Name = "Alex",
                    user2Name = "Sara",
                    allUsers = listOf("Alex", "Sara", "Marco"),
                    strings = strings,
                    onStatsClick = {}
                )
            }
        }

    when (screen) {
        "home_standard" -> baseHome(AppTheme.STANDARD, true, PropulsionType.FUEL, 64, "Garage di Casa")
        "home_dark_blue" -> baseHome(AppTheme.DARK_BLUE, false, PropulsionType.BATTERY, 82, "Corso Buenos Aires, Milano")
        "home_yellow_oled" -> baseHome(AppTheme.YELLOW_OLED, true, PropulsionType.FUEL, 22, "Via Roma 12, Milano")
        "home_princess" -> baseHome(AppTheme.PRINCESS, true, PropulsionType.FUEL, 78, "Garage di Casa")
        "fuel_gauge" -> CarShareTheme(AppTheme.STANDARD) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.STANDARD, true, PropulsionType.FUEL, 36, "Garage di Casa")
                FuelBatteryDialog(36, PropulsionType.FUEL, strings, { _, cb -> cb(true) }, {})
            }
        }
        "fuel_refill_anim" -> AnimationShowcaseStage(
            theme = AppTheme.STANDARD,
            eyebrow = "ANIMAZIONE RIFORNIMENTO",
            title = "Refill Carburante"
        ) {
            JerrycanAnimation(
                percentage = 24f,
                targetPercentage = 86f,
                state = FuelAnimationState.REFUELING,
                staticProgressOverride = 0.62f
            )
        }
        "fuel_empty_anim" -> AnimationShowcaseStage(
            theme = AppTheme.DARK_BLUE,
            eyebrow = "ANIMAZIONE CONSUMO / RISERVA",
            title = "Empty Carburante"
        ) {
            JerrycanAnimation(
                percentage = 68f,
                targetPercentage = 14f,
                state = FuelAnimationState.DRAINING,
                staticProgressOverride = 0.82f
            )
        }
        "battery_charge_anim" -> AnimationShowcaseStage(
            theme = AppTheme.YELLOW_OLED,
            eyebrow = "ANIMAZIONE RICARICA EV",
            title = "Battery Refill"
        ) {
            BatteryAnimation(
                initialLevel = 22,
                targetLevel = 92,
                direction = AnimationDirection.INCREASE,
                showAnimatedLabel = true,
                staticProgressOverride = 0.64f
            )
        }
        "battery_empty_anim" -> AnimationShowcaseStage(
            theme = AppTheme.PRINCESS,
            eyebrow = "ANIMAZIONE SCARICA EV",
            title = "Battery Empty"
        ) {
            BatteryAnimation(
                initialLevel = 72,
                targetLevel = 12,
                direction = AnimationDirection.DECREASE,
                showAnimatedLabel = true,
                staticProgressOverride = 0.84f
            )
        }
        "add_booking" -> CarShareTheme(AppTheme.STANDARD) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.STANDARD, true, PropulsionType.FUEL, 64, "Garage di Casa")
                AddBookingDialog(
                    initialDate = today,
                    existingBookings = sampleBookings,
                    user1Name = "Alex",
                    user2Name = "Sara",
                    allUsers = listOf("Alex", "Sara", "Marco"),
                    currentDeviceUser = "Alex",
                    strings = strings,
                    onSave = { _, _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        "settings" -> CarShareTheme(AppTheme.DARK_BLUE) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.DARK_BLUE, false, PropulsionType.BATTERY, 82, "Corso Buenos Aires")
                SettingsDialog(
                    currentSettings = sampleSettings.copy(theme = AppTheme.DARK_BLUE, propulsionType = PropulsionType.BATTERY),
                    strings = strings,
                    onSaveSettings = {},
                    onShowQrInviteClick = {},
                    onSetHomeGarageClick = {},
                    onLeaveGroupClick = {},
                    onCheckForUpdatesClick = {},
                    onDismiss = {}
                )
            }
        }
        "share_group" -> CarShareTheme(AppTheme.STANDARD) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.STANDARD, true, PropulsionType.FUEL, 64, "Garage di Casa")
                ShareGroupDialog(
                    inviteCode = "K7M4P9",
                    memberUids = listOf("a8f91d22c341", "b12cd091e4f8", "99ae4402bc71"),
                    currentUid = "a8f91d22c341",
                    canManageGroup = true,
                    strings = strings,
                    onRotateInviteCode = {},
                    onRemoveMember = {},
                    onDismiss = {}
                )
            }
        }
        "usage_stats" -> CarShareTheme(AppTheme.STANDARD) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.STANDARD, true, PropulsionType.FUEL, 64, "Garage di Casa")
                UsageStatsDialog(
                    bookings = sampleBookings,
                    allUsers = listOf("Alex", "Sara", "Marco"),
                    driverProfiles = sampleProfiles,
                    currentDeviceUser = "Alex",
                    localProfilePhotoUri = null,
                    localProfileAvatarId = "cat",
                    strings = strings,
                    onDismiss = {}
                )
            }
        }
        "parking_finder" -> CarShareTheme(AppTheme.DARK_BLUE) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.DARK_BLUE, true, PropulsionType.FUEL, 64, "Piazza Duomo, Milano")
                ParkingFinderDialog(
                    parkedLocation = ParkedLocation(
                        lat = 45.4642,
                        lon = 9.1900,
                        address = "Piazza Duomo, Milano",
                        note = "Piano -2, colonna B4",
                        parkedBy = "Sara",
                        parkedAt = System.currentTimeMillis() - 3600_000L
                    ),
                    homeLat = 45.47,
                    homeLon = 9.20,
                    homeAddressHint = "Via Brera 12",
                    useSmartTag = false,
                    smartTagName = "SmartTag",
                    isSavingParking = false,
                    strings = strings,
                    onParkAt = { _, _, _, cb -> cb(true) },
                    onClearParking = { cb -> cb(true) },
                    onDismiss = {}
                )
            }
        }
        "profile_dialog" -> CarShareTheme(AppTheme.PRINCESS) {
            Box(Modifier.fillMaxSize()) {
                baseHome(AppTheme.PRINCESS, true, PropulsionType.FUEL, 78, "Garage di Casa")
                ProfileCustomizationDialog(
                    currentPhotoUri = null,
                    currentAvatarId = "fox",
                    strings = strings,
                    onSave = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        "onboarding" -> CarShareTheme(AppTheme.STANDARD) {
            GroupOnboardingScreen(
                strings = strings,
                isBusy = false,
                errorMessage = null,
                onClearError = {},
                onCreateGroup = { _, _, _, _ -> },
                onJoinGroup = { _, _ -> },
                onSelectDeviceUser = { _, _ -> }
            )
        }
        "firebase_setup" -> CarShareTheme(AppTheme.DARK_BLUE) {
            FirebaseSetupScreen(
                strings = strings,
                currentLanguage = "it",
                onLanguageChange = {},
                onConfigReady = {}
            )
        }
    }
}

@Composable
private fun AnimationShowcaseStage(
    theme: AppTheme,
    eyebrow: String,
    title: String,
    content: @Composable () -> Unit
) {
    CarShareTheme(appTheme = theme) {
        val tokens = LocalThemeTokens.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.screenBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(tokens.cardBackground)
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(28.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = eyebrow,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp,
                    color = tokens.primaryAccent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.subtleSurface)
                        .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(22.dp))
                        .padding(vertical = 22.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }
        }
    }
}
