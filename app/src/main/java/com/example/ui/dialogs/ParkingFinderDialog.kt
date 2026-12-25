package com.example.ui.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.ParkedLocation
import com.example.data.location.BleProximityBand
import com.example.data.location.BleTagReading
import com.example.data.location.CompassSensorHelper
import com.example.data.location.LocationService
import com.example.data.location.ParkingFinderMath
import com.example.ui.components.parking.AirTagCompassCanvas
import com.example.ui.components.parking.ParkingOsmMapView
import com.example.ui.components.parking.ParkingPinPickerMapView
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ParkingFinderTab {
    COMPASS,
    MAP
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParkingFinderDialog(
    parkedLocation: ParkedLocation?,
    homeLat: Double?,
    homeLon: Double?,
    homeAddressHint: String?,
    useSmartTag: Boolean,
    smartTagName: String,
    isSavingParking: Boolean,
    strings: AppStrings,
    onParkAt: (lat: Double, lon: Double, note: String, onFinished: (Boolean) -> Unit) -> Unit,
    onClearParking: (onFinished: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(ParkingFinderTab.COMPASS) }
    var isPickingPin by remember { mutableStateOf(false) }
    var isMapInteracting by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf(parkedLocation?.note ?: "") }
    LaunchedEffect(parkedLocation?.note, isPickingPin) {
        if (!isPickingPin) {
            noteInput = parkedLocation?.note ?: ""
        }
    }
    var statusError by remember { mutableStateOf<String?>(null) }

    // Coordinates currently selected in the manual pin-picker
    var pickedLat by remember { mutableDoubleStateOf(0.0) }
    var pickedLon by remember { mutableDoubleStateOf(0.0) }
    var hasPickedInitialCoords by remember { mutableStateOf(false) }
    var pickedAddressPreview by remember { mutableStateOf("") }

    var hasLocationPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var btPermissionTrigger by remember { mutableIntStateOf(0) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPerm = granted
    }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        btPermissionTrigger++
    }

    // High-frequency, zero-batching live GPS location while dialog is open
    var liveLocation by remember { mutableStateOf<Location?>(null) }
    LaunchedEffect(hasLocationPerm) {
        if (hasLocationPerm) {
            LocationService.observeLiveDeviceLocation(context).collect { loc ->
                liveLocation = loc
                // If user opened pin-picker before first GPS fix arrived, snap initial center automatically
                if (isPickingPin && !hasPickedInitialCoords) {
                    pickedLat = loc.latitude
                    pickedLon = loc.longitude
                    hasPickedInitialCoords = true
                }
            }
        }
    }

    // Debounced reverse-geocoding address preview while moving the pin in Pin-Picker mode
    LaunchedEffect(isPickingPin, hasPickedInitialCoords, pickedLat, pickedLon) {
        if (isPickingPin && hasPickedInitialCoords) {
            delay(380L)
            pickedAddressPreview = LocationService.resolveAddressForCoordinates(
                context = context,
                lat = pickedLat,
                lon = pickedLon,
                fallback = strings.defaultLocation,
                homeLat = homeLat,
                homeLon = homeLon,
                homeAddressHint = homeAddressHint
            )
        }
    }

    // Live compass azimuth while dialog is open on Compass tab (and not in pin-picker mode)
    var deviceHeadingDeg by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(selectedTab, parkedLocation != null, isPickingPin) {
        if (!isPickingPin && selectedTab == ParkingFinderTab.COMPASS && parkedLocation != null) {
            CompassSensorHelper.observeDeviceHeadingDegrees(
                context = context,
                locationProvider = { liveLocation }
            ).collect { heading ->
                deviceHeadingDeg = heading
            }
        }
    }

    // Live BLE Smart Tag RSSI radar while on Compass tab
    var bleReading by remember { mutableStateOf(BleTagReading()) }
    LaunchedEffect(selectedTab, useSmartTag, smartTagName, btPermissionTrigger, isPickingPin) {
        if (!isPickingPin && selectedTab == ParkingFinderTab.COMPASS && (useSmartTag || smartTagName.isNotBlank())) {
            LocationService.observeSmartTagRssi(context, smartTagName).collect { reading ->
                bleReading = reading
            }
        }
    }

    val installedTagApps = remember(context) {
        CompassSensorHelper.findInstalledTagApps(context)
    }

    // Compute live distance & relative arrow angle
    val distanceMeters: Double? = remember(liveLocation, parkedLocation) {
        val loc = liveLocation
        val parked = parkedLocation
        if (loc != null && parked != null) {
            LocationService.haversineMeters(loc.latitude, loc.longitude, parked.lat, parked.lon)
        } else null
    }
    val relativeAngleDeg: Float? = remember(liveLocation, parkedLocation, deviceHeadingDeg) {
        val loc = liveLocation
        val parked = parkedLocation
        val heading = deviceHeadingDeg
        if (loc != null && parked != null && heading != null) {
            val bearing = ParkingFinderMath.bearingDegrees(loc.latitude, loc.longitude, parked.lat, parked.lon)
            ParkingFinderMath.relativeArrowAngle(bearing, heading)
        } else null
    }

    fun startPinPicker() {
        statusError = null
        val startLat = liveLocation?.latitude ?: parkedLocation?.lat ?: homeLat
        val startLon = liveLocation?.longitude ?: parkedLocation?.lon ?: homeLon
        if (startLat != null && startLon != null) {
            pickedLat = startLat
            pickedLon = startLon
            hasPickedInitialCoords = true
        } else {
            hasPickedInitialCoords = false
        }
        pickedAddressPreview = ""
        isPickingPin = true
    }

    Dialog(
        onDismissRequest = { if (!isSavingParking) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, tokens.surfaceBorder),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState(), enabled = !isMapInteracting)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.primaryAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPickingPin) Icons.Default.LocalParking else Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isPickingPin) strings.parkingPickPinTitle else strings.parkingTitle,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            if (isPickingPin && hasPickedInitialCoords) {
                                Text(
                                    text = pickedAddressPreview.ifBlank {
                                        String.format(Locale.US, "%.5f, %.5f", pickedLat, pickedLon)
                                    },
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (!isPickingPin && parkedLocation != null) {
                                Text(
                                    text = parkedLocation.address.ifBlank { strings.defaultLocation },
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        enabled = !isSavingParking,
                        onClick = {
                            VibrationHelper.click(context)
                            if (isPickingPin) {
                                isPickingPin = false
                            } else {
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = tokens.textSecondary
                        )
                    }
                }

                if (isPickingPin) {
                    // INTERACTIVE PIN-PICKER MODE: Preview & manually adjust exact car position on map
                    Spacer(modifier = Modifier.height(14.dp))

                    if (!hasPickedInitialCoords) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(tokens.timelineTrackColor.copy(alpha = 0.35f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = tokens.primaryAccent,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.parkingWaitingGps,
                                fontSize = 14.sp,
                                color = tokens.textSecondary
                            )
                        }
                    } else {
                        ParkingPinPickerMapView(
                            initialLat = pickedLat,
                            initialLon = pickedLon,
                            userLocation = liveLocation,
                            hintText = strings.parkingPickPinHint,
                            recenterContentDescription = strings.parkingMyLocation,
                            onCenterChanged = { lat, lon ->
                                pickedLat = lat
                                pickedLon = lon
                            },
                            onMapTouchChanged = { isMapInteracting = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(120) },
                        label = { Text(strings.parkingNoteLabel) },
                        placeholder = { Text(strings.parkingNotePlaceholder) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    if (statusError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusError.orEmpty(),
                            fontSize = 12.sp,
                            color = tokens.statusRed
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                VibrationHelper.click(context)
                                isPickingPin = false
                                statusError = null
                            },
                            enabled = !isSavingParking,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = strings.cancel,
                                color = tokens.textSecondary,
                                fontSize = 13.sp
                            )
                        }

                        Button(
                            onClick = {
                                VibrationHelper.click(context)
                                statusError = null
                                if (!hasPickedInitialCoords) {
                                    statusError = strings.parkingSaveError
                                    return@Button
                                }
                                onParkAt(pickedLat, pickedLon, noteInput) { success ->
                                    if (success) {
                                        VibrationHelper.confirm(context)
                                        isPickingPin = false
                                    } else {
                                        statusError = strings.parkingSaveError
                                    }
                                }
                            },
                            enabled = !isSavingParking && hasPickedInitialCoords,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
                        ) {
                            if (isSavingParking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.2.dp,
                                    color = if (tokens.isDark) Color.Black else Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.saving, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.parkingConfirmPin,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    // NORMAL VIEW MODE (Compass Tab / Map Tab / Empty State)
                    if (parkedLocation != null) {
                        val timeText = formatParkedTimestamp(parkedLocation.parkedAt)
                        if (parkedLocation.parkedBy.isNotBlank() || timeText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.parkedByLabel(
                                    parkedLocation.parkedBy.ifBlank { "—" },
                                    timeText
                                ),
                                fontSize = 12.sp,
                                color = tokens.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (parkedLocation.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primaryAccent.copy(alpha = 0.10f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Notes,
                                    contentDescription = null,
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = parkedLocation.note,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Segmented 2-Tab Switcher (Compass | Map)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.55f else 0.7f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ParkingTabButton(
                                selected = selectedTab == ParkingFinderTab.COMPASS,
                                icon = Icons.Default.Explore,
                                label = strings.parkingTabCompass,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    VibrationHelper.click(context)
                                    selectedTab = ParkingFinderTab.COMPASS
                                }
                            )
                            ParkingTabButton(
                                selected = selectedTab == ParkingFinderTab.MAP,
                                icon = Icons.Default.Map,
                                label = strings.parkingTabMap,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    VibrationHelper.click(context)
                                    selectedTab = ParkingFinderTab.MAP
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        when (selectedTab) {
                            ParkingFinderTab.COMPASS -> {
                                if (!hasLocationPerm) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = strings.parkingWaitingGps,
                                            fontSize = 14.sp,
                                            color = tokens.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = {
                                                locationPermLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
                                        ) {
                                            Text(strings.parkingGrantLocationPermission)
                                        }
                                    }
                                } else {
                                    AirTagCompassCanvas(
                                        distanceMeters = distanceMeters,
                                        relativeAngleDeg = relativeAngleDeg,
                                        gpsAccuracyMeters = liveLocation?.accuracy,
                                        strings = strings
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                SmartTagRadarCard(
                                    bleReading = bleReading,
                                    smartTagEnabled = useSmartTag || smartTagName.isNotBlank(),
                                    installedTagApps = installedTagApps,
                                    strings = strings,
                                    onRequestBtPermission = {
                                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            arrayOf(
                                                Manifest.permission.BLUETOOTH_SCAN,
                                                Manifest.permission.BLUETOOTH_CONNECT
                                            )
                                        } else {
                                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                        }
                                        btPermLauncher.launch(perms)
                                    },
                                    onOpenTagApp = { pkg ->
                                        VibrationHelper.click(context)
                                        CompassSensorHelper.launchTagApp(context, pkg)
                                    }
                                )
                            }

                            ParkingFinderTab.MAP -> {
                                ParkingOsmMapView(
                                    parkedLocation = parkedLocation,
                                    userLocation = liveLocation,
                                    strings = strings,
                                    onMapTouchChanged = { isMapInteracting = it }
                                )
                            }
                        }
                    } else {
                        // Empty State
                        Spacer(modifier = Modifier.height(18.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.35f else 0.45f))
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalParking,
                                    contentDescription = null,
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.parkingNoSpotTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.parkingNoSpotSubtitle,
                                fontSize = 13.sp,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (parkedLocation != null) {
                            OutlinedButton(
                                onClick = {
                                    VibrationHelper.click(context)
                                    statusError = null
                                    onClearParking { success ->
                                        if (success) {
                                            VibrationHelper.confirm(context)
                                        }
                                    }
                                },
                                enabled = !isSavingParking,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.parkingMarkAtHome,
                                    color = tokens.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Button(
                            onClick = {
                                VibrationHelper.click(context)
                                if (!hasLocationPerm) {
                                    locationPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                    return@Button
                                }
                                startPinPicker()
                            },
                            enabled = !isSavingParking,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.parkHereAction,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParkingTabButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) tokens.cardBackground else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) tokens.primaryAccent else tokens.textSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.textPrimary else tokens.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartTagRadarCard(
    bleReading: BleTagReading,
    smartTagEnabled: Boolean,
    installedTagApps: List<com.example.data.location.ExternalTagApp>,
    strings: AppStrings,
    onRequestBtPermission: () -> Unit,
    onOpenTagApp: (String) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val band = ParkingFinderMath.classifyBleRssi(bleReading.rssi)

    val signalColor = when (band) {
        BleProximityBand.VERY_CLOSE -> tokens.statusGreen
        BleProximityBand.CLOSE -> tokens.primaryAccent
        BleProximityBand.NEARBY -> Color(0xFFF59E0B)
        BleProximityBand.FAR -> tokens.textSecondary
        BleProximityBand.NOT_FOUND -> tokens.textSecondary
    }

    val statusText = when {
        bleReading.missingPermission -> strings.parkingBleGrantPermission
        bleReading.bluetoothOff -> strings.parkingBleOff
        !smartTagEnabled -> strings.parkingBleSearching
        band == BleProximityBand.VERY_CLOSE -> strings.parkingBleVeryClose
        band == BleProximityBand.CLOSE -> strings.parkingBleClose
        band == BleProximityBand.NEARBY -> strings.parkingBleNearby
        band == BleProximityBand.FAR -> strings.parkingBleFar
        else -> strings.parkingBleSearching
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, tokens.timelineTrackColor, RoundedCornerShape(16.dp))
            .background(tokens.timelineTrackColor.copy(alpha = if (tokens.isDark) 0.28f else 0.35f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.BluetoothSearching,
                    contentDescription = null,
                    tint = signalColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = strings.parkingSmartTagRadarTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (bleReading.rssi != null) {
                            "$statusText (${bleReading.rssi} dBm)"
                        } else {
                            statusText
                        },
                        fontSize = 12.sp,
                        color = signalColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (bleReading.missingPermission) {
                OutlinedButton(
                    onClick = onRequestBtPermission,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("BT", fontSize = 12.sp, color = tokens.primaryAccent)
                }
            } else {
                val activeBars = when (band) {
                    BleProximityBand.VERY_CLOSE -> 4
                    BleProximityBand.CLOSE -> 3
                    BleProximityBand.NEARBY -> 2
                    BleProximityBand.FAR -> 1
                    BleProximityBand.NOT_FOUND -> 0
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (bar in 1..4) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height((6 + bar * 4).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (bar <= activeBars) signalColor
                                    else tokens.textSecondary.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
            }
        }

        if (installedTagApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                installedTagApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.cardBackground)
                            .border(1.dp, tokens.timelineTrackColor, RoundedCornerShape(10.dp))
                            .clickable { onOpenTagApp(app.packageName) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.parkingOpenTagApp} ${app.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryAccent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatParkedTimestamp(epochMillis: Long?): String {
    if (epochMillis == null || epochMillis <= 0L) return ""
    return try {
        val zone = ZoneId.systemDefault()
        val dt = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val today = LocalDate.now(zone)
        if (dt.toLocalDate() == today) {
            dt.format(DateTimeFormatter.ofPattern("HH:mm"))
        } else {
            dt.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
        }
    } catch (_: Exception) {
        ""
    }
}
