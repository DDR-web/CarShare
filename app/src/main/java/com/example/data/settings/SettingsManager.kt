package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.data.CarGroup
import com.example.data.vehicle.PropulsionType
import com.example.ui.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val user1Name: String = "Sarah",
    val user2Name: String = "Tom",
    val allUsers: List<String> = listOf(user1Name, user2Name),
    val currentDeviceUser: String? = null,
    val language: String = "it",
    val theme: AppTheme = AppTheme.STANDARD,
    val carModelId: String = "skoda_fabia",
    val propulsionType: PropulsionType = PropulsionType.FUEL,
    val profilePhotoUri: String? = null,
    val profileAvatarId: String? = "cat",
    val useSmartTag: Boolean = false,
    val smartTagName: String = "SmartTag",
    val groupId: String? = null,
    val inviteCode: String? = null,
    val homeLat: Double? = null,
    val homeLon: Double? = null,
    val homeAddressHint: String? = null
) {
    constructor(
        allUsers: List<String>,
        currentDeviceUser: String? = null,
        language: String = "it",
        theme: AppTheme = AppTheme.STANDARD,
        carModelId: String = "skoda_fabia",
        propulsionType: PropulsionType = PropulsionType.FUEL,
        profilePhotoUri: String? = null,
        profileAvatarId: String? = "cat",
        useSmartTag: Boolean = false,
        smartTagName: String = "SmartTag",
        groupId: String? = null,
        inviteCode: String? = null,
        homeLat: Double? = null,
        homeLon: Double? = null,
        homeAddressHint: String? = null
    ) : this(
        user1Name = allUsers.getOrElse(0) { "Sarah" },
        user2Name = allUsers.getOrElse(1) { "Tom" },
        allUsers = allUsers,
        currentDeviceUser = currentDeviceUser,
        language = language,
        theme = theme,
        carModelId = carModelId,
        propulsionType = propulsionType,
        profilePhotoUri = profilePhotoUri,
        profileAvatarId = profileAvatarId,
        useSmartTag = useSmartTag,
        smartTagName = smartTagName,
        groupId = groupId,
        inviteCode = inviteCode,
        homeLat = homeLat,
        homeLon = homeLon,
        homeAddressHint = homeAddressHint
    )

    fun withUsers(users: List<String>): UserSettings {
        val u1 = users.getOrElse(0) { "" }
        val u2 = users.getOrElse(1) { "" }
        return copy(user1Name = u1, user2Name = u2, allUsers = users)
    }
}

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("carshare_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val usersRaw = prefs.getString("all_users_list", null)
        val allUsers = if (!usersRaw.isNullOrBlank()) {
            usersRaw.split("|||").map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            val u1 = prefs.getString("user1_name", "Sarah") ?: "Sarah"
            val u2 = prefs.getString("user2_name", "Tom") ?: "Tom"
            listOf(u1, u2)
        }
        val currentDeviceUser = prefs.getString("current_device_user", null)
        val lang = prefs.getString("language", "it") ?: "it"
        val themeRaw = prefs.getString("theme", "STANDARD") ?: "STANDARD"
        val theme = try {
            AppTheme.valueOf(themeRaw)
        } catch (_: Exception) {
            when (themeRaw) {
                "NERO_GIALLO", "GIALLO" -> AppTheme.YELLOW_OLED
                "DARK_BLUE", "DARK_SLATE", "DARK" -> AppTheme.DARK_BLUE
                "PRINCESS" -> AppTheme.PRINCESS
                else -> AppTheme.STANDARD
            }
        }
        val carId = prefs.getString("car_model_id", "skoda_fabia") ?: "skoda_fabia"
        val propRaw = prefs.getString("propulsion_type", "FUEL") ?: "FUEL"
        val propulsion = try {
            PropulsionType.valueOf(propRaw)
        } catch (_: Exception) {
            PropulsionType.FUEL
        }
        val photoUri = prefs.getString("profile_photo_uri", null)
        val avatarId = prefs.getString("profile_avatar_id", "cat") ?: "cat"
        val useSmartTag = prefs.getBoolean("use_smart_tag", false)
        val smartTagName = prefs.getString("smart_tag_name", "SmartTag") ?: "SmartTag"
        val groupId = prefs.getString("group_id", null)?.takeIf { it.isNotBlank() }
        val inviteCode = prefs.getString("invite_code", null)?.takeIf { it.isNotBlank() }
        val homeLat = prefs.getString("home_lat", null)?.toDoubleOrNull()
        val homeLon = prefs.getString("home_lon", null)?.toDoubleOrNull()
        val homeAddressHint = prefs.getString("home_address_hint", null)?.takeIf { it.isNotBlank() }

        return UserSettings(
            allUsers = allUsers,
            currentDeviceUser = currentDeviceUser,
            language = lang,
            theme = theme,
            carModelId = carId,
            propulsionType = propulsion,
            profilePhotoUri = photoUri,
            profileAvatarId = avatarId,
            useSmartTag = useSmartTag,
            smartTagName = smartTagName,
            groupId = groupId,
            inviteCode = inviteCode,
            homeLat = homeLat,
            homeLon = homeLon,
            homeAddressHint = homeAddressHint
        )
    }

    fun updateSettings(newSettings: UserSettings) {
        prefs.edit {
            putString("user1_name", newSettings.user1Name)
            putString("user2_name", newSettings.user2Name)
            putString("all_users_list", newSettings.allUsers.joinToString("|||"))
            putString("current_device_user", newSettings.currentDeviceUser)
            putString("language", newSettings.language)
            putString("theme", newSettings.theme.name)
            putString("car_model_id", newSettings.carModelId)
            putString("propulsion_type", newSettings.propulsionType.name)
            putString("profile_photo_uri", newSettings.profilePhotoUri)
            putString("profile_avatar_id", newSettings.profileAvatarId)
            putBoolean("use_smart_tag", newSettings.useSmartTag)
            putString("smart_tag_name", newSettings.smartTagName)
            putString("group_id", newSettings.groupId)
            putString("invite_code", newSettings.inviteCode)
            putString("home_lat", newSettings.homeLat?.toString())
            putString("home_lon", newSettings.homeLon?.toString())
            putString("home_address_hint", newSettings.homeAddressHint)
        }
        _settings.value = newSettings
    }

    fun applyGroup(group: CarGroup, selectedDeviceUser: String? = null) {
        val current = _settings.value
        val cleanedUsers = group.users.map { it.trim() }.filter { it.isNotBlank() }
        val finalUsers = if (cleanedUsers.size < 2) {
            cleanedUsers + listOf("Sarah", "Tom").drop(cleanedUsers.size)
        } else cleanedUsers
        val candidateDev = selectedDeviceUser ?: current.currentDeviceUser
        val safeDev = if (candidateDev != null && finalUsers.any { it.equals(candidateDev, ignoreCase = true) }) {
            finalUsers.first { it.equals(candidateDev, ignoreCase = true) }
        } else {
            finalUsers.firstOrNull()
        }
        updateSettings(
            current.withUsers(finalUsers).copy(
                groupId = group.groupId,
                inviteCode = group.inviteCode,
                carModelId = group.carModelId,
                propulsionType = group.propulsionType,
                homeLat = group.homeLat,
                homeLon = group.homeLon,
                homeAddressHint = group.homeAddressHint,
                currentDeviceUser = safeDev
            )
        )
    }

    fun clearGroup() {
        updateSettings(
            _settings.value.copy(
                groupId = null,
                inviteCode = null,
                homeLat = null,
                homeLon = null,
                homeAddressHint = null
            )
        )
    }

    fun updateLanguage(lang: String) {
        updateSettings(_settings.value.copy(language = lang))
    }

    fun updateTheme(theme: AppTheme) {
        updateSettings(_settings.value.copy(theme = theme))
    }

    fun updateUserNames(u1: String, u2: String) {
        updateAllUsers(listOf(u1, u2))
    }

    fun updateAllUsers(users: List<String>) {
        val cleaned = users.map { it.trim() }.filter { it.isNotBlank() }
        val finalUsers = if (cleaned.size < 2) {
            cleaned + listOf("Sarah", "Tom").drop(cleaned.size)
        } else cleaned
        val currentDev = _settings.value.currentDeviceUser
        val safeDev = if (currentDev != null && !finalUsers.contains(currentDev)) finalUsers.firstOrNull() else currentDev
        updateSettings(_settings.value.withUsers(finalUsers).copy(currentDeviceUser = safeDev))
    }

    fun updateCurrentDeviceUser(user: String?) {
        updateSettings(_settings.value.copy(currentDeviceUser = user))
    }

    fun updateProfile(photoUri: String?, avatarId: String?) {
        updateSettings(_settings.value.copy(profilePhotoUri = photoUri, profileAvatarId = avatarId))
    }

    fun updateCarModel(carId: String) {
        updateSettings(_settings.value.copy(carModelId = carId))
    }

    fun updatePropulsion(propulsion: PropulsionType) {
        updateSettings(_settings.value.copy(propulsionType = propulsion))
    }
}
