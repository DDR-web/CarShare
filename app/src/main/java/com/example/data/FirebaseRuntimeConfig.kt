package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

data class FirebaseConfig(
    val projectId: String,
    val applicationId: String,
    val apiKey: String,
    val gcmSenderId: String? = null,
    val storageBucket: String? = null
)

object FirebaseConfigParser {
    private val PLACEHOLDER_MARKERS = setOf(
        "your-firebase-project-id",
        "REPLACE_WITH_YOUR_FIREBASE_API_KEY",
        "1:000000000000:android:0000000000000000000000"
    )

    /**
     * Parses a Firebase `google-services.json` file without external JSON libraries
     * so it works identically on Android and JVM unit tests.
     */
    fun parseGoogleServicesJson(
        jsonText: String,
        preferredPackageName: String = "com.carshare.app"
    ): FirebaseConfig {
        val text = jsonText.trim()
        require(text.startsWith("{") && text.endsWith("}")) { "Invalid JSON file" }

        val projectId = extractJsonString(text, "project_id")
            ?: throw IllegalArgumentException("Missing project_id in google-services.json")
        val projectNumber = extractJsonString(text, "project_number")
        val storageBucket = extractJsonString(text, "storage_bucket")

        // Prefer client block matching preferredPackageName if multiple clients exist
        val clientSection = selectClientSection(text, preferredPackageName)
        val applicationId = extractJsonString(clientSection, "mobilesdk_app_id")
            ?: extractJsonString(text, "mobilesdk_app_id")
            ?: throw IllegalArgumentException("Missing mobilesdk_app_id in google-services.json")
        val apiKey = extractJsonString(clientSection, "current_key")
            ?: extractJsonString(text, "current_key")
            ?: throw IllegalArgumentException("Missing api_key.current_key in google-services.json")

        return validateManual(
            projectId = projectId,
            applicationId = applicationId,
            apiKey = apiKey,
            gcmSenderId = projectNumber,
            storageBucket = storageBucket
        )
    }

    fun validateManual(
        projectId: String,
        applicationId: String,
        apiKey: String,
        gcmSenderId: String? = null,
        storageBucket: String? = null
    ): FirebaseConfig {
        val pid = projectId.trim()
        val appId = applicationId.trim()
        val key = apiKey.trim()

        require(pid.isNotBlank() && pid !in PLACEHOLDER_MARKERS) { "Invalid Project ID" }
        require(appId.isNotBlank() && appId !in PLACEHOLDER_MARKERS && appId.contains(":android:")) {
            "Invalid Android App ID (expected 1:...:android:...)"
        }
        require(key.isNotBlank() && key !in PLACEHOLDER_MARKERS && key.length >= 20) {
            "Invalid Firebase API Key"
        }

        val sender = gcmSenderId?.trim()?.takeIf { it.isNotBlank() && it != "000000000000" }
            ?: appId.split(":").getOrNull(1)?.takeIf { it.all(Char::isDigit) }
        val bucket = storageBucket?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("your-firebase") }
            ?: "$pid.firebasestorage.app"

        return FirebaseConfig(
            projectId = pid,
            applicationId = appId,
            apiKey = key,
            gcmSenderId = sender,
            storageBucket = bucket
        )
    }

    private fun selectClientSection(json: String, packageName: String): String {
        val idx = json.indexOf("\"$packageName\"")
        if (idx == -1) return json
        val start = (idx - 300).coerceAtLeast(0)
        val end = (idx + 1200).coerceAtMost(json.length)
        return json.substring(start, end)
    }

    private fun extractJsonString(json: String, key: String): String? {
        val regex = Regex(""""${Regex.escape(key)}"\s*:\s*"([^"]+)"""")
        return regex.find(json)?.groupValues?.getOrNull(1)?.trim()
    }
}

object FirebaseRuntimeManager {
    private const val PREFS_NAME = "carshare_firebase_config"
    private const val KEY_PROJECT_ID = "project_id"
    private const val KEY_APP_ID = "application_id"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_GCM_SENDER_ID = "gcm_sender_id"
    private const val KEY_STORAGE_BUCKET = "storage_bucket"

