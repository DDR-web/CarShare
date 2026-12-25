package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.settings.UserSettings
import com.example.data.vehicle.PropulsionType
import com.example.data.vehicle.VehicleCatalog
import com.example.ui.AppTheme
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.delay

private enum class HomeGarageDialogStep {
    NONE,
    MANAGE,
    CONFIRM_CHANGE,
    CONFIRM_REMOVE
}

@Composable
fun SettingsDialog(
    currentSettings: UserSettings,
    strings: AppStrings,
    onSaveSettings: (UserSettings) -> Unit,
    onShowQrInviteClick: () -> Unit,
    onSetHomeGarageClick: () -> Unit,
    onClearHomeGarageClick: () -> Unit = {},
    onLeaveGroupClick: () -> Unit,
    onChangeFirebaseClick: (() -> Unit)? = null,
    appVersion: String = BuildConfig.VERSION_NAME,
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    onCheckForUpdatesClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    var userList by remember {
        mutableStateOf(
            if (currentSettings.allUsers.size >= 2) currentSettings.allUsers.toList()
            else listOf(currentSettings.user1Name.ifBlank { "Sarah" }, currentSettings.user2Name.ifBlank { "Tom" })
        )
    }
    var currentDeviceUserIndex by remember {
        val initialUsers = if (currentSettings.allUsers.size >= 2) currentSettings.allUsers
        else listOf(currentSettings.user1Name.ifBlank { "Sarah" }, currentSettings.user2Name.ifBlank { "Tom" })
        val idx = initialUsers.indexOfFirst {
            currentSettings.currentDeviceUser != null && it.equals(currentSettings.currentDeviceUser, ignoreCase = true)
        }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    var lang by remember { mutableStateOf(currentSettings.language) }
    var theme by remember { mutableStateOf(currentSettings.theme) }
    var carId by remember { mutableStateOf(currentSettings.carModelId) }
    var carDropdownExpanded by remember { mutableStateOf(false) }
    var propulsion by remember { mutableStateOf(currentSettings.propulsionType) }
    var useSmartTag by remember { mutableStateOf(currentSettings.useSmartTag) }
    var smartTagName by remember { mutableStateOf(currentSettings.smartTagName) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }
    var homeGarageDialogStep by remember { mutableStateOf(HomeGarageDialogStep.NONE) }
    var showFirebaseSwitchWarning by remember { mutableStateOf(false) }

    val activeStrings = AppStrings.forLanguage(lang)
    val onAccent = if (tokens.isDark) Color.Black else Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .heightIn(max = 780.dp),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, tokens.surfaceBorder),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 4.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: title + close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "CARSHARE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = tokens.textSecondary
                        )
                        Text(
                            text = activeStrings.settings,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = tokens.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    // Language
                    SettingsLabel(activeStrings.language)
                    SegmentedPill {
                        SegmentItem(activeStrings.italian, lang == "it", onAccent = onAccent) {
                            VibrationHelper.click(context); lang = "it"
                        }
                        SegmentItem(activeStrings.english, lang == "en", onAccent = onAccent) {
                            VibrationHelper.click(context); lang = "en"
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // User names header with "+ Aggiungi" button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeStrings.userNames,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.primaryAccent)
                                .clickable {
                                    VibrationHelper.click(context)
                                    val nextNumber = userList.size + 1
                                    val defaultNewName = if (lang == "it") "Utente $nextNumber" else "User $nextNumber"
                                    userList = userList + defaultNewName
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Aggiungi",
                                tint = onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (lang == "it") "Aggiungi" else "Add",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Baseline two users: one outlined box with two editable halves
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, tokens.textPrimary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditableUserName(
                            label = activeStrings.user1,
                            value = userList.getOrElse(0) { "" },
                            onValueChange = { newVal ->
                                userList = userList.mapIndexed { idx, old -> if (idx == 0) newVal else old }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .height(36.dp)
                                .background(tokens.textSecondary.copy(alpha = 0.3f))
                        )
                        EditableUserName(
                            label = activeStrings.user2,
                            value = userList.getOrElse(1) { "" },
                            onValueChange = { newVal ->
                                userList = userList.mapIndexed { idx, old -> if (idx == 1) newVal else old }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Additional users (>= 3)
                    if (userList.size > 2) {
                        for (i in 2 until userList.size) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, tokens.textPrimary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EditableUserName(
                                    label = "${if (lang == "it") "Utente" else "User"} ${i + 1}",
                                    value = userList[i],
                                    onValueChange = { newVal ->
                                        userList = userList.mapIndexed { idx, old -> if (idx == i) newVal else old }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            VibrationHelper.click(context)
                                            userList = userList.filterIndexed { idx, _ -> idx != i }
                                            currentDeviceUserIndex = when {
                                                currentDeviceUserIndex == i -> 0
                                                currentDeviceUserIndex > i -> (currentDeviceUserIndex - 1).coerceAtLeast(0)
                                                else -> currentDeviceUserIndex
                                            }
                                        }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Device owner
                    SettingsLabel(if (lang == "it") "Chi usa questo telefono?" else "Who uses this phone?")
                    if (userList.size <= 2) {
                        val displayU1 = userList.getOrElse(0) { "" }.ifBlank { activeStrings.user1 }
                        val displayU2 = userList.getOrElse(1) { "" }.ifBlank { activeStrings.user2 }
                        val isDevU1 = currentDeviceUserIndex == 0
                        val isDevU2 = currentDeviceUserIndex == 1
                        SegmentedPill {
                            SegmentItem(displayU1, isDevU1, onAccent = onAccent) {
                                VibrationHelper.click(context); currentDeviceUserIndex = 0
                            }
                            SegmentItem(displayU2, isDevU2, onAccent = onAccent) {
                                VibrationHelper.click(context); currentDeviceUserIndex = 1
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(settingsTrackColor(tokens.isDark))
                                .border(1.dp, tokens.textSecondary.copy(alpha = 0.15f), RoundedCornerShape(50))
                                .padding(3.dp)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            userList.forEachIndexed { idx, user ->
                                val display = user.ifBlank { if (lang == "it") "Utente ${idx + 1}" else "User ${idx + 1}" }
                                val isSelected = currentDeviceUserIndex == idx
                                Box(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .then(if (isSelected) Modifier.shadow(4.dp, RoundedCornerShape(50), spotColor = Color.Black.copy(alpha = 0.3f)) else Modifier)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isSelected) tokens.primaryAccent else Color.Transparent)
                                        .clickable {
                                            VibrationHelper.click(context)
                                            currentDeviceUserIndex = idx
                                        }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = display,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) onAccent else tokens.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vehicle model Dropdown Menu
                    SettingsLabel(activeStrings.carModel)
                    val selectedVehicle = VehicleCatalog.findCarById(carId) ?: VehicleCatalog.SKODA_FABIA
                    val dropdownShape = RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(dropdownShape)
                            .background(tokens.statusCardBg)
                            .border(
                                width = 1.5.dp,
                                color = if (carDropdownExpanded) tokens.primaryAccent else tokens.textSecondary.copy(alpha = 0.3f),
                                shape = dropdownShape
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    VibrationHelper.click(context)
                                    carDropdownExpanded = !carDropdownExpanded
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = selectedVehicle.imageRes),
                                contentDescription = selectedVehicle.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp, 32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedVehicle.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (carDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand Car Models",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = carDropdownExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(tokens.textSecondary.copy(alpha = 0.15f))
                                )
                                VehicleCatalog.AVAILABLE_VEHICLES.forEach { v ->
                                    val isSelected = carId == v.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) tokens.primaryAccent.copy(alpha = 0.12f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                VibrationHelper.click(context)
                                                carId = v.id
                                                carDropdownExpanded = false
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(id = v.imageRes),
                                            contentDescription = v.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(52.dp, 30.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = v.name,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.primaryAccent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = onAccent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Propulsion: selected = raised surface pill with icon
                    SettingsLabel(activeStrings.propulsionType)
                    SegmentedPill {
                        SegmentItem(
                            label = activeStrings.petrolDiesel,
                            selected = propulsion == PropulsionType.FUEL,
                            onAccent = onAccent,
                            icon = Icons.Default.LocalGasStation,
                            raisedSurface = true
                        ) { VibrationHelper.click(context); propulsion = PropulsionType.FUEL }
                        SegmentItem(
                            label = activeStrings.electric,
                            selected = propulsion == PropulsionType.BATTERY,
                            onAccent = onAccent,
                            icon = Icons.Default.Power,
                            raisedSurface = true
                        ) { VibrationHelper.click(context); propulsion = PropulsionType.BATTERY }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Location tracking source: Booking GPS vs Smart Tag (Bluetooth)
                    SettingsLabel(activeStrings.locationSource)
                    SegmentedPill {
                        SegmentItem(
                            label = activeStrings.bookingGpsMode,
                            selected = !useSmartTag,
                            onAccent = onAccent,
                            icon = Icons.Default.LocationOn,
                            raisedSurface = true
                        ) { VibrationHelper.click(context); useSmartTag = false }
                        SegmentItem(
                            label = activeStrings.smartTagMode,
                            selected = useSmartTag,
                            onAccent = onAccent,
                            icon = Icons.Default.Bluetooth,
                            raisedSurface = true
                        ) { VibrationHelper.click(context); useSmartTag = true }
                    }

                    AnimatedVisibility(visible = useSmartTag) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, tokens.primaryAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EditableUserName(
                                    label = activeStrings.smartTagNameLabel,
                                    value = smartTagName,
                                    onValueChange = { smartTagName = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Theme (2x2 Grid so 4 themes fit cleanly without breaking the Settings design)
                    SettingsLabel(activeStrings.theme)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppTheme.entries.chunked(2).forEach { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowThemes.forEach { t ->
                                    val isSelected = theme == t
                                    val label = when (t) {
                                        AppTheme.STANDARD -> activeStrings.standardTheme
                                        AppTheme.PRINCESS -> activeStrings.princessTheme
                                        AppTheme.YELLOW_OLED -> activeStrings.yellowOledTheme
                                        AppTheme.DARK_BLUE -> activeStrings.darkBlueTheme
                                    }
                                    val dotColor = when (t) {
                                        AppTheme.STANDARD -> Color(0xFF2554FF)
                                        AppTheme.PRINCESS -> Color(0xFFE91E63)
                                        AppTheme.YELLOW_OLED -> Color(0xFFFFDE03)
                                        AppTheme.DARK_BLUE -> Color(0xFF38BDF8)
                                    }
                                    val shape = RoundedCornerShape(12.dp)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .then(
                                                if (isSelected) Modifier.shadow(4.dp, shape, spotColor = Color.Black.copy(alpha = 0.25f))
                                                else Modifier
                                            )
                                            .clip(shape)
                                            .background(if (isSelected) tokens.statusCardBg else settingsTrackColor(tokens.isDark))
                                            .then(
                                                if (isSelected) Modifier.border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.7f), shape)
                                                else Modifier
                                            )
                                            .clickable {
                                                VibrationHelper.click(context)
                                                theme = t
                                            }
                                            .padding(vertical = 8.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Shared Car Group & Invite QR + Home Garage + Leave Group
                    SettingsLabel(activeStrings.sharedCarGroup)
                    val groupShape = RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(groupShape)
                            .background(tokens.statusCardBg)
                            .border(1.dp, tokens.textSecondary.copy(alpha = 0.18f), groupShape)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = activeStrings.inviteCodeLabel,
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = currentSettings.inviteCode?.chunked(3)?.joinToString(" ") ?: "------",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 2.sp,
                                    color = tokens.textPrimary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primaryAccent)
                                    .clickable {
                                        VibrationHelper.click(context)
                                        onShowQrInviteClick()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = activeStrings.showQrInvite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onAccent
                                )
                            }
                        }

                        // Set current GPS as Home Garage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.textSecondary.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                .clickable {
                                    VibrationHelper.click(context)
                                    if (currentSettings.homeLat != null) {
                                        homeGarageDialogStep = HomeGarageDialogStep.MANAGE
                                    } else {
                                        onSetHomeGarageClick()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeStrings.setHomeGarageHere,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (currentSettings.homeLat != null) {
                                        currentSettings.homeAddressHint ?: activeStrings.homeGarageConfigured
                                    } else {
                                        activeStrings.homeGarageNotSet
                                    },
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        // Leave / switch group
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.statusRed.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable {
                                    VibrationHelper.click(context)
                                    showLeaveConfirmation = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = tokens.statusRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeStrings.leaveGroup,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.statusRed
                            )
                        }

                        if (onChangeFirebaseClick != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, tokens.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        VibrationHelper.click(context)
                                        showFirebaseSwitchWarning = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = activeStrings.changeFirebaseProject,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    if (onCheckForUpdatesClick != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val updateShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(updateShape)
                                .background(tokens.statusCardBg)
                                .border(1.dp, tokens.textSecondary.copy(alpha = 0.18f), updateShape)
                                .clickable(enabled = !isCheckingUpdate) {
                                    VibrationHelper.click(context)
                                    onCheckForUpdatesClick()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isCheckingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = tokens.primaryAccent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = null,
                                            tint = tokens.primaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isCheckingUpdate) activeStrings.checkingForUpdates else activeStrings.checkForUpdates,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                }
                                Text(
                                    text = "v$appVersion",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary
                                )
                            }
                            if (!updateStatusMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = updateStatusMessage,
                                    fontSize = 11.5.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Bottom buttons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.textSecondary.copy(alpha = 0.12f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val btnShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(btnShape)
                            .background(tokens.statusCardBg)
                            .border(1.dp, tokens.textSecondary.copy(alpha = 0.25f), btnShape)
                            .clickable {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeStrings.cancel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .shadow(8.dp, btnShape, ambientColor = tokens.primaryAccent, spotColor = tokens.primaryAccent)
                            .clip(btnShape)
                            .background(tokens.primaryAccent)
                            .clickable {
                                VibrationHelper.confirm(context)
                                val finalUsers = userList.mapIndexed { idx, name ->
                                    name.trim().ifBlank { if (idx == 0) "Sarah" else if (idx == 1) "Tom" else "Utente ${idx + 1}" }
                                }
                                val finalDevUser = finalUsers.getOrElse(currentDeviceUserIndex) { finalUsers.firstOrNull() }
                                val updated = currentSettings.withUsers(finalUsers).copy(
                                    currentDeviceUser = finalDevUser,
                                    language = lang,
                                    theme = theme,
                                    carModelId = carId,
                                    propulsionType = propulsion,
                                    useSmartTag = useSmartTag,
                                    smartTagName = smartTagName.ifBlank { "SmartTag" }
                                )
                                onSaveSettings(updated)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeStrings.save,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = onAccent
                        )
                    }
                }
            }
        }
    }

    if (showLeaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmation = false },
            containerColor = tokens.cardBackground,
            title = {
                Text(
                    text = activeStrings.leaveGroup,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = activeStrings.confirmLeaveGroup,
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveConfirmation = false
                        onLeaveGroupClick()
                    }
                ) {
                    Text(activeStrings.continueAction, color = tokens.statusRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmation = false }) {
                    Text(activeStrings.cancel, color = tokens.textSecondary)
                }
            }
        )
    }

    when (homeGarageDialogStep) {
        HomeGarageDialogStep.MANAGE -> {
            AlertDialog(
                onDismissRequest = { homeGarageDialogStep = HomeGarageDialogStep.NONE },
                containerColor = tokens.cardBackground,
                title = {
                    Text(
                        text = activeStrings.homeGarageManageTitle,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = activeStrings.homeGarageManageMessage,
                            color = tokens.textSecondary,
                            fontSize = 13.5.sp
                        )
                        val currentAddr = currentSettings.homeAddressHint ?: activeStrings.homeGarageConfigured
                        Text(
                            text = currentAddr,
                            color = tokens.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.statusCardBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                        // Option 1: Replace with current GPS (goes to 2nd confirmation)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.primaryAccent.copy(alpha = 0.14f))
                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    VibrationHelper.click(context)
                                    homeGarageDialogStep = HomeGarageDialogStep.CONFIRM_CHANGE
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeStrings.homeGarageChangeAction,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryAccent
                            )
                        }
                        // Option 2: Remove from map (goes to 2nd confirmation)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.statusRed.copy(alpha = 0.12f))
                                .border(1.dp, tokens.statusRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    VibrationHelper.click(context)
                                    homeGarageDialogStep = HomeGarageDialogStep.CONFIRM_REMOVE
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = tokens.statusRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeStrings.homeGarageRemoveAction,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.statusRed
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { homeGarageDialogStep = HomeGarageDialogStep.NONE }) {
                        Text(activeStrings.cancel, color = tokens.textSecondary)
                    }
                }
            )
        }

        HomeGarageDialogStep.CONFIRM_CHANGE -> {
            AlertDialog(
                onDismissRequest = { homeGarageDialogStep = HomeGarageDialogStep.NONE },
                containerColor = tokens.cardBackground,
                title = {
                    Text(
                        text = activeStrings.homeGarageConfirmChangeTitle,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = activeStrings.homeGarageConfirmChangeMessage,
                        color = tokens.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            VibrationHelper.confirm(context)
                            homeGarageDialogStep = HomeGarageDialogStep.NONE
                            onSetHomeGarageClick()
                        }
                    ) {
                        Text(
                            text = activeStrings.homeGarageConfirmChangeAction,
                            color = tokens.primaryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { homeGarageDialogStep = HomeGarageDialogStep.NONE }) {
                        Text(activeStrings.cancel, color = tokens.textSecondary)
                    }
                }
            )
        }

        HomeGarageDialogStep.CONFIRM_REMOVE -> {
            AlertDialog(
                onDismissRequest = { homeGarageDialogStep = HomeGarageDialogStep.NONE },
                containerColor = tokens.cardBackground,
                title = {
                    Text(
                        text = activeStrings.homeGarageConfirmRemoveTitle,
                        color = tokens.statusRed,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = activeStrings.homeGarageConfirmRemoveMessage,
                        color = tokens.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            VibrationHelper.confirm(context)
                            homeGarageDialogStep = HomeGarageDialogStep.NONE
                            onClearHomeGarageClick()
                        }
                    ) {
                        Text(
                            text = activeStrings.homeGarageConfirmRemoveAction,
                            color = tokens.statusRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { homeGarageDialogStep = HomeGarageDialogStep.NONE }) {
                        Text(activeStrings.cancel, color = tokens.textSecondary)
                    }
                }
            )
        }

        HomeGarageDialogStep.NONE -> Unit
    }

    if (showFirebaseSwitchWarning && onChangeFirebaseClick != null) {
        FirebaseSwitchWarningDialog(
            strings = activeStrings,
            onConfirm = {
                showFirebaseSwitchWarning = false
                onChangeFirebaseClick()
            },
            onCancel = {
                showFirebaseSwitchWarning = false
            }
        )
    }
}

@Composable
private fun FirebaseSwitchWarningDialog(
    strings: AppStrings,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val totalSeconds = 10
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    val canProceed = secondsLeft == 0
    val progress = (totalSeconds - secondsLeft).toFloat() / totalSeconds.toFloat()

    Dialog(
        onDismissRequest = { /* Non-skippable: ignore outside tap and back press */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, tokens.statusRed.copy(alpha = 0.75f), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // High-contrast warning header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.statusRed.copy(alpha = 0.15f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = tokens.statusRed,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = strings.firebaseSwitchWarningTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.statusRed
                    )
                }

                // Detailed warning body
                Text(
                    text = strings.firebaseSwitchWarningBody,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = tokens.textPrimary
                )

                // Non-skippable 10s countdown banner + progress bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.statusCardBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.firebaseSwitchWarningReadCarefully,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canProceed) "OK" else "${secondsLeft}s",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (canProceed) tokens.primaryAccent else tokens.statusRed
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (canProceed) tokens.primaryAccent else tokens.statusRed,
                        trackColor = tokens.textSecondary.copy(alpha = 0.2f)
                    )
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val btnShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(btnShape)
                            .background(tokens.statusCardBg)
                            .border(1.dp, tokens.textSecondary.copy(alpha = 0.3f), btnShape)
                            .clickable {
                                VibrationHelper.click(context)
                                onCancel()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.cancel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(btnShape)
                            .background(
                                if (canProceed) tokens.statusRed
                                else tokens.textSecondary.copy(alpha = 0.22f)
                            )
                            .clickable(enabled = canProceed) {
                                VibrationHelper.confirm(context)
                                onConfirm()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (canProceed) strings.firebaseSwitchWarningConfirm
                            else strings.firebaseSwitchWarningWait(secondsLeft),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canProceed) Color.White else tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

private fun settingsTrackColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF2A2A2A) else Color(0xFFE4E5EC)

@Composable
private fun SettingsLabel(text: String) {
    val tokens = LocalThemeTokens.current
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = tokens.textPrimary
    )
    Spacer(modifier = Modifier.height(4.dp))
}

/** Rounded gray track hosting the segments of a segmented selector. */
@Composable
private fun SegmentedPill(content: @Composable RowScope.() -> Unit) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(settingsTrackColor(tokens.isDark))
            .border(1.dp, tokens.textSecondary.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun RowScope.SegmentItem(
    label: String,
    selected: Boolean,
    onAccent: Color,
    icon: ImageVector? = null,
    raisedSurface: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val shape = RoundedCornerShape(50)
    val bg = when {
        !selected -> Color.Transparent
        raisedSurface -> tokens.statusCardBg
        else -> tokens.primaryAccent
    }
    val fg = when {
        !selected -> tokens.textPrimary
        raisedSurface -> tokens.textPrimary
        else -> onAccent
    }
    Row(
        modifier = Modifier
            .weight(1f)
            .height(38.dp)
            .then(if (selected) Modifier.shadow(4.dp, shape, spotColor = Color.Black.copy(alpha = 0.3f)) else Modifier)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

/** Small label + inline editable value with a pencil that focuses the field. */
@Composable
private fun EditableUserName(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val focusRequester = remember { FocusRequester() }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = tokens.textSecondary
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textPrimary
                ),
                cursorBrush = SolidColor(tokens.primaryAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "Edit",
            tint = tokens.textPrimary,
            modifier = Modifier
                .size(18.dp)
                .clickable { focusRequester.requestFocus() }
        )
    }
}
