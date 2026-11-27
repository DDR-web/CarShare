package com.example.data.settings

import com.example.data.vehicle.PropulsionType
import com.example.data.vehicle.VehicleCatalog
import com.example.ui.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SettingsManagerTest {
    @Test
    fun testVehicleCatalogContainsSkodaFabia() {
        val car = VehicleCatalog.findCarById("skoda_fabia")
        assertNotNull(car)
        assertEquals("Skoda Fabia", car?.name)
        assertEquals(PropulsionType.FUEL, car?.defaultPropulsion)
    }

    @Test
    fun testUserSettingsDefaults() {
        val settings = UserSettings(
            user1Name = "Sarah",
            user2Name = "Tom",
            language = "it",
            theme = AppTheme.STANDARD,
            carModelId = "skoda_fabia",
            propulsionType = PropulsionType.FUEL
        )
        assertEquals("Sarah", settings.user1Name)
        assertEquals("Tom", settings.user2Name)
        assertEquals("it", settings.language)
        assertEquals(AppTheme.STANDARD, settings.theme)
        assertEquals("skoda_fabia", settings.carModelId)
        assertEquals(PropulsionType.FUEL, settings.propulsionType)
        assertEquals(false, settings.useSmartTag)
        assertEquals("SmartTag", settings.smartTagName)
    }

    @Test
    fun testDarkBlueAndSmartTagSettingsCopy() {
        val settings = UserSettings(
            theme = AppTheme.DARK_BLUE,
            useSmartTag = true,
            smartTagName = "Tile Auto"
        )
        assertEquals(AppTheme.DARK_BLUE, settings.theme)
        assertEquals(true, settings.useSmartTag)
        assertEquals("Tile Auto", settings.smartTagName)
    }
}
