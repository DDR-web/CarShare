package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CarGroup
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
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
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
        settingsManager.updateLanguage(lang)
    }

    fun configureFirebase(config: FirebaseConfig) {
        val ok = FirebaseRuntimeManager.saveAndInitialize(getApplication(), config)
        if (ok) {
            _isFirebaseConfigured.value = true
            _onboardingError.value = null
            if (!settings.value.groupId.isNullOrBlank()) {
                fetchPrenotazioni()
                startPolling()
            }
        }
    }

    fun resetFirebaseConfig() {
        stopPolling()
        settingsManager.clearGroup()
        FirebaseRuntimeManager.clearSavedConfig(getApplication())
        _fuelLevel.value = null
        _uiState.value = UiState.Success(emptyList())
        _isFirebaseConfigured.value = FirebaseRuntimeManager.ensureInitialized(getApplication())
    }

    fun startPolling() {
        if (!_isFirebaseConfigured.value) return
        val groupId = settings.value.groupId?.takeIf { it.isNotBlank() } ?: return
        if (realtimeSyncJob?.isActive == true) return
        realtimeSyncJob = viewModelScope.launch {
            try {
                repository.ensureSignedIn()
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
                groupJob.join()
                bookingsJob.join()
            } catch (e: Exception) {
                recordNonFatal(e)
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
        latestSharedLocation = group.carLocation.takeIf { it.isNotBlank() }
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
                _onboardingError.value = strings.groupNotFound
            } finally {
                _isOnboardingBusy.value = false
            }
        }
    }

    fun completeGroupSelection(group: CarGroup, selectedDeviceUser: String) {
        stopPolling()
        settingsManager.applyGroup(group, selectedDeviceUser)
        _fuelLevel.value = group.fuelLevel
        latestSharedLocation = group.carLocation.takeIf { it.isNotBlank() }
        fetchPrenotazioni()
        startPolling()
    }

    fun leaveGroup(onFinished: (() -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId
            stopPolling()
            if (!groupId.isNullOrBlank()) {
                repository.leaveGroup(groupId)
            }
            settingsManager.clearGroup()
            _fuelLevel.value = null
            _uiState.value = UiState.Success(emptyList())
            onFinished?.invoke()
        }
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
                _currentLocation.value = strings.defaultLocation
            }
            LocationAction.READ_SHARED_LOCATION -> {
                val shared = latestSharedLocation ?: try {
                    repository.getGroupOnce(groupId)?.carLocation?.takeIf { it.isNotBlank() }
                } catch (_: Exception) {
                    null
                }
                _currentLocation.value = if (!shared.isNullOrBlank()) shared else strings.defaultLocation
            }
            LocationAction.UPDATE_FROM_DEVICE_GPS -> {
                val loc = LocationService.resolveCurrentLocation(
                    context = getApplication(),
                    fallback = strings.defaultLocation,
                    homeLat = currentSettings.homeLat,
                    homeLon = currentSettings.homeLon,
                    homeAddressHint = currentSettings.homeAddressHint
                )
                _currentLocation.value = loc
                latestSharedLocation = loc
                try {
                    repository.updateCarLocation(groupId, loc)
                } catch (e: Exception) {
                    recordNonFatal(e)
                }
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
                    _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nel caricamento")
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
        settingsManager.updateSettings(newSettings)
        refreshLocation()
        val groupId = newSettings.groupId?.takeIf { it.isNotBlank() }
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
                    onFinished?.invoke(false)
                }
            }
        } else {
            onFinished?.invoke(true)
        }
    }

    private fun processBookingsAndNotify(list: List<Prenotazione>) {
        val currentDev = settings.value.currentDeviceUser?.takeIf { it.isNotBlank() }
        synchronized(BookingNotificationStore.syncLock) {
            if (notificationStore.isSeeded) {
                val strings = AppStrings.forLanguage(settings.value.language)
                val previousKnown = notificationStore.knownIds()
                val newOnes = BookingNotificationLogic.newBookingsToNotify(
                    list,
                    previousKnown,
                    currentDev
                )
                val deliveredIds = mutableSetOf<String>()
                for (booking in newOnes) {
                    if (BookingNotifier.notifyNewBooking(getApplication(), booking, strings)) {
                        deliveredIds.add(booking.id)
                    }
                }
                val updatedKnown = BookingNotificationLogic.computeUpdatedKnownIds(
                    previousKnownIds = previousKnown,
                    allBookings = list,
                    currentDeviceUser = currentDev,
                    deliveredBookingIds = deliveredIds
                )
                notificationStore.saveKnownIds(updatedKnown)
            } else {
                notificationStore.markSeen(list)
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
            try {
                val id = UUID.randomUUID().toString().take(8)
                val p = Prenotazione(id, data, oraInizio, oraFine, conducente, note)
                // Pre-register our own newly created booking id so this device doesn't notify itself
                notificationStore.addKnownId(id)
                repository.addBooking(groupId, p)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nell'aggiunta della prenotazione")
                onResult?.invoke(false)
            }
        }
    }

    fun deletePrenotazione(id: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                repository.deleteBooking(groupId, id)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nell'eliminazione della prenotazione")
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
            val groupId = settings.value.groupId?.takeIf { it.isNotBlank() }
            if (groupId == null) {
                onResult?.invoke(false)
                return@launch
            }
            try {
                val p = Prenotazione(id, data, oraInizio, oraFine, conducente, note)
                repository.updateBooking(groupId, p)
                onResult?.invoke(true)
            } catch (e: Exception) {
                recordNonFatal(e)
                _uiState.value = UiState.Error(e.localizedMessage ?: "Errore nella modifica della prenotazione")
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
