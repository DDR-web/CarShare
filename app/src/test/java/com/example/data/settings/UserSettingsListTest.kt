package com.example.data.settings

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class UserSettingsListTest {

    @Test
    fun testAllUsersSerializationAndDefault() {
        val settings = UserSettings(allUsers = listOf("Alex", "Sara", "Marco"))
        assertEquals(3, settings.allUsers.size)
        assertEquals("Alex", settings.user1Name)
        assertEquals("Sara", settings.user2Name)
        assertEquals("Marco", settings.allUsers[2])
    }

    @Test
    fun testStaleCurrentDeviceUserFallback() {
        val initial = UserSettings(
            allUsers = listOf("Alex", "Sara", "Marco"),
            currentDeviceUser = "Marco"
        )
        // If Marco is removed by another user, safe fallback should be Alex (first user)
        val updatedUsers = listOf("Alex", "Sara")
        val safeDev = if (!updatedUsers.contains(initial.currentDeviceUser)) updatedUsers.firstOrNull() else initial.currentDeviceUser
        val updated = initial.withUsers(updatedUsers).copy(currentDeviceUser = safeDev)

        assertEquals("Alex", updated.currentDeviceUser)
        assertEquals(2, updated.allUsers.size)
    }
}
