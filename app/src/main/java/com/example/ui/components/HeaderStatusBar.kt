package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.avatar.AnimalAvatarBadge
import com.example.ui.avatar.AnimalAvatars
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.ProfilePhotoHelper
import com.example.ui.util.VibrationHelper

/** Extra header height that lies behind the top of the car render. */
val CarOverlapExtra = 42.dp

@Composable
fun HeaderStatusBar(
    userName: String = "",
    user1Name: String = "",
    user2Name: String = "",
    profilePhotoUri: String? = null,
    profileAvatarId: String? = "cat",
    isAvailable: Boolean,
    strings: AppStrings,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    showOwnBackground: Boolean = true
) {
    val effectiveUserName = userName.ifBlank { user1Name }
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current

    val infiniteTransition = rememberInfiniteTransition(label = "statusBeacon")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val targetDotColor = if (isAvailable) tokens.statusGreen else tokens.statusRed
    val animatedDotColor by animateColorAsState(targetValue = targetDotColor, label = "dotColor")
    val statusText = if (isAvailable) strings.carAvailable else strings.carInUse

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showOwnBackground) {
                    Modifier.background(Brush.verticalGradient(tokens.headerGradient))
                } else {
                    Modifier
                }
            )
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 6.dp + CarOverlapExtra)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Editorial top row: brand micro-label + bold greeting + status-ringed avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(tokens.primaryAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CARSHARE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.8.sp,
                            color = tokens.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.greeting(effectiveUserName),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Avatar wrapped in live availability ring
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(2.dp, animatedDotColor.copy(alpha = 0.85f), CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(tokens.statusCardBg)
                        .clickable {
                            VibrationHelper.click(context)
                            onProfileClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!profilePhotoUri.isNullOrBlank()) {
                        val bitmap = remember(profilePhotoUri) {
                            ProfilePhotoHelper.loadThumbnail(profilePhotoUri, maxDim = 128)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = "Profile",
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        val avatar = AnimalAvatars.findById(profileAvatarId)
                            ?: AnimalAvatars.AVATAR_LIST[0]
                        AnimalAvatarBadge(avatar = avatar, size = 40.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cockpit Live Status Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.cardBackground.copy(alpha = if (tokens.isDark) 0.86f else 0.92f))
                    .border(1.dp, animatedDotColor.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(animatedDotColor.copy(alpha = pulseAlpha))
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(animatedDotColor)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = statusText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        color = tokens.textPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(animatedDotColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isAvailable) "LIVE" else strings.activeNow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = animatedDotColor
                    )
                }
            }
        }
    }
}
