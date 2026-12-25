package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarGroup
import com.example.data.InviteCodeHelper
import com.example.data.vehicle.PropulsionType
import com.example.data.vehicle.VehicleCatalog
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.QrCodeHelper
import com.example.ui.util.VibrationHelper

private enum class OnboardingStep {
    CHOOSE,
    CREATE,
    JOIN,
    PICK_DRIVER
}

@Composable
fun GroupOnboardingScreen(
    strings: AppStrings,
    isBusy: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onCreateGroup: (users: List<String>, carModelId: String, propulsionType: PropulsionType, onSuccess: (CarGroup) -> Unit) -> Unit,
    onJoinGroup: (code: String, onSuccess: (CarGroup) -> Unit) -> Unit,
    onSelectDeviceUser: (group: CarGroup, selectedUser: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val onAccent = if (tokens.isDark) Color.Black else Color.White

    var step by remember { mutableStateOf(OnboardingStep.CHOOSE) }
    var user1 by remember { mutableStateOf("") }
    var user2 by remember { mutableStateOf("") }
    var selectedCarId by remember { mutableStateOf(VehicleCatalog.SKODA_FABIA.id) }
    var selectedPropulsion by remember { mutableStateOf(PropulsionType.FUEL) }
    var codeInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var joinedGroup by remember { mutableStateOf<CarGroup?>(null) }

    val activeError = localError ?: errorMessage

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.screenBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(Brush.verticalGradient(tokens.headerGradient))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Hero icon badge with architectural squircle frame
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.accentSoftBg)
                    .border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "CARSHARE",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = tokens.primaryAccent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.welcomeTitle,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.welcomeSubtitle,
                fontSize = 14.sp,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (activeError != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = tokens.statusRed.copy(alpha = 0.12f))
                ) {
                    Text(
                        text = activeError,
                        color = tokens.statusRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            when (step) {
                OnboardingStep.CHOOSE -> {
                    // Option 1: Join via QR / Code
                    OnboardingOptionCard(
                        icon = Icons.Default.QrCodeScanner,
                        title = strings.joinGroupTitle,
                        subtitle = strings.joinGroupSubtitle,
                        highlighted = true,
                        onClick = {
                            VibrationHelper.click(context)
                            localError = null
                            onClearError()
                            step = OnboardingStep.JOIN
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Option 2: Create new car group
                    OnboardingOptionCard(
                        icon = Icons.Default.AddCircleOutline,
                        title = strings.createGroupTitle,
                        subtitle = strings.createGroupSubtitle,
                        highlighted = false,
                        onClick = {
                            VibrationHelper.click(context)
                            localError = null
                            onClearError()
                            step = OnboardingStep.CREATE
                        }
                    )
                }

                OnboardingStep.JOIN -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backAction,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable {
                                            localError = null
                                            onClearError()
                                            step = OnboardingStep.CHOOSE
                                        }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = strings.joinGroupTitle,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Scan QR Button (Google Code Scanner - no camera permission required)
                            Button(
                                onClick = {
                                    VibrationHelper.click(context)
                                    localError = null
                                    onClearError()
                                    QrCodeHelper.launchQrScanner(
                                        context = context,
                                        onCodeScanned = { code ->
                                            codeInput = code
                                            onJoinGroup(code) { group ->
                                                joinedGroup = group
                                                step = OnboardingStep.PICK_DRIVER
                                            }
                                        },
                                        onError = { err ->
                                            if (!err.isNullOrBlank()) {
                                                localError = err
                                            }
                                        }
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = onAccent
                                )
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.scanQrCode, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { raw ->
                                    val extracted = InviteCodeHelper.extractCode(raw)
                                    codeInput = extracted ?: raw.uppercase().take(64)
                                    localError = null
                                    onClearError()
                                },
                                label = { Text(strings.inviteCodeLabel) },
                                placeholder = { Text(strings.inviteCodePlaceholder) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedButton(
                                onClick = {
                                    val normalized = InviteCodeHelper.extractCode(codeInput)
                                    if (normalized == null) {
                                        localError = strings.invalidInviteCode
                                        VibrationHelper.tick(context)
                                    } else {
                                        VibrationHelper.click(context)
                                        localError = null
                                        onJoinGroup(normalized) { group ->
                                            joinedGroup = group
                                            step = OnboardingStep.PICK_DRIVER
                                        }
                                    }
                                },
                                enabled = !isBusy && codeInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(strings.joinGroupAction, fontWeight = FontWeight.SemiBold, color = tokens.primaryAccent)
                                }
                            }
                        }
                    }
                }

                OnboardingStep.CREATE -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backAction,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable {
                                            localError = null
                                            onClearError()
                                            step = OnboardingStep.CHOOSE
                                        }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = strings.createGroupTitle,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedTextField(
                                value = user1,
                                onValueChange = { user1 = it },
                                label = { Text(strings.user1) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = user2,
                                onValueChange = { user2 = it },
                                label = { Text(strings.user2) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = strings.carModel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VehicleCatalog.AVAILABLE_VEHICLES.forEach { v ->
                                    val isSelected = selectedCarId == v.id
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) tokens.primaryAccent.copy(alpha = 0.14f) else tokens.statusCardBg)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) tokens.primaryAccent else tokens.textSecondary.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                VibrationHelper.click(context)
                                                selectedCarId = v.id
                                            }
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Image(
                                            painter = painterResource(id = v.imageRes),
                                            contentDescription = v.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(72.dp, 40.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = v.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(
                                    PropulsionType.FUEL to strings.petrolDiesel,
                                    PropulsionType.BATTERY to strings.electric
                                ).forEach { (prop, label) ->
                                    val isSelected = selectedPropulsion == prop
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) tokens.primaryAccent.copy(alpha = 0.14f) else tokens.statusCardBg)
                                            .border(
                                                1.dp,
                                                if (isSelected) tokens.primaryAccent else tokens.textSecondary.copy(alpha = 0.2f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                VibrationHelper.click(context)
                                                selectedPropulsion = prop
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) tokens.primaryAccent else tokens.textPrimary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = {
                                    VibrationHelper.confirm(context)
                                    val u1 = user1.trim().ifBlank { strings.user1 }
                                    val u2 = user2.trim().ifBlank { strings.user2 }
                                    onCreateGroup(listOf(u1, u2), selectedCarId, selectedPropulsion) { group ->
                                        onSelectDeviceUser(group, u1)
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = onAccent
                                )
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = onAccent, strokeWidth = 2.dp)
                                } else {
                                    Text(strings.createGroupAction, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                OnboardingStep.PICK_DRIVER -> {
                    val group = joinedGroup
                    if (group != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.selectYourNameTitle,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.selectYourNameSubtitle,
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                group.users.forEach { name ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.primaryAccent.copy(alpha = 0.12f))
                                            .border(1.5.dp, tokens.primaryAccent, RoundedCornerShape(14.dp))
                                            .clickable {
                                                VibrationHelper.confirm(context)
                                                onSelectDeviceUser(group, name)
                                            }
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val shape = RoundedCornerShape(22.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (highlighted) Modifier.border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.65f), shape)
                else Modifier
            )
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.primaryAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = tokens.textSecondary
                )
            }
        }
    }
}
