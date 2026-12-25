package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.CarGroup
import com.example.data.DriverProfile
import com.example.data.ParkedLocation
import com.example.data.FirebaseConfig
import com.example.data.FirebaseRepository
import com.example.data.FirebaseRuntimeManager
import com.example.data.Prenotazione
import com.example.data.location.LocationAction
import com.example.data.location.LocationService
import com.example.data.settings.SettingsManager
import com.example.data.settings.UserSettings
import com.example.data.vehicle.PropulsionType
import com.example.notifications.BookingNotificationLogic
import com.example.notifications.BookingNotificationStore
import com.example.notifications.BookingNotifier
import com.example.ui.i18n.AppStrings
import com.example.ui.util.AvailabilityHelper
import com.example.ui.util.ProfilePhotoHelper
import com.example.update.AppUpdateManager
import com.example.update.ReleaseInfo
import com.example.update.UpdateCheckResult
import com.example.update.UpdateDownloadState
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID

class CarShareViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirebaseRepository()
    private val settingsManager = SettingsManager(application)
    private val notificationStore = BookingNotificationStore(application)

    val settings: StateFlow<UserSettings> = settingsManager.settings

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _fuelLevel = MutableStateFlow<Int?>(null)
    val fuelLevel: StateFlow<Int?> = _fuelLevel.asStateFlow()

    private val _currentLocation = MutableStateFlow(
        AppStrings.forLanguage(settings.value.language).defaultLocation
    )
    val currentLocation: StateFlow<String> = _currentLocation.asStateFlow()

    private val _parkedLocation = MutableStateFlow<ParkedLocation?>(null)
    val parkedLocation: StateFlow<ParkedLocation?> = _parkedLocation.asStateFlow()

    private val _isSavingParking = MutableStateFlow(false)
    val isSavingParking: StateFlow<Boolean> = _isSavingParking.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isOnboardingBusy = MutableStateFlow(false)
    val isOnboardingBusy: StateFlow<Boolean> = _isOnboardingBusy.asStateFlow()

    private val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    private val _isFirebaseConfigured = MutableStateFlow(
        FirebaseRuntimeManager.ensureInitialized(application)
    )
    val isFirebaseConfigured: StateFlow<Boolean> = _isFirebaseConfigured.asStateFlow()

    private val _driverProfiles = MutableStateFlow<List<DriverProfile>>(emptyList())
    val driverProfiles: StateFlow<List<DriverProfile>> = _driverProfiles.asStateFlow()

    private val _groupMemberUids = MutableStateFlow<List<String>>(emptyList())
    val groupMemberUids: StateFlow<List<String>> = _groupMemberUids.asStateFlow()

    private val _groupOwnerUid = MutableStateFlow<String?>(null)
    val groupOwnerUid: StateFlow<String?> = _groupOwnerUid.asStateFlow()

    private val _currentUid = MutableStateFlow<String?>(repository.currentUid())
    val currentUid: StateFlow<String?> = _currentUid.asStateFlow()

    private var latestGroupBookingsUpdatedAtMs: Long? = null

    private val _availableUpdate = MutableStateFlow<ReleaseInfo?>(null)
    val availableUpdate: StateFlow<ReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()

    private var hasAutoCheckedUpdates = false
    private var updateDownloadJob: Job? = null

    val isUsingRuntimeFirebase: Boolean
        get() = !FirebaseRuntimeManager.isEmbeddedConfigAvailable(getApplication())

    private var latestSharedLocation: String? = null

    private val tickerFlow = flow {
        while (true) {
            emit(Unit)
            delay(30_000)
        }
    }

    val isCarAvailable: StateFlow<Boolean> = combine(_uiState, tickerFlow) { state, _ ->
        when (state) {
            is UiState.Success -> AvailabilityHelper.isCarAvailable(state.prenotazioni, LocalDateTime.now())
            else -> true
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private var realtimeSyncJob: Job? = null
    val isPolling: Boolean
        get() = realtimeSyncJob?.isActive == true

    init {
        if (_isFirebaseConfigured.value && !settings.value.groupId.isNullOrBlank()) {
            fetchPrenotazioni()
        } else {
            _uiState.value = UiState.Success(emptyList())
        }
    }

    fun setLanguage(lang: String) {
        val oldDefault = AppStrings.forLanguage(settings.value.language).defaultLocation
        settingsManager.updateLanguage(lang)
        val newDefault = AppStrings.forLanguage(lang).defaultLocation
        if (_parkedLocation.value == null && _currentLocation.value == oldDefault) {
            _currentLocation.value = newDefault
        }
    }

    private fun clearGroupRuntimeState() {
        notificationStore.reset()
        _fuelLevel.value = null
        _groupMemberUids.value = emptyList()
        _groupOwnerUid.value = null
        latestGroupBookingsUpdatedAtMs = null
        latestSharedLocation = null
        _parkedLocation.value = null
        _currentLocation.value = AppStrings.forLanguage(settings.value.language).defaultLocation
        _driverProfiles.value = emptyList()
        _uiState.value = UiState.Success(emptyList())
    }

    fun configureFirebase(config: FirebaseConfig): Boolean {
        val ok = FirebaseRuntimeManager.saveAndInitialize(getApplication(), config)
        if (ok) {
            _isFirebaseConfigured.value = true
            _onboardingError.value = null
            if (!settings.value.groupId.isNullOrBlank()) {
                fetchPrenotazioni()
                startPolling()
            }
        }
        return ok
    }

    fun resetFirebaseConfig() {
        stopPolling()
        settingsManager.clearGroup()
        FirebaseRuntimeManager.clearSavedConfig(getApplication())
        clearGroupRuntimeState()
        _currentUid.value = null
        _isFirebaseConfigured.value = FirebaseRuntimeManager.ensureInitialized(getApplication())
    }

    fun startPolling() {
        if (!_isFirebaseConfigured.value) return
        val groupId = settings.value.groupId?.takeIf { it.isNotBlank() } ?: return
        if (realtimeSyncJob?.isActive == true) return
        realtimeSyncJob = viewModelScope.launch {
            try {
                _currentUid.value = repository.ensureSignedIn()
                try {
                    Firebase.crashlytics.setCustomKey("group_id", groupId)
                } catch (_: Exception) {}

                val groupJob = launch {
                    repository.observeGroup(groupId).collect { group ->
                        if (group != null) {
                            applyRemoteGroupState(group)
                        }
                    }
                }
                val bookingsJob = launch {
                    repository.observeBookings(groupId).collect { result ->
                        result.onSuccess { list ->
                            processBookingsAndNotify(list)
                            _uiState.value = UiState.Success(list)
                            resolveAndSyncLocation(list)
                        }.onFailure { e ->
                            recordNonFatal(e)
                            _uiState.value = UiState.Error(e.localizedMessage ?: "Errore di connessione")
                        }
                    }
                }
                val profilesJob = launch {
                    repository.observeProfiles(groupId).collect { profiles ->
                        _driverProfiles.value = profiles
                    }
                }
                launch {
                    syncOwnProfileToCloud(settings.value)
                }
                groupJob.join()
                bookingsJob.join()
                profilesJob.join()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordNonFatal(e)
                if (_uiState.value !is UiState.Success) {
                    _uiState.value = UiState.Error(e.localizedMessage ?: "Errore di connessione")
                }
            }
        }
    }

    fun stopPolling() {
        realtimeSyncJob?.cancel()
        realtimeSyncJob = null
    }

    fun setInForeground(inForeground: Boolean) {
        if (inForeground) {
            startPolling()
        } else {
            stopPolling()
        }
    }

    private fun applyRemoteGroupState(group: CarGroup) {
        _fuelLevel.value = group.fuelLevel
        _groupMemberUids.value = group.memberUids
        _groupOwnerUid.value = group.ownerUid
        _currentUid.value = repository.currentUid() ?: _currentUid.value
        latestGroupBookingsUpdatedAtMs = group.lastBookingsUpdatedAtMs
        latestSharedLocation = group.carLocation.takeIf { it.isNotBlank() }
        val parked = group.toParkedLocation()
        _parkedLocation.value = parked
        _currentLocation.value = parked?.address?.takeIf { it.isNotBlank() }
            ?: group.carLocation.takeIf { it.isNotBlank() }
            ?: AppStrings.forLanguage(settings.value.language).defaultLocation
        val current = settings.value
        val changed = current.allUsers != group.users ||
            current.carModelId != group.carModelId ||
            current.propulsionType != group.propulsionType ||
            current.inviteCode != group.inviteCode ||
            current.homeLat != group.homeLat ||
            current.homeLon != group.homeLon ||
            current.homeAddressHint != group.homeAddressHint
        if (changed) {
            settingsManager.applyGroup(group)
        }
    }

    fun clearOnboardingError() {
        _onboardingError.value = null
    }

    fun createGroup(
        users: List<String>,
        carModelId: String,
        propulsionType: PropulsionType,
        onSuccess: (CarGroup) -> Unit
    ) {
        viewModelScope.launch {
            _isOnboardingBusy.value = true
            _onboardingError.value = null
            try {
                val strings = AppStrings.forLanguage(settings.value.language)
                val group = repository.createGroup(
                    users = users,
                    carModelId = carModelId,
                    propulsionType = propulsionType,
                    defaultLocation = strings.defaultLocation
                )
                onSuccess(group)
            } catch (e: Exception) {
                recordNonFatal(e)
                _onboardingError.value = e.localizedMessage ?: "Errore nella creazione del gruppo"
            } finally {
                _isOnboardingBusy.value = false
            }
        }
    }

    fun joinGroup(code: String, onSuccess: (CarGroup) -> Unit) {
        viewModelScope.launch {
            _isOnboardingBusy.value = true
            _onboardingError.value = null
            try {
                val group = repository.joinGroupByCode(code)
                onSuccess(group)
            } catch (e: Exception) {
                recordNonFatal(e)
                val strings = AppStrings.forLanguage(settings.value.language)
                _onboardingError.value = when (e) {
                    is IllegalArgumentException, is IllegalStateException -> strings.groupNotFound
                    else -> e.localizedMessage ?: strings.groupNotFound
                }
            } finally {
                _isOnboardingBusy.value = false
            }
        }
    }

    fun completeGroupSelection(group: CarGroup, selectedDeviceUser: String) {
        stopPolling()
        clearGroupRuntimeState()
        settingsManager.applyGroup(group, selectedDeviceUser)
        _fuelLevel.value = group.fuelLevel
        _groupMemberUids.value = group.memberUids
        _groupOwnerUid.value = group.ownerUid
        _currentUid.value = repository.currentUid() ?: _currentUid.value
        latestGroupBookingsUpdatedAtMs = group.lastBookingsUpdatedAtMs
        latestSharedLocation = group.carLocation.takeIf { it.isNotBlank() }
        val parked = group.toParkedLocation()
        _parkedLocation.value = parked
        _currentLocation.value = parked?.address?.takeIf { it.isNotBlank() }
            ?: group.carLocation.takeIf { it.isNotBlank() }
            ?: AppStrings.forLanguage(settings.value.language).defaultLocation
        fetchPrenotazioni()
        startPolling()
        viewModelScope.launch {
            syncOwnProfileToCloud(settings.value)
        }
    }

    fun rotateInviteCode(onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val initialSettings = settings.value
            val groupId = initialSettings.groupId?.takeIf { it.isNotBlank() }
            val oldCode = initialSettings.inviteCode?.takeIf { it.isNotBlank() }
            if (groupId == null || oldCode == null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                val newCode = repository.rotateInviteCode(groupId, oldCode)
                settingsManager.updateSettings(settings.value.copy(inviteCode = newCode))
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    fun removeMember(memberUid: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null || memberUid.isBlank()) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                repository.removeMemberUid(groupId, memberUid)
                _groupMemberUids.value = _groupMemberUids.value.filterNot { it == memberUid }
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    fun leaveGroup(onFinished: (() -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId
            stopPolling()
            if (!groupId.isNullOrBlank()) {
                repository.leaveGroup(groupId)
            }
            settingsManager.clearGroup()
            clearGroupRuntimeState()
            onFinished?.invoke()
        }
    }

    private suspend fun syncOwnProfileToCloud(current: UserSettings) {
        if (!_isFirebaseConfigured.value) return
        val groupId = current.groupId?.takeIf { it.isNotBlank() } ?: return
        val driverName = current.currentDeviceUser?.takeIf { it.isNotBlank() }
            ?: current.allUsers.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: return
        try {
            val photoBase64 = withContext(Dispatchers.IO) {
                if (!current.profilePhotoUri.isNullOrBlank()) {
                    ProfilePhotoHelper.encodePhotoToBase64Thumbnail(current.profilePhotoUri)
                } else {
                    null
                }
            }
            repository.upsertProfile(
                groupId = groupId,
                displayName = driverName,
                avatarId = if (photoBase64 == null) (current.profileAvatarId ?: "cat") else current.profileAvatarId,
                photoBase64 = photoBase64
            )
        } catch (e: Exception) {
            recordNonFatal(e)
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (!manual && hasAutoCheckedUpdates) return
        if (_isCheckingUpdate.value) return
        hasAutoCheckedUpdates = true
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (manual) {
                _updateCheckMessage.value = null
            }
            val strings = AppStrings.forLanguage(settings.value.language)
            when (val result = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME, BuildConfig.GITHUB_UPDATE_REPO)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableUpdate.value = result.release
                    _updateDownloadState.value = UpdateDownloadState.Idle
                    _updateCheckMessage.value = null
                }
                is UpdateCheckResult.UpToDate -> {
                    if (manual) {
                        _updateCheckMessage.value = strings.appUpToDate
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (manual) {
                        _updateCheckMessage.value = strings.updateCheckError
                    }
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun startUpdateDownload() {
        val release = _availableUpdate.value ?: return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            AppUpdateManager.downloadApk(getApplication(), release).collect { state ->
                _updateDownloadState.value = state
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun dismissUpdateDialog() {
        if (_updateDownloadState.value is UpdateDownloadState.Downloading) return
        _availableUpdate.value = null
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun clearUpdateCheckMessage() {
        _updateCheckMessage.value = null
    }

    fun setCurrentGpsAsHomeGarage(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult(false)
                return@launch
            }
            try {
                val home = LocationService.captureHomeLocation(getApplication())
                if (home == null) {
                    onResult(false)
                    return@launch
                }
                repository.updateHomeLocation(groupId, home.lat, home.lon, home.addressHint)
                settingsManager.updateSettings(
                    settings.value.copy(
                        homeLat = home.lat,
                        homeLon = home.lon,
                        homeAddressHint = home.addressHint
                    )
                )
                refreshLocation()
                onResult(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult(false)
            }
        }
    }

    fun clearHomeGarage(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult(false)
                return@launch
            }
            try {
                repository.updateHomeLocation(groupId, null, null, null)
                settingsManager.updateSettings(
                    settings.value.copy(
                        homeLat = null,
                        homeLon = null,
                        homeAddressHint = null
                    )
                )
                refreshLocation()
                onResult(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult(false)
            }
        }
    }

    private suspend fun resolveAndSyncLocation(bookings: List<Prenotazione>) {
        val currentSettings = settings.value
        val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() } ?: return
        val strings = AppStrings.forLanguage(currentSettings.language)
        val effectiveDeviceUser = currentSettings.currentDeviceUser?.takeIf { it.isNotBlank() }
            ?: currentSettings.allUsers.firstOrNull()
            ?: currentSettings.user1Name

        val isTagDetected = if (currentSettings.useSmartTag) {
            LocationService.isSmartTagNearby(getApplication(), currentSettings.smartTagName)
        } else {
            false
        }

        val action = LocationService.decideLocationAction(
            bookings = bookings,
            now = LocalDateTime.now(),
            currentDeviceUser = effectiveDeviceUser,
            useSmartTag = currentSettings.useSmartTag,
            isSmartTagDetected = isTagDetected
        )

        when (action) {
            LocationAction.USE_DEFAULT_GARAGE -> {
                val saved = _parkedLocation.value
                _currentLocation.value = saved?.address?.takeIf { it.isNotBlank() } ?: strings.defaultLocation
            }
            LocationAction.READ_SHARED_LOCATION -> {
                val shared = _parkedLocation.value?.address?.takeIf { it.isNotBlank() }
                    ?: latestSharedLocation
                    ?: try {
                        repository.getGroupOnce(groupId)?.carLocation?.takeIf { it.isNotBlank() }
                    } catch (_: Exception) {
                        null
                    }
                _currentLocation.value = if (!shared.isNullOrBlank()) shared else strings.defaultLocation
            }
            LocationAction.UPDATE_FROM_DEVICE_GPS -> {
                val resolved = LocationService.resolveHighAccuracyLocation(
                    context = getApplication(),
                    fallback = strings.defaultLocation,
                    homeLat = currentSettings.homeLat,
                    homeLon = currentSettings.homeLon,
                    homeAddressHint = currentSettings.homeAddressHint
                )
                if (resolved != null) {
                    _currentLocation.value = resolved.address
                    latestSharedLocation = resolved.address
                    try {
                        if (currentSettings.useSmartTag && isTagDetected) {
                            val prev = _parkedLocation.value
                            val keepNote = if (prev != null && LocationService.haversineMeters(
                                    prev.lat, prev.lon, resolved.lat, resolved.lon
                                ) <= 50.0
                            ) prev.note else ""
                            val nowMs = System.currentTimeMillis()
                            repository.updateParkedLocation(
                                groupId = groupId,
                                lat = resolved.lat,
                                lon = resolved.lon,
                                address = resolved.address,
                                note = keepNote,
                                parkedBy = effectiveDeviceUser,
                                parkedAt = nowMs
                            )
                            _parkedLocation.value = ParkedLocation(
                                lat = resolved.lat,
                                lon = resolved.lon,
                                address = resolved.address,
                                note = keepNote,
                                parkedBy = effectiveDeviceUser,
                                parkedAt = nowMs
                            )
                        } else {
                            repository.updateCarLocation(groupId, resolved.address)
                        }
                    } catch (e: Exception) {
                        recordNonFatal(e)
                    }
                }
            }
        }
    }

    fun saveParkedLocationAt(
        lat: Double,
        lon: Double,
        note: String,
        onFinished: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onFinished(false)
                return@launch
            }
            val strings = AppStrings.forLanguage(currentSettings.language)
            val effectiveUser = currentSettings.currentDeviceUser?.takeIf { it.isNotBlank() }
                ?: currentSettings.allUsers.firstOrNull()
                ?: currentSettings.user1Name
            _isSavingParking.value = true
            try {
                val safeLat = lat.coerceIn(-90.0, 90.0)
                val safeLon = lon.coerceIn(-180.0, 180.0)
                val address = LocationService.resolveAddressForCoordinates(
                    context = getApplication(),
                    lat = safeLat,
                    lon = safeLon,
                    fallback = strings.defaultLocation,
                    homeLat = currentSettings.homeLat,
                    homeLon = currentSettings.homeLon,
                    homeAddressHint = currentSettings.homeAddressHint
                )
                val nowMs = System.currentTimeMillis()
                val cleanedNote = note.trim().take(120)
                repository.updateParkedLocation(
                    groupId = groupId,
                    lat = safeLat,
                    lon = safeLon,
                    address = address,
                    note = cleanedNote,
                    parkedBy = effectiveUser,
                    parkedAt = nowMs
                )
                _currentLocation.value = address
                latestSharedLocation = address
                _parkedLocation.value = ParkedLocation(
                    lat = safeLat,
                    lon = safeLon,
                    address = address,
                    note = cleanedNote,
                    parkedBy = effectiveUser,
                    parkedAt = nowMs
                )
                onFinished(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onFinished(false)
            } finally {
                _isSavingParking.value = false
            }
        }
    }

    fun saveCurrentLocationAsParking(note: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onFinished(false)
                return@launch
            }
            val strings = AppStrings.forLanguage(currentSettings.language)
            val effectiveUser = currentSettings.currentDeviceUser?.takeIf { it.isNotBlank() }
                ?: currentSettings.allUsers.firstOrNull()
                ?: currentSettings.user1Name
            _isSavingParking.value = true
            try {
                val resolved = LocationService.resolveHighAccuracyLocation(
                    context = getApplication(),
                    fallback = strings.defaultLocation,
                    homeLat = currentSettings.homeLat,
                    homeLon = currentSettings.homeLon,
                    homeAddressHint = currentSettings.homeAddressHint
                )
                if (resolved == null) {
                    onFinished(false)
                    return@launch
                }
                val nowMs = System.currentTimeMillis()
                val cleanedNote = note.trim().take(120)
                repository.updateParkedLocation(
                    groupId = groupId,
                    lat = resolved.lat,
                    lon = resolved.lon,
                    address = resolved.address,
                    note = cleanedNote,
                    parkedBy = effectiveUser,
                    parkedAt = nowMs
                )
                _currentLocation.value = resolved.address
                latestSharedLocation = resolved.address
                _parkedLocation.value = ParkedLocation(
                    lat = resolved.lat,
                    lon = resolved.lon,
                    address = resolved.address,
                    note = cleanedNote,
                    parkedBy = effectiveUser,
                    parkedAt = nowMs
                )
                onFinished(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onFinished(false)
            } finally {
                _isSavingParking.value = false
            }
        }
    }

    fun clearParkedLocation(onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onFinished(false)
                return@launch
            }
            val strings = AppStrings.forLanguage(currentSettings.language)
            _isSavingParking.value = true
            try {
                repository.clearParkedLocation(groupId, strings.defaultLocation)
                _parkedLocation.value = null
                _currentLocation.value = strings.defaultLocation
                latestSharedLocation = strings.defaultLocation
                onFinished(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onFinished(false)
            } finally {
                _isSavingParking.value = false
            }
        }
    }

    fun refreshLocation() {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() } ?: return@launch
            val bookings = (uiState.value as? UiState.Success)?.prenotazioni
            if (bookings != null) {
                resolveAndSyncLocation(bookings)
            } else {
                try {
                    val list = repository.getBookingsOnce(groupId)
                    processBookingsAndNotify(list)
                    _uiState.value = UiState.Success(list)
                    resolveAndSyncLocation(list)
                } catch (_: Exception) {
                    val strings = AppStrings.forLanguage(settings.value.language)
                    _currentLocation.value = strings.defaultLocation
                }
            }
        }
    }

    fun refreshAll(onFinished: (() -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onFinished?.invoke()
                return@launch
            }
            _isRefreshing.value = true
            try {
                supervisorScope {
                    val bookingsDeferred = async { repository.getBookingsOnce(groupId) }
                    val groupDeferred = async { repository.getGroupOnce(groupId) }

                    var currentList: List<Prenotazione>? = null
                    try {
                        val list = bookingsDeferred.await()
                        currentList = list
                        processBookingsAndNotify(list)
                        _uiState.value = UiState.Success(list)
                    } catch (e: Exception) {
                        recordNonFatal(e)
                        if (_uiState.value !is UiState.Success) {
                            _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nel caricamento")
                        }
                    }

                    try {
                        groupDeferred.await()?.let { applyRemoteGroupState(it) }
                    } catch (e: Exception) {
                        recordNonFatal(e)
                    }

                    if (currentList != null) {
                        try {
                            resolveAndSyncLocation(currentList)
                        } catch (_: Exception) {}
                    }
                }
            } finally {
                _isRefreshing.value = false
                onFinished?.invoke()
            }
        }
    }

    fun updateSettings(newSettings: UserSettings, onFinished: ((Boolean) -> Unit)? = null) {
        val oldSettings = settings.value
        val groupConfigChanged = oldSettings.allUsers != newSettings.allUsers ||
            oldSettings.carModelId != newSettings.carModelId ||
            oldSettings.propulsionType != newSettings.propulsionType
        val profileChanged = oldSettings.profilePhotoUri != newSettings.profilePhotoUri ||
            oldSettings.profileAvatarId != newSettings.profileAvatarId ||
            oldSettings.currentDeviceUser != newSettings.currentDeviceUser
        settingsManager.updateSettings(newSettings)
        refreshLocation()
        val groupId = newSettings.groupId?.takeIf { it.isNotBlank() }
        if (profileChanged && groupId != null) {
            viewModelScope.launch {
                syncOwnProfileToCloud(newSettings)
            }
        }
        if (groupConfigChanged && groupId != null) {
            viewModelScope.launch {
                try {
                    repository.updateGroupConfig(
                        groupId = groupId,
                        users = newSettings.allUsers,
                        carModelId = newSettings.carModelId,
                        propulsionType = newSettings.propulsionType
                    )
                    onFinished?.invoke(true)
                } catch (e: Exception) {
                    recordNonFatal(e)
                    settingsManager.updateSettings(oldSettings)
                    onFinished?.invoke(false)
                }
            }
        } else {
            onFinished?.invoke(true)
        }
    }

    private fun processBookingsAndNotify(list: List<Prenotazione>) {
        val currentDev = settings.value.currentDeviceUser?.takeIf { it.isNotBlank() }
        val uid = repository.currentUid() ?: _currentUid.value
        val syncCursorMs = latestGroupBookingsUpdatedAtMs ?: System.currentTimeMillis()
        synchronized(BookingNotificationStore.syncLock) {
            if (notificationStore.isSeeded) {
                val strings = AppStrings.forLanguage(settings.value.language)
                val previousSnapshots = notificationStore.knownSnapshots()
                val events = BookingNotificationLogic.detectEvents(
                    previousSnapshots = previousSnapshots,
                    incoming = list,
                    deletedIds = emptySet(),
                    currentDeviceUser = currentDev,
                    currentUid = uid,
                    isFullSnapshot = true
                )
                val deliveredKeys = mutableSetOf<String>()
                for (event in events) {
                    if (BookingNotifier.notifyBookingEvent(getApplication(), event, strings)) {
                        deliveredKeys.add(BookingNotificationLogic.eventKey(event.type, event.booking.id))
                    }
                }
                val updatedSnapshots = BookingNotificationLogic.computeUpdatedSnapshots(
                    previousSnapshots = previousSnapshots,
                    incoming = list,
                    deletedIds = emptySet(),
                    currentDeviceUser = currentDev,
                    currentUid = uid,
                    deliveredEventKeys = deliveredKeys,
                    isFullSnapshot = true
                )
                notificationStore.saveSnapshots(updatedSnapshots)
                if (deliveredKeys.size == events.size && syncCursorMs > 0L) {
                    notificationStore.saveLastBookingsUpdatedAtMs(syncCursorMs)
                }
            } else {
                notificationStore.markSeen(list, syncTimestampMs = syncCursorMs)
            }
        }
    }

    fun fetchPrenotazioni() {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() } ?: return@launch
            _uiState.value = UiState.Loading
            try {
                val group = repository.getGroupOnce(groupId)
                if (group != null) applyRemoteGroupState(group)
                val list = repository.getBookingsOnce(groupId)
                processBookingsAndNotify(list)
                _uiState.value = UiState.Success(list)
                resolveAndSyncLocation(list)
            } catch (e: Exception) {
                recordNonFatal(e)
                _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nel caricamento delle prenotazioni")
            }
        }
    }

    fun addPrenotazione(
        data: String,
        oraInizio: String,
        oraFine: String,
        conducente: String,
        note: String,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            val currentBookings = (_uiState.value as? UiState.Success)?.prenotazioni.orEmpty()
            val validationError = com.example.ui.dialogs.BookingValidator.validate(
                dateStr = data,
                startTime = oraInizio,
                endTime = oraFine,
                existingBookings = currentBookings
            )
            if (validationError != null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                val uid = repository.ensureSignedIn()
                _currentUid.value = uid
                val id = UUID.randomUUID().toString().take(8)
                val p = Prenotazione(id, data, oraInizio, oraFine, conducente, note, createdByUid = uid)
                repository.addBooking(groupId, p)
                notificationStore.upsertSnapshot(p)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    fun deletePrenotazione(id: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            val activeUser = currentSettings.currentDeviceUser?.takeIf { it.isNotBlank() }
                ?: currentSettings.allUsers.firstOrNull()
                ?: currentSettings.user1Name
            val uid = repository.currentUid() ?: _currentUid.value
            val existing = (_uiState.value as? UiState.Success)?.prenotazioni?.find { it.id == id }
            if (existing != null && !com.example.ui.dialogs.BookingOwnership.canModify(existing, activeUser, uid)) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                repository.deleteBooking(groupId, id)
                notificationStore.removeSnapshot(id)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    fun updatePrenotazione(
        id: String,
        data: String,
        oraInizio: String,
        oraFine: String,
        conducente: String,
        note: String,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val groupId = currentSettings.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            val activeUser = currentSettings.currentDeviceUser?.takeIf { it.isNotBlank() }
                ?: currentSettings.allUsers.firstOrNull()
                ?: currentSettings.user1Name
            val uid = repository.currentUid() ?: _currentUid.value
            val currentBookings = (_uiState.value as? UiState.Success)?.prenotazioni.orEmpty()
            val existing = currentBookings.find { it.id == id }
            if (existing != null && !com.example.ui.dialogs.BookingOwnership.canModify(existing, activeUser, uid)) {
                onResult?.invoke(false)
                return@launch
            }
            val validationError = com.example.ui.dialogs.BookingValidator.validate(
                dateStr = data,
                startTime = oraInizio,
                endTime = oraFine,
                existingBookings = currentBookings,
                excludeBookingId = id
            )
            if (validationError != null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                val p = Prenotazione(id, data, oraInizio, oraFine, conducente, note, createdByUid = existing?.createdByUid ?: uid.orEmpty())
                repository.updateBooking(groupId, p)
                notificationStore.upsertSnapshot(p)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    fun updateFuelLevel(level: Int, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                repository.updateFuelLevel(groupId, level)
                _fuelLevel.value = level
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                onResult?.invoke(false)
            }
        }
    }

    private fun recordNonFatal(t: Throwable) {
        try {
            Firebase.crashlytics.recordException(t)
        } catch (_: Exception) {}
    }
}