    fun isEmbeddedConfigAvailable(context: Context): Boolean {
        return try {
            FirebaseOptions.fromResource(context) != null
        } catch (_: Exception) {
            false
        }
    }

    fun loadSavedConfig(context: Context): FirebaseConfig? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pid = prefs.getString(KEY_PROJECT_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val appId = prefs.getString(KEY_APP_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val apiKey = prefs.getString(KEY_API_KEY, null)?.takeIf { it.isNotBlank() } ?: return null
        val sender = prefs.getString(KEY_GCM_SENDER_ID, null)?.takeIf { it.isNotBlank() }
        val bucket = prefs.getString(KEY_STORAGE_BUCKET, null)?.takeIf { it.isNotBlank() }
        return FirebaseConfig(pid, appId, apiKey, sender, bucket)
    }

    @Synchronized
    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext
        val embedded = try {
            FirebaseOptions.fromResource(appContext)
        } catch (_: Exception) {
            null
        }
        // Cache embedded config into SharedPreferences so future updates to the universal GitHub APK
        // seamlessly preserve this phone's Firebase project without requiring a re-import.
        if (embedded != null && loadSavedConfig(appContext) == null) {
            persistEmbeddedIfValid(appContext, embedded)
        }
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return true
        }
        if (embedded != null) {
            return try {
                FirebaseApp.initializeApp(appContext, embedded)
                true
            } catch (_: Exception) {
                FirebaseApp.getApps(appContext).isNotEmpty()
            }
        }
        // 2. Check runtime user-imported configuration
        val saved = loadSavedConfig(appContext) ?: return false
        return initializeWithConfig(appContext, saved)
    }

    private fun persistEmbeddedIfValid(appContext: Context, options: FirebaseOptions) {
        val pid = options.projectId?.takeIf { it.isNotBlank() } ?: return
        val appId = options.applicationId.takeIf { it.isNotBlank() } ?: return
        val apiKey = options.apiKey.takeIf { it.isNotBlank() } ?: return
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_PROJECT_ID, pid)
            putString(KEY_APP_ID, appId)
            putString(KEY_API_KEY, apiKey)
            putString(KEY_GCM_SENDER_ID, options.gcmSenderId)
            putString(KEY_STORAGE_BUCKET, options.storageBucket)
        }
    }

    @Synchronized
    fun saveAndInitialize(context: Context, config: FirebaseConfig): Boolean {
        val appContext = context.applicationContext
        // Delete any previously initialized app if switching projects
        FirebaseApp.getApps(appContext).toList().forEach { app ->
            try {
                app.delete()
            } catch (_: Exception) {}
        }
        val ok = initializeWithConfig(appContext, config)
        if (ok) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putString(KEY_PROJECT_ID, config.projectId)
                putString(KEY_APP_ID, config.applicationId)
                putString(KEY_API_KEY, config.apiKey)
                putString(KEY_GCM_SENDER_ID, config.gcmSenderId)
                putString(KEY_STORAGE_BUCKET, config.storageBucket)
            }
        }
        return ok
    }

    @Synchronized
    fun clearSavedConfig(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            clear()
        }
        if (!isEmbeddedConfigAvailable(appContext)) {
            FirebaseApp.getApps(appContext).toList().forEach { app ->
                try {
                    app.delete()
                } catch (_: Exception) {}
            }
        }
    }

    fun activeProjectId(context: Context): String? {
        return try {
            val appContext = context.applicationContext
            FirebaseApp.getApps(appContext).firstOrNull()?.options?.projectId
                ?: loadSavedConfig(appContext)?.projectId
        } catch (_: Exception) {
            null
        }
    }

    private fun initializeWithConfig(appContext: Context, config: FirebaseConfig): Boolean {
        return try {
            val builder = FirebaseOptions.Builder()
                .setProjectId(config.projectId)
                .setApplicationId(config.applicationId)
                .setApiKey(config.apiKey)
            config.gcmSenderId?.let { builder.setGcmSenderId(it) }
            config.storageBucket?.let { builder.setStorageBucket(it) }
            FirebaseApp.initializeApp(appContext, builder.build())
            true
        } catch (_: Exception) {
            FirebaseApp.getApps(appContext).isNotEmpty()
        }
    }
}
