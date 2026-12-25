package com.example.ui.dialogs

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.avatar.AnimalAvatarBadge
import com.example.ui.avatar.AnimalAvatars
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.ProfilePhotoHelper
import com.example.ui.util.VibrationHelper

@Composable
fun ProfileCustomizationDialog(
    currentPhotoUri: String?,
    currentAvatarId: String?,
    onSave: (photoUri: String?, avatarId: String?) -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings = AppStrings.forLanguage("it")
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val onAccent = if (tokens.isDark) Color.Black else Color.White

    var selectedPhotoPath by remember { mutableStateOf(currentPhotoUri) }
    var selectedAvatarId by remember {
        mutableStateOf(if (currentPhotoUri == null) (currentAvatarId ?: "cat") else null)
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ProfilePhotoHelper.savePhotoFromUri(context, uri)
            if (savedPath != null) {
                selectedPhotoPath = savedPath
                selectedAvatarId = null
                VibrationHelper.click(context)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, tokens.surfaceBorder),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: title + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.profileTitle,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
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

                Spacer(modifier = Modifier.height(18.dp))

                // Large Preview Circle
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(8.dp, CircleShape, spotColor = tokens.primaryAccent.copy(alpha = 0.3f))
                        .clip(CircleShape)
                        .background(tokens.statusCardBg)
                        .border(3.dp, tokens.primaryAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!selectedPhotoPath.isNullOrBlank()) {
                        val bitmap = remember(selectedPhotoPath) {
                            ProfilePhotoHelper.loadThumbnail(selectedPhotoPath, maxDim = 256)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(80.dp)
                            )
                        } else {
                            Text(text = "👤", fontSize = 40.sp)
                        }
                    } else {
                        val avatar = AnimalAvatars.findById(selectedAvatarId) ?: AnimalAvatars.AVATAR_LIST[0]
                        AnimalAvatarBadge(avatar = avatar, size = 80.dp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Gallery Photo Upload Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.statusCardBg)
                        .border(1.dp, tokens.textSecondary.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .clickable {
                            VibrationHelper.click(context)
                            photoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Scegli dalla galleria",
                        tint = tokens.primaryAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.uploadGalleryPhoto,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Or Pick Cute Animal Avatar Title
                Text(
                    text = strings.orPickAnimalAvatar,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textSecondary,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 3x3 Grid of Cute Animals
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.height(230.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(AnimalAvatars.AVATAR_LIST) { avatar ->
                        val isSelected = selectedPhotoPath == null && selectedAvatarId == avatar.id
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isSelected) tokens.primaryAccent.copy(alpha = 0.2f) else tokens.statusCardBg)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) tokens.primaryAccent else tokens.textSecondary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    VibrationHelper.click(context)
                                    selectedAvatarId = avatar.id
                                    selectedPhotoPath = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AnimalAvatarBadge(avatar = avatar, size = 48.dp)

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(tokens.primaryAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = onAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Buttons: Cancel & Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, tokens.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                            .clickable {
                                VibrationHelper.click(context)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.cancel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .shadow(8.dp, RoundedCornerShape(50), ambientColor = tokens.primaryAccent, spotColor = tokens.primaryAccent)
                            .clip(RoundedCornerShape(50))
                            .background(tokens.primaryAccent)
                            .clickable {
                                VibrationHelper.confirm(context)
                                onSave(selectedPhotoPath, selectedAvatarId)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.save,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = onAccent
                        )
                    }
                }
            }
        }
    }
}
