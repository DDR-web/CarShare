package com.example.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import com.example.update.AppUpdateManager
import com.example.update.ReleaseInfo
import com.example.update.UpdateDownloadState
import java.io.File
import java.util.Locale

@Composable
fun UpdateDialog(
    currentVersion: String,
    release: ReleaseInfo,
    downloadState: UpdateDownloadState,
    strings: AppStrings,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val onAccent = if (tokens.isDark) Color.Black else Color.White
    val isDownloading = downloadState is UpdateDownloadState.Downloading

    // Auto-trigger installer as soon as download completes if permission is already granted
    LaunchedEffect(downloadState) {
        if (downloadState is UpdateDownloadState.ReadyToInstall) {
            VibrationHelper.confirm(context)
            if (AppUpdateManager.canInstallPackages(context)) {
                onInstallApk(downloadState.apkFile)
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.cardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.primaryAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.updateAvailableTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                    if (!isDownloading) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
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
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Version pill: v2.0.0 -> v2.1.0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.primaryAccent.copy(alpha = 0.12f))
                        .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "v${currentVersion.removePrefix("v")}  →  v${release.versionName.removePrefix("v")}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.primaryAccent
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (downloadState) {
                    is UpdateDownloadState.Idle -> {
                        if (release.releaseNotes.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.statusCardBg)
                                    .border(1.dp, tokens.textSecondary.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = tokens.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (release.apkSizeBytes > 0L) {
                            Text(
                                text = "${strings.updateDownloadSize}: ${formatMegabytes(release.apkSizeBytes)}",
                                fontSize = 12.sp,
                                color = tokens.textSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    VibrationHelper.click(context)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.updateLater, color = tokens.textSecondary, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    VibrationHelper.confirm(context)
                                    onStartDownload()
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = onAccent
                                )
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.updateNow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    is UpdateDownloadState.Downloading -> {
                        Text(
                            text = strings.updateDownloading,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        AnimatedCarDownloadProgressBar(
                            progress = downloadState.fraction,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${(downloadState.fraction * 100f).toInt()}%",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.primaryAccent
                            )
                            val sizeLabel = if (downloadState.totalBytes > 0L) {
                                "${formatMegabytes(downloadState.bytesDownloaded)} / ${formatMegabytes(downloadState.totalBytes)}"
                            } else {
                                formatMegabytes(downloadState.bytesDownloaded)
                            }
                            Text(
                                text = sizeLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = {
                                VibrationHelper.click(context)
                                onCancelDownload()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.cancel, color = tokens.textSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    is UpdateDownloadState.ReadyToInstall -> {
                        val canInstall = AppUpdateManager.canInstallPackages(context)
                        Icon(
                            imageVector = if (canInstall) Icons.Default.CheckCircle else Icons.Default.Security,
                            contentDescription = null,
                            tint = if (canInstall) tokens.statusGreen else tokens.primaryAccent,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (canInstall) strings.updateReadyToInstall else strings.updateInstallPermissionNeeded,
                            fontSize = 14.sp,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (!canInstall) {
                            Button(
                                onClick = {
                                    VibrationHelper.click(context)
                                    onOpenInstallPermission()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = onAccent
                                )
                            ) {
                                Text(strings.updateAllowInstallAction, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                VibrationHelper.confirm(context)
                                onInstallApk(downloadState.apkFile)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canInstall) tokens.primaryAccent else tokens.statusGreen,
                                contentColor = if (canInstall) onAccent else Color.White
                            )
                        ) {
                            Text(strings.updateInstallNow, fontWeight = FontWeight.Bold)
                        }
                    }

                    is UpdateDownloadState.Failed -> {
                        Text(
                            text = "${strings.updateDownloadError}: ${downloadState.message}",
                            fontSize = 13.sp,
                            color = tokens.statusRed,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.cancel, color = tokens.textSecondary)
                            }
                            Button(
                                onClick = {
                                    VibrationHelper.click(context)
                                    onStartDownload()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = onAccent
                                )
                            ) {
                                Text(strings.retry, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedCarDownloadProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "downloadProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "downloadShimmer")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val carBounce by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "carBounce"
    )

    Column(modifier = modifier) {
        // Driving car riding smoothly along the top of the progress track
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val carSize = 24.dp
            val maxTravel = (maxWidth - carSize).coerceAtLeast(0.dp)
            val carX = maxTravel * smoothProgress

            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier
                    .size(carSize)
                    .offset(x = carX, y = carBounce.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Glowing progress bar with animated shimmer sweep and road dashes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.timelineTrackColor)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fillW = (w * smoothProgress).coerceIn(0f, w)
                val radius = CornerRadius(h / 2f, h / 2f)

                // Subtle road dashes on the remaining track
                val dashY = h / 2f
                var dx = fillW + 10f
                while (dx < w - 12f) {
                    drawLine(
                        color = tokens.textSecondary.copy(alpha = 0.28f),
                        start = Offset(dx, dashY),
                        end = Offset((dx + 10f).coerceAtMost(w - 6f), dashY),
                        strokeWidth = 2.5f
                    )
                    dx += 20f
                }

                if (fillW > 1f) {
                    val accent = tokens.primaryAccent
                    val highlight = tokens.statusGreen
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent, highlight),
                            startX = 0f,
                            endX = w
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, h),
                        cornerRadius = radius
                    )

                    // Shimmer sweep over the filled portion
                    val shimmerCenter = fillW * shimmerOffset
                    val shimmerHalfWidth = (w * 0.18f).coerceAtLeast(24f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.42f),
                                Color.Transparent
                            ),
                            startX = shimmerCenter - shimmerHalfWidth,
                            endX = shimmerCenter + shimmerHalfWidth
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, h),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
