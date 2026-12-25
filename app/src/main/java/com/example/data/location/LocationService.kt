package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.Prenotazione
import com.example.ui.util.AvailabilityHelper
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime
import java.util.Locale
import kotlin.coroutines.resume

enum class LocationAction {
    /** No active booking and Smart Tag is OFF -> always show "Garage di Casa" without querying GPS. */
    USE_DEFAULT_GARAGE,
    /** Another user has an active booking, or Smart Tag is ON but not in Bluetooth range -> read shared location. */
    READ_SHARED_LOCATION,
    /** Current device user has an active booking right now, or Smart Tag is ON and detected nearby via Bluetooth -> resolve GPS and save to shared group. */
    UPDATE_FROM_DEVICE_GPS
}

data class HomeLocationData(
    val lat: Double,
    val lon: Double,
    val addressHint: String?
)

data class ResolvedCoordinates(
    val lat: Double,
    val lon: Double,
    val address: String
)

data class BleTagReading(
    val rssi: Int? = null,
    val deviceName: String? = null,
    val isScanning: Boolean = false,
    val missingPermission: Boolean = false,
    val bluetoothOff: Boolean = false
)

object LocationService {
    const val MAX_DISTANCE_HOME_METERS = 1000.0 // 1 km

    // Known BLE service UUID fragments for common Smart Tags (Samsung SmartTag fd5a, Tile feed, Google FindMy fd44)
    private val KNOWN_TAG_SERVICE_UUIDS = setOf("fd5a", "feed", "fd44", "fe9f")

