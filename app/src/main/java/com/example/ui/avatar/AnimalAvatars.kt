package com.example.ui.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AnimalAvatar(
    val id: String,
    val name: String,
    val emoji: String,
    val backgroundColor: Color
)

object AnimalAvatars {
    val AVATAR_LIST = listOf(
        AnimalAvatar("cat", "Gattino", "🐱", Color(0xFFFFE4E6)),     // Soft rose
        AnimalAvatar("dog", "Cagnolino", "🐶", Color(0xFFFEF3C7)),   // Warm wheat
        AnimalAvatar("panda", "Panda", "🐼", Color(0xFFE2E8F0)),     // Slate white
        AnimalAvatar("fox", "Volpe", "🦊", Color(0xFFFFEDD5)),       // Soft peach
        AnimalAvatar("bear", "Orsetto", "🐻", Color(0xFFF5EBE1)),    // Warm beige
        AnimalAvatar("bunny", "Coniglietto", "🐰", Color(0xFFFCE7F3)), // Pastel pink
        AnimalAvatar("lion", "Leoncino", "🦁", Color(0xFFFEF9C3)),   // Pale gold
        AnimalAvatar("koala", "Koala", "🐨", Color(0xFFE0E7FF)),     // Soft periwinkle
        AnimalAvatar("owl", "Gufetto", "🦉", Color(0xFFEDE9FE))      // Gentle lavender
    )

    fun findById(id: String?): AnimalAvatar? {
        if (id == null) return null
        return AVATAR_LIST.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

@Composable
fun AnimalAvatarBadge(
    avatar: AnimalAvatar,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatar.backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        val fontSize = (size.value * 0.58f).sp
        Text(
            text = avatar.emoji,
            fontSize = fontSize
        )
    }
}
