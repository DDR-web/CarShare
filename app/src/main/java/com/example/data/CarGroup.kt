package com.example.data

import com.example.data.vehicle.PropulsionType
import java.security.SecureRandom

data class ParkedLocation(
    val lat: Double,
    val lon: Double,
    val address: String,
    val note: String = "",
    val parkedBy: String = "",
    val parkedAt: Long? = null
)

data class CarGroup(
    val groupId: String,
    val inviteCode: String,
    val ownerUid: String? = null,
    val memberUids: List<String> = emptyList(),
    val users: List<String> = listOf("Sarah", "Tom"),
    val fuelLevel: Int = 50,
    val carLocation: String = "",
    val carModelId: String = "skoda_fabia",
    val propulsionType: PropulsionType = PropulsionType.FUEL,
    val homeLat: Double? = null,
    val homeLon: Double? = null,
    val homeAddressHint: String? = null,
    val parkedLat: Double? = null,
    val parkedLon: Double? = null,
    val parkedNote: String = "",
    val parkedBy: String = "",
    val parkedAt: Long? = null,
    val lastBookingsUpdatedAtMs: Long? = null
) {
    fun toParkedLocation(): ParkedLocation? {
        val lat = parkedLat ?: return null
        val lon = parkedLon ?: return null
        if (lat.isNaN() || lon.isNaN()) return null
        return ParkedLocation(
            lat = lat,
            lon = lon,
            address = carLocation,
            note = parkedNote,
            parkedBy = parkedBy,
            parkedAt = parkedAt
        )
    }
}

object InviteCodeHelper {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 6
    const val QR_SCHEME = "carshare://join?code="

    private val random = SecureRandom()

    fun generateCode(): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
    }

    fun toQrPayload(inviteCode: String): String = "$QR_SCHEME${normalize(inviteCode)}"

    fun normalize(raw: String): String =
        raw.trim().uppercase().replace("-", "").replace(" ", "")

    /**
     * Extracts a valid 6-character alphanumeric invite code from either:
     * - a QR payload (`carshare://join?code=ABCDEF`)
     * - a raw/spaced code (`ABC-DEF` or `abcdef`)
     * Returns null if invalid.
     */
    fun extractCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        val candidate = if (trimmed.contains("code=", ignoreCase = true)) {
            trimmed.substringAfter("code=").substringBefore("&")
        } else {
            trimmed
        }
        val normalized = normalize(candidate)
        return normalized.takeIf { it.length == CODE_LENGTH && it.all { ch -> ch in 'A'..'Z' || ch in '0'..'9' } }
    }
}