    fun decideLocationAction(
        bookings: List<Prenotazione>,
        now: LocalDateTime,
        currentDeviceUser: String?,
        useSmartTag: Boolean,
        isSmartTagDetected: Boolean
    ): LocationAction {
        if (useSmartTag) {
            return if (isSmartTagDetected) {
                LocationAction.UPDATE_FROM_DEVICE_GPS
            } else {
                LocationAction.READ_SHARED_LOCATION
            }
        }

        val activeBooking = AvailabilityHelper.getCurrentBooking(bookings, now)
            ?: return LocationAction.USE_DEFAULT_GARAGE

        val me = currentDeviceUser?.trim().orEmpty()
        val driver = activeBooking.conducente.trim()

        return if (me.isNotEmpty() && driver.equals(me, ignoreCase = true)) {
            LocationAction.UPDATE_FROM_DEVICE_GPS
        } else {
            LocationAction.READ_SHARED_LOCATION
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun isSmartTagNearby(context: Context, targetNameOrMac: String): Boolean = withContext(Dispatchers.IO) {
        val query = targetNameOrMac.trim()
        if (query.isEmpty()) return@withContext false

        val hasBtConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        val hasBtScan = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }

        try {
            val btManager = context.getSystemService(BluetoothManager::class.java) ?: return@withContext false
            val adapter = btManager.adapter ?: return@withContext false
            if (!adapter.isEnabled) return@withContext false

            // 1. Check connected GATT / classic devices first
            if (hasBtConnect) {
                val gattConnected = try {
                    btManager.getConnectedDevices(BluetoothProfile.GATT)
                } catch (_: Exception) {
                    emptyList()
                }
                if (gattConnected.any { matchesDevice(it.name, it.address, null, query) }) {
                    return@withContext true
                }
            }

            // 2. Perform a fast 2.5s BLE scan for nearby Smart Tag advertisements
            if (!hasBtScan) return@withContext false
            val scanner = adapter.bluetoothLeScanner ?: return@withContext false

            val detected = withTimeoutOrNull(2500L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    val callback = object : ScanCallback() {
                        override fun onScanResult(callbackType: Int, result: ScanResult?) {
                            val dev = result?.device ?: return
                            val name = try {
                                if (hasBtConnect) dev.name else result.scanRecord?.deviceName
                            } catch (_: Exception) {
                                result.scanRecord?.deviceName
                            }
                            val uuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString().lowercase() }.orEmpty()
                            if (matchesDevice(name, dev.address, uuids, query)) {
                                try { scanner.stopScan(this) } catch (_: Exception) {}
                                if (cont.isActive) cont.resume(true)
                            }
                        }

                        override fun onScanFailed(errorCode: Int) {
                            if (cont.isActive) cont.resume(false)
                        }
                    }

                    val settings = ScanSettings.Builder()
                        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                        .build()
                    try {
                        scanner.startScan(null, settings, callback)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(false)
                    }
                    cont.invokeOnCancellation {
                        try { scanner.stopScan(callback) } catch (_: Exception) {}
                    }
                }
            } ?: false

            detected
        } catch (_: Exception) {
            false
        }
    }

    internal fun matchesDevice(
        deviceName: String?,
        deviceAddress: String?,
        serviceUuids: List<String>?,
        query: String
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        if (!deviceAddress.isNullOrBlank() && deviceAddress.equals(q, ignoreCase = true)) return true
        if (!deviceName.isNullOrBlank() && deviceName.contains(q, ignoreCase = true)) return true
        // If user left default "SmartTag" or "Tag", also match known BLE Smart Tag service UUIDs
        if (q.equals("smarttag", ignoreCase = true) || q.equals("smart tag", ignoreCase = true) || q.equals("tag", ignoreCase = true)) {
            if (serviceUuids != null && serviceUuids.any { uuid -> KNOWN_TAG_SERVICE_UUIDS.any { uuid.contains(it) } }) {
                return true
            }
        }
        return false
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }

    /**
     * Checks whether (lat, lon) or [addressText] matches the group's configured home garage.
     * If no home coordinates or address hint are configured for the group, returns false.
     */
    fun isNearHome(
        lat: Double,
        lon: Double,
        addressText: String? = null,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ): Boolean {
        if (!homeAddressHint.isNullOrBlank() &&
            !addressText.isNullOrBlank() &&
            addressText.contains(homeAddressHint.trim(), ignoreCase = true)
        ) {
            return true
        }
        if (homeLat == null || homeLon == null) return false
        if (lat == 0.0 && lon == 0.0) return false
        val dist = haversineMeters(lat, lon, homeLat, homeLon)
        return dist <= MAX_DISTANCE_HOME_METERS
    }

    fun formatLocation(thoroughfare: String?, locality: String?, fallback: String): String {
        return when {
            !thoroughfare.isNullOrBlank() && !locality.isNullOrBlank() -> "$thoroughfare, $locality"
            !locality.isNullOrBlank() -> locality
            !thoroughfare.isNullOrBlank() -> thoroughfare
            else -> fallback
        }
    }

    fun formatLocation(address: Address?, fallback: String): String {
        if (address == null) return fallback
        return formatLocation(address.thoroughfare, address.locality ?: address.subAdminArea ?: address.adminArea, fallback)
    }

    @SuppressLint("MissingPermission")
    private suspend fun getDeviceLocation(
        context: Context,
        priority: Int = Priority.PRIORITY_BALANCED_POWER_ACCURACY
    ): Location? {
        val finePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarsePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (finePermission != PackageManager.PERMISSION_GRANTED && coarsePermission != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        val fresh = withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                cont.invokeOnCancellation { cts.cancel() }
            }
        }
        if (fresh != null) return fresh
        return withTimeoutOrNull(3000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
    }

    private suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): Address? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(5000L) {
                    suspendCancellableCoroutine<List<Address>?> { cont ->
                        geocoder.getFromLocation(
                            lat,
                            lon,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                }?.firstOrNull()
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun captureHomeLocation(context: Context): HomeLocationData? = withContext(Dispatchers.IO) {
        try {
            val location = getDeviceLocation(context) ?: return@withContext null
            val address = reverseGeocode(context, location.latitude, location.longitude)
            val hint = address?.thoroughfare?.takeIf { it.isNotBlank() }
            HomeLocationData(location.latitude, location.longitude, hint)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveHighAccuracyLocation(
        context: Context,
        fallback: String,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ): ResolvedCoordinates? = withContext(Dispatchers.IO) {
        try {
            val location = getDeviceLocation(context, Priority.PRIORITY_HIGH_ACCURACY) ?: return@withContext null
            val address = reverseGeocode(context, location.latitude, location.longitude)
            val fullText = address?.getAddressLine(0) ?: formatLocation(address, fallback)
            val formatted = if (isNearHome(location.latitude, location.longitude, fullText, homeLat, homeLon, homeAddressHint)) {
                fallback
            } else {
                formatLocation(address, fallback)
            }
            ResolvedCoordinates(
                lat = location.latitude,
                lon = location.longitude,
                address = formatted
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveAddressForCoordinates(
        context: Context,
        lat: Double,
        lon: Double,
        fallback: String,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ): String = withContext(Dispatchers.IO) {
        try {
            val address = reverseGeocode(context, lat, lon)
            val fullText = address?.getAddressLine(0) ?: formatLocation(address, fallback)
            if (isNearHome(lat, lon, fullText, homeLat, homeLon, homeAddressHint)) {
                fallback
            } else {
                formatLocation(address, fallback)
            }
        } catch (_: Exception) {
            fallback
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLiveDeviceLocation(context: Context): Flow<Location> = callbackFlow {
        val finePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarsePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (finePermission != PackageManager.PERMISSION_GRANTED && coarsePermission != PackageManager.PERMISSION_GRANTED) {
            close()
            return@callbackFlow
        }
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setMinUpdateIntervalMillis(250L)
            .setMaxUpdateDelayMillis(0L)
            .setMinUpdateDistanceMeters(0f)
            .setGranularity(Granularity.GRANULARITY_FINE)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        try {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) trySend(loc)
            }
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: Exception) {
            close()
            return@callbackFlow
        }

        awaitClose {
            try {
                fusedClient.removeLocationUpdates(callback)
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    fun observeSmartTagRssi(context: Context, targetNameOrMac: String): Flow<BleTagReading> = callbackFlow {
        val query = targetNameOrMac.trim().ifEmpty { "SmartTag" }
        val hasBtConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        val hasBtScan = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }

        if (!hasBtScan) {
            trySend(BleTagReading(missingPermission = true))
            close()
            return@callbackFlow
        }

        val btManager = context.getSystemService(BluetoothManager::class.java)
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            trySend(BleTagReading(bluetoothOff = true))
            close()
            return@callbackFlow
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            trySend(BleTagReading(bluetoothOff = true))
            close()
            return@callbackFlow
        }

        trySend(BleTagReading(isScanning = true))

        var lastSeenMs = 0L
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                val dev = result?.device ?: return
                val name = try {
                    if (hasBtConnect) dev.name ?: result.scanRecord?.deviceName else result.scanRecord?.deviceName
                } catch (_: Exception) {
                    result.scanRecord?.deviceName
                }
                val uuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString().lowercase() }.orEmpty()
                if (matchesDevice(name, dev.address, uuids, query)) {
                    lastSeenMs = System.currentTimeMillis()
                    trySend(
                        BleTagReading(
                            rssi = result.rssi,
                            deviceName = name?.takeIf { it.isNotBlank() } ?: query,
                            isScanning = true
                        )
                    )
                }
            }

            override fun onScanFailed(errorCode: Int) {
                trySend(BleTagReading(isScanning = false))
            }
        }

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(null, scanSettings, callback)
        } catch (_: Exception) {
            trySend(BleTagReading(isScanning = false))
            close()
            return@callbackFlow
        }

        val staleWatcher = launch {
            while (isActive) {
                delay(2500L)
                if (lastSeenMs > 0L && System.currentTimeMillis() - lastSeenMs > 6000L) {
                    lastSeenMs = 0L
                    trySend(BleTagReading(rssi = null, deviceName = null, isScanning = true))
                }
            }
        }

        awaitClose {
            staleWatcher.cancel()
            try {
                scanner.stopScan(callback)
            } catch (_: Exception) {}
        }
    }

    suspend fun resolveCurrentLocation(
        context: Context,
        fallback: String,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ): String = withContext(Dispatchers.IO) {
        try {
            val location = getDeviceLocation(context) ?: return@withContext fallback
            val address = reverseGeocode(context, location.latitude, location.longitude)
            val fullText = address?.getAddressLine(0) ?: formatLocation(address, fallback)
            if (isNearHome(location.latitude, location.longitude, fullText, homeLat, homeLon, homeAddressHint)) {
                fallback // "Garage di Casa"
            } else {
                formatLocation(address, fallback)
            }
        } catch (_: Exception) {
            fallback
        }
    }
}
