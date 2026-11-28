package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FirebaseConfigParserTest {

    private val sampleJson = """
        {
          "project_info": {
            "project_number": "123456789012",
            "project_id": "my-family-carshare",
            "storage_bucket": "my-family-carshare.firebasestorage.app"
          },
          "client": [
            {
              "client_info": {
                "mobilesdk_app_id": "1:123456789012:android:abcdef1234567890abcdef",
                "android_client_info": {
                  "package_name": "com.carshare.app"
                }
              },
              "api_key": [
                {
                  "current_key": "AIzaSyExampleKeyWithEnoughLength12345"
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesValidGoogleServicesJson() {
        val cfg = FirebaseConfigParser.parseGoogleServicesJson(sampleJson)
        assertEquals("my-family-carshare", cfg.projectId)
        assertEquals("1:123456789012:android:abcdef1234567890abcdef", cfg.applicationId)
        assertEquals("AIzaSyExampleKeyWithEnoughLength12345", cfg.apiKey)
        assertEquals("123456789012", cfg.gcmSenderId)
        assertEquals("my-family-carshare.firebasestorage.app", cfg.storageBucket)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsExamplePlaceholderJson() {
        val placeholder = """
            {
              "project_info": { "project_number": "000000000000", "project_id": "your-firebase-project-id" },
              "client": [{
                "client_info": { "mobilesdk_app_id": "1:000000000000:android:0000000000000000000000" },
                "api_key": [{ "current_key": "REPLACE_WITH_YOUR_FIREBASE_API_KEY" }]
              }]
            }
        """.trimIndent()
        FirebaseConfigParser.parseGoogleServicesJson(placeholder)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedJson() {
        FirebaseConfigParser.parseGoogleServicesJson("not json at all")
    }

    @Test
    fun validatesManualConfigAndDerivesSenderId() {
        val cfg = FirebaseConfigParser.validateManual(
            projectId = "family-car-42",
            applicationId = "1:987654321:android:112233445566",
            apiKey = "AIzaSyManualValidKey1234567890"
        )
        assertEquals("family-car-42", cfg.projectId)
        assertEquals("987654321", cfg.gcmSenderId)
        assertEquals("family-car-42.firebasestorage.app", cfg.storageBucket)
    }
}
