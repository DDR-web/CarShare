package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.avatar.AnimalAvatarBadge
import com.example.ui.avatar.AnimalAvatars
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.ProfilePhotoHelper
import com.example.ui.util.VibrationHelper
import java.io.File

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

    // Pulsing animation for the status dot
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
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
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp + CarOverlapExtra)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Top Row: Greeting & Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.greeting(effectiveUserName),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(tokens.statusCardBg)
                        .border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.5f), CircleShape)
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
                                modifier = Modifier.size(38.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = "Profile",
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    } else {
                        val avatar = AnimalAvatars.findById(profileAvatarId)
                            ?: AnimalAvatars.AVATAR_LIST[0]
                        AnimalAvatarBadge(avatar = avatar, size = 38.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Floating Status Pill
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    ),
                shape = RoundedCornerShape(24.dp),
                color = tokens.statusCardBg
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Glowing dot with outer pulse halo
                    Box(
                        modifier = Modifier.size(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(animatedDotColor.copy(alpha = 0.25f))
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(animatedDotColor)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = statusText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}
