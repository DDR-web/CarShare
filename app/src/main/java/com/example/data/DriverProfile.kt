package com.example.data

import java.text.Normalizer
import java.util.Locale

data class DriverProfile(
    val profileKey: String,
    val displayName: String,
    val avatarId: String? = null,
    val photoBase64: String? = null
)

object DriverProfileKey {
    /**
     * Converts a driver's display name into a safe Firestore document ID
     * matching `^[a-z0-9_-]{1,64}$`.
     */
    fun fromName(name: String): String {
        val normalized = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "_")
            .trim('_')
            .take(64)
        return normalized.ifBlank { "driver" }
    }
}
