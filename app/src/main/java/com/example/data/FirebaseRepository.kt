package com.example.data

import com.example.data.vehicle.PropulsionType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirebaseRepository(
    private val authProvider: () -> FirebaseAuth = { Firebase.auth },
    private val dbProvider: () -> FirebaseFirestore = { Firebase.firestore }
) {
    private val auth: FirebaseAuth get() = authProvider()
    private val db: FirebaseFirestore get() = dbProvider()
    suspend fun ensureSignedIn(): String {
        auth.currentUser?.uid?.let { return it }
        val result = auth.signInAnonymously().await()
        return result.user?.uid ?: error("Anonymous Firebase authentication failed")
    }

    suspend fun createGroup(
        users: List<String>,
        carModelId: String,
        propulsionType: PropulsionType,
        defaultLocation: String,
        initialFuelLevel: Int = 50,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ): CarGroup {
        val uid = ensureSignedIn()
        val cleanedUsers = users.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Sarah", "Tom") }
        val groupId = UUID.randomUUID().toString()
        val now = Timestamp.now()

        // Generate a unique 6-char invite code (retry up to 5 times on rare collision)
        var inviteCode = InviteCodeHelper.generateCode()
        for (attempt in 0 until 5) {
            val existing = db.collection(COLLECTION_INVITES).document(inviteCode).get().await()
            if (!existing.exists()) break
            inviteCode = InviteCodeHelper.generateCode()
        }

        val groupData = hashMapOf<String, Any?>(
            "inviteCode" to inviteCode,
            "memberUids" to listOf(uid),
            "users" to cleanedUsers,
            "fuelLevel" to initialFuelLevel.coerceIn(0, 100),
            "carLocation" to defaultLocation.trim(),
            "carModelId" to carModelId,
            "propulsionType" to propulsionType.name,
            "homeLat" to homeLat,
            "homeLon" to homeLon,
            "homeAddressHint" to homeAddressHint?.trim()?.takeIf { it.isNotEmpty() },
            "createdAt" to now,
            "updatedAt" to now
        )

        val inviteData = hashMapOf<String, Any>(
            "groupId" to groupId,
            "createdByUid" to uid,
            "createdAt" to now
        )

        val batch = db.batch()
        batch.set(db.collection(COLLECTION_GROUPS).document(groupId), groupData)
        batch.set(db.collection(COLLECTION_INVITES).document(inviteCode), inviteData)
        batch.commit().await()

        return CarGroup(
            groupId = groupId,
            inviteCode = inviteCode,
            memberUids = listOf(uid),
            users = cleanedUsers,
            fuelLevel = initialFuelLevel.coerceIn(0, 100),
            carLocation = defaultLocation.trim(),
            carModelId = carModelId,
            propulsionType = propulsionType,
            homeLat = homeLat,
            homeLon = homeLon,
            homeAddressHint = homeAddressHint?.trim()?.takeIf { it.isNotEmpty() }
        )
    }

    suspend fun joinGroupByCode(rawCodeOrQr: String): CarGroup {
        val code = InviteCodeHelper.extractCode(rawCodeOrQr)
            ?: throw IllegalArgumentException("Invalid invite code format")
        val uid = ensureSignedIn()

        val inviteSnap = db.collection(COLLECTION_INVITES).document(code).get().await()
        if (!inviteSnap.exists()) {
            throw IllegalStateException("Invite code not found")
        }
        val groupId = inviteSnap.getString("groupId")?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Invalid invite record")

        val groupRef = db.collection(COLLECTION_GROUPS).document(groupId)
        // Add this device's anonymous UID to memberUids (allowed by Security Rules for valid invite)
        groupRef.update(
            mapOf(
                "memberUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to Timestamp.now()
            )
        ).await()

        val groupSnap = groupRef.get().await()
        return groupSnap.toCarGroup()
            ?: throw IllegalStateException("Could not load group after joining")
    }

    fun observeGroup(groupId: String): Flow<CarGroup?> = callbackFlow {
        val registration = db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                trySend(snapshot?.toCarGroup())
            }
        awaitClose { registration.remove() }
    }

    fun observeBookings(groupId: String): Flow<Result<List<Prenotazione>>> = callbackFlow {
        val registration = db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_BOOKINGS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toPrenotazione() }.orEmpty()
                trySend(Result.success(list))
            }
        awaitClose { registration.remove() }
    }

    fun observeProfiles(groupId: String): Flow<List<DriverProfile>> = callbackFlow {
        val registration = db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_PROFILES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val profiles = snapshot?.documents?.mapNotNull { it.toDriverProfile() }.orEmpty()
                trySend(profiles)
            }
        awaitClose { registration.remove() }
    }

    suspend fun upsertProfile(
        groupId: String,
        displayName: String,
        avatarId: String?,
        photoBase64: String?
    ) {
        val trimmedName = displayName.trim()
        if (trimmedName.isEmpty()) return
        val uid = ensureSignedIn()
        val key = DriverProfileKey.fromName(trimmedName)
        val data = hashMapOf<String, Any?>(
            "displayName" to trimmedName.take(80),
            "avatarId" to avatarId?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 45_000 },
            "updatedByUid" to uid,
            "updatedAt" to Timestamp.now()
        )
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_PROFILES)
            .document(key)
            .set(data)
            .await()
    }

    suspend fun getGroupOnce(groupId: String): CarGroup? {
        ensureSignedIn()
        return db.collection(COLLECTION_GROUPS).document(groupId).get().await().toCarGroup()
    }

    suspend fun getBookingsOnce(groupId: String): List<Prenotazione> {
        ensureSignedIn()
        val snap = db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_BOOKINGS)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toPrenotazione() }
    }

    suspend fun addBooking(groupId: String, p: Prenotazione) {
        val uid = ensureSignedIn()
        val data = hashMapOf(
            "id" to p.id,
            "data" to p.data,
            "oraInizio" to p.oraInizio,
            "oraFine" to p.oraFine,
            "conducente" to p.conducente,
            "note" to p.note,
            "createdByUid" to uid,
            "updatedAt" to Timestamp.now()
        )
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_BOOKINGS)
            .document(p.id)
            .set(data)
            .await()
    }

    suspend fun updateBooking(groupId: String, p: Prenotazione) {
        ensureSignedIn()
        val updates = mapOf(
            "data" to p.data,
            "oraInizio" to p.oraInizio,
            "oraFine" to p.oraFine,
            "conducente" to p.conducente,
            "note" to p.note,
            "updatedAt" to Timestamp.now()
        )
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_BOOKINGS)
            .document(p.id)
            .update(updates)
            .await()
    }

    suspend fun deleteBooking(groupId: String, bookingId: String) {
        ensureSignedIn()
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_BOOKINGS)
            .document(bookingId)
            .delete()
            .await()
    }

    suspend fun updateFuelLevel(groupId: String, level: Int) {
        ensureSignedIn()
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "fuelLevel" to level.coerceIn(0, 100),
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun updateCarLocation(groupId: String, location: String) {
        ensureSignedIn()
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "carLocation" to location.trim().take(200),
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun updateParkedLocation(
        groupId: String,
        lat: Double,
        lon: Double,
        address: String,
        note: String,
        parkedBy: String,
        parkedAt: Long
    ) {
        ensureSignedIn()
        val safeLat = lat.coerceIn(-90.0, 90.0)
        val safeLon = lon.coerceIn(-180.0, 180.0)
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "carLocation" to address.trim().take(200),
                    "parkedLat" to safeLat,
                    "parkedLon" to safeLon,
                    "parkedNote" to note.trim().take(120),
                    "parkedBy" to parkedBy.trim().take(80),
                    "parkedAt" to parkedAt.coerceAtLeast(0L),
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun clearParkedLocation(groupId: String, defaultAddress: String) {
        ensureSignedIn()
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "carLocation" to defaultAddress.trim().take(200),
                    "parkedLat" to null,
                    "parkedLon" to null,
                    "parkedNote" to null,
                    "parkedBy" to null,
                    "parkedAt" to null,
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun updateGroupConfig(
        groupId: String,
        users: List<String>,
        carModelId: String,
        propulsionType: PropulsionType
    ) {
        ensureSignedIn()
        val cleaned = users.map { it.trim() }.filter { it.isNotBlank() }
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "users" to cleaned,
                    "carModelId" to carModelId,
                    "propulsionType" to propulsionType.name,
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun updateHomeLocation(
        groupId: String,
        lat: Double?,
        lon: Double?,
        addressHint: String?
    ) {
        ensureSignedIn()
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .update(
                mapOf(
                    "homeLat" to lat,
                    "homeLon" to lon,
                    "homeAddressHint" to addressHint?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun leaveGroup(groupId: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection(COLLECTION_GROUPS)
                .document(groupId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to Timestamp.now()
                    )
                )
                .await()
        } catch (_: Exception) {
            // Best-effort cleanup if offline or already removed
        }
    }

    companion object {
        const val COLLECTION_GROUPS = "groups"
        const val COLLECTION_INVITES = "invites"
        const val SUBCOLLECTION_BOOKINGS = "bookings"
        const val SUBCOLLECTION_PROFILES = "profiles"

        internal fun DocumentSnapshot.toCarGroup(): CarGroup? {
            if (!exists()) return null
            val inviteCode = getString("inviteCode") ?: return null
            val memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val users = (get("users") as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
            val fuelLevel = (getLong("fuelLevel") ?: 50L).toInt().coerceIn(0, 100)
            val carLocation = getString("carLocation") ?: ""
            val carModelId = getString("carModelId") ?: "skoda_fabia"
            val propulsion = try {
                PropulsionType.valueOf(getString("propulsionType") ?: "FUEL")
            } catch (_: Exception) {
                PropulsionType.FUEL
            }
            val homeLat = getDouble("homeLat")
            val homeLon = getDouble("homeLon")
            val homeAddressHint = getString("homeAddressHint")
            val parkedLat = getDouble("parkedLat")
            val parkedLon = getDouble("parkedLon")
            val parkedNote = getString("parkedNote") ?: ""
            val parkedBy = getString("parkedBy") ?: ""
            val parkedAt = getLong("parkedAt")
            return CarGroup(
                groupId = id,
                inviteCode = inviteCode,
                memberUids = memberUids,
                users = users.ifEmpty { listOf("Sarah", "Tom") },
                fuelLevel = fuelLevel,
                carLocation = carLocation,
                carModelId = carModelId,
                propulsionType = propulsion,
                homeLat = homeLat,
                homeLon = homeLon,
                homeAddressHint = homeAddressHint,
                parkedLat = parkedLat,
                parkedLon = parkedLon,
                parkedNote = parkedNote,
                parkedBy = parkedBy,
                parkedAt = parkedAt
            )
        }

        internal fun DocumentSnapshot.toPrenotazione(): Prenotazione? {
            if (!exists()) return null
            val bookingId = getString("id")?.takeIf { it.isNotBlank() } ?: id
            val data = getString("data") ?: return null
            val oraInizio = getString("oraInizio") ?: return null
            val oraFine = getString("oraFine") ?: return null
            val conducente = getString("conducente") ?: return null
            val note = getString("note") ?: ""
            return Prenotazione(
                id = bookingId,
                data = data,
                oraInizio = oraInizio,
                oraFine = oraFine,
                conducente = conducente,
                note = note
            )
        }

        internal fun DocumentSnapshot.toDriverProfile(): DriverProfile? {
            if (!exists()) return null
            val name = getString("displayName")?.takeIf { it.isNotBlank() } ?: return null
            return DriverProfile(
                profileKey = id,
                displayName = name,
                avatarId = getString("avatarId"),
                photoBase64 = getString("photoBase64")
            )
        }
    }
}
