package com.example.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.InviteCodeHelper
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.QrCodeHelper
import com.example.ui.util.VibrationHelper

private const val MAX_GROUP_DEVICES = 20

@Composable
fun ShareGroupDialog(
    inviteCode: String,
    memberUids: List<String> = emptyList(),
    currentUid: String? = null,
    canManageGroup: Boolean = false,
    strings: AppStrings,
    onRotateInviteCode: (() -> Unit)? = null,
    onRemoveMember: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val onAccent = if (tokens.isDark) Color.Black else Color.White
    var copied by remember(inviteCode) { mutableStateOf(false) }
    var showRotateConfirm by remember { mutableStateOf(false) }
    var memberToRemove by remember { mutableStateOf<String?>(null) }

    val qrPayload = remember(inviteCode) { InviteCodeHelper.toQrPayload(inviteCode) }
    val qrBitmap = remember(qrPayload) { QrCodeHelper.generateQrBitmap(qrPayload, sizePx = 560) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.shareQrTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.shareQrHint,
                    fontSize = 13.sp,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(1.dp, tokens.textSecondary.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR Code",
                            modifier = Modifier.size(192.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Big readable 6-char invite code pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.statusCardBg)
                        .border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = inviteCode.uppercase().chunked(3).joinToString(" "),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        color = tokens.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.primaryAccent)
                        .clickable {
                            VibrationHelper.confirm(context)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("CarShare Invite Code", inviteCode.uppercase()))
                            copied = true
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (copied) strings.codeCopied else strings.copyCode,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = onAccent
                    )
                }

                if (canManageGroup && onRotateInviteCode != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable {
                                VibrationHelper.click(context)
                                showRotateConfirm = true
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.rotateInviteCode,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryAccent
                        )
                    }
                }

                if (memberUids.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.connectedDevicesTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = strings.connectedDevicesCount(memberUids.size, MAX_GROUP_DEVICES),
                            fontSize = 12.sp,
                            color = if (memberUids.size >= MAX_GROUP_DEVICES - 2) tokens.statusRed else tokens.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        memberUids.forEach { uid ->
                            val isSelf = currentUid != null && uid == currentUid
                            val shortUid = if (uid.length > 10) "${uid.take(6)}…${uid.takeLast(4)}" else uid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.statusCardBg)
                                    .border(1.dp, tokens.textSecondary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isSelf) strings.thisDeviceLabel else shortUid,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelf) FontWeight.Bold else FontWeight.Medium,
                                        color = tokens.textPrimary
                                    )
                                    if (isSelf) {
                                        Text(
                                            text = shortUid,
                                            fontSize = 11.sp,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                                if (canManageGroup && !isSelf && onRemoveMember != null) {
                                    IconButton(
                                        onClick = {
                                            VibrationHelper.click(context)
                                            memberToRemove = uid
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.removeDeviceAction,
                                            tint = tokens.statusRed,
                                            modifier = Modifier.size(18.dp)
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

    if (showRotateConfirm && onRotateInviteCode != null) {
        AlertDialog(
            onDismissRequest = { showRotateConfirm = false },
            containerColor = tokens.cardBackground,
            title = { Text(strings.rotateInviteCodeConfirmTitle, color = tokens.textPrimary) },
            text = { Text(strings.rotateInviteCodeConfirmMessage, color = tokens.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRotateConfirm = false
                        copied = false
                        onRotateInviteCode()
                    }
                ) {
                    Text(strings.rotateInviteCode, color = tokens.primaryAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRotateConfirm = false }) {
                    Text(strings.cancel, color = tokens.textSecondary)
                }
            }
        )
    }

    val targetUid = memberToRemove
    if (targetUid != null && onRemoveMember != null) {
        AlertDialog(
            onDismissRequest = { memberToRemove = null },
            containerColor = tokens.cardBackground,
            title = { Text(strings.removeDeviceConfirmTitle, color = tokens.textPrimary) },
            text = { Text(strings.removeDeviceConfirmMessage, color = tokens.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        memberToRemove = null
                        onRemoveMember(targetUid)
                    }
                ) {
                    Text(strings.removeDeviceAction, color = tokens.statusRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { memberToRemove = null }) {
                    Text(strings.cancel, color = tokens.textSecondary)
                }
            }
        )
    }
}
