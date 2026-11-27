package com.example.ui.dialogs

import com.example.data.settings.UserSettings
import com.example.data.vehicle.PropulsionType
import com.example.ui.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsDialogContractTest {
    @Test
    fun testSettingsUpdateProducesConsistentState() {
        val initial = UserSettings(
            user1Name = "Sarah",
            user2Name = "Tom",
            language = "it",
            theme = AppTheme.STANDARD,
            carModelId = "skoda_fabia",
            propulsionType = PropulsionType.FUEL
        )

        val updated = initial.copy(
            language = "en",
            theme = AppTheme.YELLOW_OLED,
            propulsionType = PropulsionType.BATTERY
        )

        assertEquals("en", updated.language)
        assertEquals(AppTheme.YELLOW_OLED, updated.theme)
        assertEquals(PropulsionType.BATTERY, updated.propulsionType)
    }

    @Test
    fun testDynamicUsersAdditionAndSelection() {
        val initial = UserSettings(allUsers = listOf("Alex", "Sara"))
        val added = initial.withUsers(initial.allUsers + "Marco")

        assertEquals(3, added.allUsers.size)
        assertEquals("Alex", added.user1Name)
        assertEquals("Sara", added.user2Name)
        assertEquals("Marco", added.allUsers[2])

        val removed = added.withUsers(added.allUsers.filterIndexed { index, _ -> index != 2 })
        assertEquals(2, removed.allUsers.size)
        assertEquals(listOf("Alex", "Sara"), removed.allUsers)
    }
}
