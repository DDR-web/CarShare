package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.Prenotazione
import com.example.data.vehicle.VehicleCatalog
import com.example.ui.components.BottomNavBar
import com.example.ui.components.CarPlatformCard
import com.example.ui.components.CarOverlapExtra
import com.example.ui.components.HeaderStatusBar
import com.example.ui.components.SharedScheduleCard
import com.example.ui.components.animation.SaveConfirmationBadge
import com.example.ui.dialogs.AddBookingDialog
import com.example.ui.dialogs.FuelBatteryDialog
import com.example.ui.dialogs.ParkingFinderDialog
import com.example.ui.dialogs.ProfileCustomizationDialog
import com.example.ui.dialogs.SettingsDialog
import com.example.ui.dialogs.ShareGroupDialog
import com.example.ui.dialogs.UpdateDialog
import com.example.ui.dialogs.UsageStatsDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.CarShareTheme
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import com.example.update.AppUpdateManager
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: CarShareViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val fuelLevel by viewModel.fuelLevel.collectAsState()
    val currentLocation by viewModel.currentLocation.collectAsState()
    val parkedLocation by viewModel.parkedLocation.collectAsState()
    val isSavingParking by viewModel.isSavingParking.collectAsState()
    val isCarAvailable by viewModel.isCarAvailable.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isOnboardingBusy by viewModel.isOnboardingBusy.collectAsState()
    val onboardingError by viewModel.onboardingError.collectAsState()
    val isFirebaseConfigured by viewModel.isFirebaseConfigured.collectAsState()
    val driverProfiles by viewModel.driverProfiles.collectAsState()
    val groupMemberUids by viewModel.groupMemberUids.collectAsState()
    val groupOwnerUid by viewModel.groupOwnerUid.collectAsState()
    val currentUid by viewModel.currentUid.collectAsState()
    val canManageGroup = currentUid != null && groupOwnerUid == currentUid
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val updateDownloadState by viewModel.updateDownloadState.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateCheckMessage by viewModel.updateCheckMessage.collectAsState()
    val context = LocalContext.current

    // Silent automatic GitHub release check once at startup
    LaunchedEffect(Unit) {
        viewModel.checkForUpdates(manual = false)
    }

    LifecycleStartEffect(viewModel) {
        viewModel.setInForeground(true)
        onStopOrDispose {
            viewModel.setInForeground(false)
        }
    }

    val strings = AppStrings.forLanguage(settings.language)
    val vehicle = VehicleCatalog.findCarById(settings.carModelId) ?: VehicleCatalog.SKODA_FABIA

    if (!isFirebaseConfigured) {
        CarShareTheme(appTheme = settings.theme) {
            FirebaseSetupScreen(
                strings = strings,
                currentLanguage = settings.language,
                onLanguageChange = { viewModel.setLanguage(it) },
                onConfigReady = { viewModel.configureFirebase(it) },
                modifier = modifier
            )
        }
        return
    }

    if (settings.groupId.isNullOrBlank()) {
        CarShareTheme(appTheme = settings.theme) {
            GroupOnboardingScreen(
                strings = strings,
                isBusy = isOnboardingBusy,
                errorMessage = onboardingError,
                onClearError = { viewModel.clearOnboardingError() },
                onCreateGroup = { users, carModelId, propulsionType, onSuccess ->
                    viewModel.createGroup(users, carModelId, propulsionType, onSuccess)
                },
                onJoinGroup = { code, onSuccess ->
                    viewModel.joinGroup(code, onSuccess)
                },
                onSelectDeviceUser = { group, selectedUser ->
                    viewModel.completeGroupSelection(group, selectedUser)
                },
                modifier = modifier
            )
        }
        return
    }

    var selectedDateEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showFuelDialog by rememberSaveable { mutableStateOf(false) }
    var showAddBookingDialog by rememberSaveable { mutableStateOf(false) }
    var showShareGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showStatsDialog by rememberSaveable { mutableStateOf(false) }
    var showParkingDialog by rememberSaveable { mutableStateOf(false) }
    var bookingToEdit by remember { mutableStateOf<Prenotazione?>(null) }
    var hasRequestedPermissions by rememberSaveable { mutableStateOf(false) }
    var lastSmartTagPref by rememberSaveable { mutableStateOf(settings.useSmartTag) }

    var saveConfirmationMessage by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.refreshLocation()
        }
    }

    LaunchedEffect(settings.useSmartTag) {
        val toggledOn = settings.useSmartTag && !lastSmartTagPref
        lastSmartTagPref = settings.useSmartTag
        if (hasRequestedPermissions && !toggledOn) return@LaunchedEffect
        hasRequestedPermissions = true

        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (settings.useSmartTag && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            locationPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    CarShareTheme(appTheme = settings.theme) {
        Box(modifier = modifier.fillMaxSize()) {
            HomeScreenContent(
                userName = settings.currentDeviceUser?.takeIf { it.isNotBlank() } ?: settings.allUsers.firstOrNull() ?: settings.user1Name,
                profilePhotoUri = settings.profilePhotoUri,
                profileAvatarId = settings.profileAvatarId,
                isAvailable = isCarAvailable,
                vehicle = vehicle,
                propulsionType = settings.propulsionType,
                energyLevel = fuelLevel,
                locationText = currentLocation,
                uiState = uiState,
                selectedDate = selectedDate,
                user1Name = settings.user1Name,
                user2Name = settings.user2Name,
                allUsers = settings.allUsers,
                strings = strings,
                isRefreshing = isRefreshing,
                onRefresh = {
                    VibrationHelper.tick(context)
                    viewModel.refreshAll {
                        VibrationHelper.confirm(context)
                    }
                },
                onProfileClick = { showProfileDialog = true },
                onEnergyClick = { showFuelDialog = true },
                onLocationClick = {
                    showParkingDialog = true
                },
                onRetryClick = { viewModel.fetchPrenotazioni() },
                onDateSelected = { selectedDateEpochDay = it.toEpochDay() },
                onBookingClick = { booking ->
                    bookingToEdit = booking
                    showAddBookingDialog = true
                },
                onStatsClick = { showStatsDialog = true },
                onSettingsClick = {
                    viewModel.clearUpdateCheckMessage()
                    showSettingsDialog = true
                },
                onAddBookingClick = {
                    bookingToEdit = null
                    showAddBookingDialog = true
                }
            )

            // Dialogs
            if (showProfileDialog) {
                ProfileCustomizationDialog(
                    currentPhotoUri = settings.profilePhotoUri,
                    currentAvatarId = settings.profileAvatarId,
                    strings = strings,
                    onSave = { photo, avatar ->
                        viewModel.updateSettings(
                            settings.copy(profilePhotoUri = photo, profileAvatarId = avatar)
                        ) { success ->
                            if (success) {
                                saveConfirmationMessage = strings.profileUpdated
                            }
                        }
                    },
                    onDismiss = { showProfileDialog = false }
                )
            }

            if (showSettingsDialog) {
                SettingsDialog(
                    currentSettings = settings,
                    strings = strings,
                    onSaveSettings = { updated ->
                        viewModel.updateSettings(updated) { success ->
                            if (success) {
                                saveConfirmationMessage = AppStrings.forLanguage(updated.language).settingsSaved
                            }
                        }
                    },
                    onShowQrInviteClick = {
                        showSettingsDialog = false
                        showShareGroupDialog = true
                    },
                    onSetHomeGarageClick = {
                        viewModel.setCurrentGpsAsHomeGarage { success ->
                            if (success) {
                                saveConfirmationMessage = strings.homeGarageSet
                            }
                        }
                    },
                    onClearHomeGarageClick = {
                        viewModel.clearHomeGarage { success ->
                            if (success) {
                                saveConfirmationMessage = strings.homeGarageRemoved
                            }
                        }
                    },
                    onLeaveGroupClick = {
                        showSettingsDialog = false
                        viewModel.leaveGroup()
                    },
                    onChangeFirebaseClick = if (viewModel.isUsingRuntimeFirebase) {
                        {
                            showSettingsDialog = false
                            viewModel.resetFirebaseConfig()
                        }
                    } else null,
                    appVersion = BuildConfig.VERSION_NAME,
                    isCheckingUpdate = isCheckingUpdate,
                    updateStatusMessage = updateCheckMessage,
                    onCheckForUpdatesClick = { viewModel.checkForUpdates(manual = true) },
                    onDismiss = { showSettingsDialog = false }
                )
            }

            if (showFuelDialog) {
                FuelBatteryDialog(
                    initialLevel = fuelLevel ?: 50,
                    propulsionType = settings.propulsionType,
                    strings = strings,
                    onSave = { newLevel, onFinished ->
                        viewModel.updateFuelLevel(newLevel) { success ->
                            onFinished(success)
                        }
                    },
                    onDismiss = { savedSuccessfully ->
                        showFuelDialog = false
                        if (savedSuccessfully) {
                            saveConfirmationMessage = strings.levelUpdated
                        }
                    }
                )
            }

            if (showAddBookingDialog) {
                val currentBookings = (uiState as? UiState.Success)?.prenotazioni.orEmpty()
                AddBookingDialog(
                    initialDate = selectedDate,
                    existingBooking = bookingToEdit,
                    existingBookings = currentBookings,
                    user1Name = settings.user1Name,
                    user2Name = settings.user2Name,
                    allUsers = settings.allUsers,
                    currentDeviceUser = settings.currentDeviceUser,
                    currentUid = currentUid,
                    strings = strings,
                    onSave = { data, oraInizio, oraFine, conducente, note ->
                        val existing = bookingToEdit
                        if (existing != null) {
                            viewModel.updatePrenotazione(existing.id, data, oraInizio, oraFine, conducente, note) { success ->
                                if (success) {
                                    saveConfirmationMessage = strings.bookingUpdated
                                }
                            }
                        } else {
                            viewModel.addPrenotazione(data, oraInizio, oraFine, conducente, note) { success ->
                                if (success) {
                                    saveConfirmationMessage = strings.bookingCreated
                                }
                            }
                        }
                        showAddBookingDialog = false
                        bookingToEdit = null
                    },
                    onDelete = bookingToEdit?.let { existing ->
                        {
                            viewModel.deletePrenotazione(existing.id) { success ->
                                if (success) {
                                    saveConfirmationMessage = strings.bookingDeleted
                                }
                            }
                            showAddBookingDialog = false
                            bookingToEdit = null
                        }
                    },
                    onDismiss = {
                        showAddBookingDialog = false
                        bookingToEdit = null
                    }
                )
            }

            if (showShareGroupDialog && !settings.inviteCode.isNullOrBlank()) {
                ShareGroupDialog(
                    inviteCode = settings.inviteCode.orEmpty(),
                    memberUids = groupMemberUids,
                    currentUid = currentUid,
                    canManageGroup = canManageGroup,
                    strings = strings,
                    onRotateInviteCode = {
                        viewModel.rotateInviteCode { success ->
                            if (success) {
                                saveConfirmationMessage = strings.inviteCodeRotated
                            }
                        }
                    },
                    onRemoveMember = { targetUid ->
                        viewModel.removeMember(targetUid) { success ->
                            if (success) {
                                saveConfirmationMessage = strings.deviceRemoved
                            }
                        }
                    },
                    onDismiss = { showShareGroupDialog = false }
                )
            }

            if (showStatsDialog) {
                val allBookings = (uiState as? UiState.Success)?.prenotazioni.orEmpty()
                UsageStatsDialog(
                    bookings = allBookings,
                    allUsers = settings.allUsers,
                    driverProfiles = driverProfiles,
                    currentDeviceUser = settings.currentDeviceUser ?: settings.allUsers.firstOrNull(),
                    localProfilePhotoUri = settings.profilePhotoUri,
                    localProfileAvatarId = settings.profileAvatarId,
                    strings = strings,
                    onDismiss = { showStatsDialog = false }
                )
            }

            if (showParkingDialog) {
                ParkingFinderDialog(
                    parkedLocation = parkedLocation,
                    homeLat = settings.homeLat,
                    homeLon = settings.homeLon,
                    homeAddressHint = settings.homeAddressHint,
                    useSmartTag = settings.useSmartTag,
                    smartTagName = settings.smartTagName,
                    isSavingParking = isSavingParking,
                    strings = strings,
                    onParkAt = { lat, lon, note, onFinished ->
                        viewModel.saveParkedLocationAt(lat, lon, note) { success ->
                            onFinished(success)
                            if (success) {
                                saveConfirmationMessage = strings.parkingSaved
                            }
                        }
                    },
                    onClearParking = { onFinished ->
                        viewModel.clearParkedLocation { success ->
                            onFinished(success)
                            if (success) {
                                saveConfirmationMessage = strings.parkingCleared
                            }
                        }
                    },
                    onDismiss = { showParkingDialog = false }
                )
            }

            val releaseToShow = availableUpdate
            if (releaseToShow != null) {
                UpdateDialog(
                    currentVersion = BuildConfig.VERSION_NAME,
                    release = releaseToShow,
                    downloadState = updateDownloadState,
                    strings = strings,
                    onStartDownload = { viewModel.startUpdateDownload() },
                    onCancelDownload = { viewModel.cancelUpdateDownload() },
                    onInstallApk = { apkFile ->
                        try {
                            context.startActivity(AppUpdateManager.createInstallApkIntent(context, apkFile))
                        } catch (_: Exception) {}
                    },
                    onOpenInstallPermission = {
                        try {
                            context.startActivity(AppUpdateManager.createInstallPermissionIntent(context))
                        } catch (_: Exception) {}
                    },
                    onDismiss = { viewModel.dismissUpdateDialog() }
                )
            }

            // Centered Animated Save Confirmation Badge (drawn on top of all views)
            SaveConfirmationBadge(
                message = saveConfirmationMessage,
                subtitle = strings.operationCompleted,
                onDismiss = { saveConfirmationMessage = null },
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    userName: String,
    profilePhotoUri: String?,
    profileAvatarId: String?,
    isAvailable: Boolean,
    vehicle: com.example.data.vehicle.VehicleModel,
    propulsionType: com.example.data.vehicle.PropulsionType,
    energyLevel: Int?,
    locationText: String,
    uiState: UiState,
    selectedDate: LocalDate,
    user1Name: String,
    user2Name: String,
    allUsers: List<String>,
    strings: AppStrings,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onEnergyClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onDateSelected: (LocalDate) -> Unit = {},
    onBookingClick: (Prenotazione) -> Unit = {},
    onStatsClick: (() -> Unit)? = null,
    onSettingsClick: () -> Unit = {},
    onAddBookingClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.screenBackground)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Tall, ultra-soft top backdrop gradient that fades seamlessly into screenBackground behind CarPlatformCard
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(Brush.verticalGradient(tokens.headerGradient))
                )

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Top header with status badge and personalized greeting
                    HeaderStatusBar(
                        userName = userName,
                        profilePhotoUri = profilePhotoUri,
                        profileAvatarId = profileAvatarId,
                        isAvailable = isAvailable,
                        strings = strings,
                        onProfileClick = onProfileClick,
                        showOwnBackground = false
                    )

                // 3D Car Platform Card with Fuel/Battery and Location telemetry
                CarPlatformCard(
                    vehicle = vehicle,
                    propulsionType = propulsionType,
                    energyLevel = energyLevel,
                    locationText = locationText,
                    strings = strings,
                    onEnergyClick = onEnergyClick,
                    modifier = Modifier.layout { measurable, constraints ->
                        val up = CarOverlapExtra.roundToPx()
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height - up) {
                            placeable.place(0, -up)
                        }
                    },
                    onLocationClick = onLocationClick
                )

                if (uiState is UiState.Error) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = tokens.statusRed.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.message,
                                color = tokens.statusRed,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = onRetryClick) {
                                Text(
                                    text = strings.retry,
                                    color = tokens.statusRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Shared Schedule Card with weekly selector and timeline
                val bookings = when (uiState) {
                    is UiState.Success -> uiState.prenotazioni
                    else -> emptyList()
                }

                SharedScheduleCard(
                    selectedDate = selectedDate,
                    bookings = bookings,
                    user1Name = user1Name,
                    user2Name = user2Name,
                    allUsers = allUsers,
                    strings = strings,
                    onDateSelected = onDateSelected,
                    onBookingClick = onBookingClick,
                    onStatsClick = onStatsClick
                )

                // Extra bottom padding so content never touches or gets covered by the floating dock
                Spacer(modifier = Modifier.height(98.dp))
                }
            }
        }

        // Floating Bottom Navigation Dock
        BottomNavBar(
            propulsionType = propulsionType,
            onSettingsClick = onSettingsClick,
            onAddBookingClick = onAddBookingClick,
            onEnergyClick = onEnergyClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Preview(
    name = "Phone - Standard Theme",
    showBackground = true,
    device = "spec:width=411dp,height=891dp,dpi=420"
)
@Composable
fun HomeScreenPreview() {
    CarShareTheme(appTheme = AppTheme.STANDARD) {
        HomeScreenContent(
            userName = "Alex",
            profilePhotoUri = null,
            profileAvatarId = "cat",
            isAvailable = true,
            vehicle = VehicleCatalog.SKODA_FABIA,
            propulsionType = com.example.data.vehicle.PropulsionType.FUEL,
            energyLevel = 78,
            locationText = "Garage di Casa",
            uiState = UiState.Success(
                listOf(
                    Prenotazione("1", LocalDate.now().toString(), "10:00", "12:30", "Alex", "Spesa"),
                    Prenotazione("2", LocalDate.now().toString(), "15:00", "18:00", "Sara", "Palestra")
                )
            ),
            selectedDate = LocalDate.now(),
            user1Name = "Alex",
            user2Name = "Sara",
            allUsers = listOf("Alex", "Sara"),
            strings = AppStrings.forLanguage("it")
        )
    }
}

@Preview(
    name = "Phone - OLED Dark Theme",
    showBackground = true,
    device = "spec:width=411dp,height=891dp,dpi=420"
)
@Composable
fun HomeScreenOledPreview() {
    CarShareTheme(appTheme = AppTheme.YELLOW_OLED) {
        HomeScreenContent(
            userName = "Sara",
            profilePhotoUri = null,
            profileAvatarId = "fox",
            isAvailable = false,
            vehicle = VehicleCatalog.SKODA_FABIA,
            propulsionType = com.example.data.vehicle.PropulsionType.BATTERY,
            energyLevel = 92,
            locationText = "Via Roma 12, Milano",
            uiState = UiState.Success(
                listOf(
                    Prenotazione("1", LocalDate.now().toString(), "09:00", "19:00", "Sara", "Lavoro")
                )
            ),
            selectedDate = LocalDate.now(),
            user1Name = "Alex",
            user2Name = "Sara",
            allUsers = listOf("Alex", "Sara"),
            strings = AppStrings.forLanguage("it")
        )
    }
}
