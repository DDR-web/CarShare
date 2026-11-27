package com.example.data.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VehicleCatalogTest {
    @Test
    fun findsEachVehicleById() {
        assertEquals("Skoda Fabia", VehicleCatalog.findCarById("skoda_fabia")?.name)
        assertEquals("Peugeot 207", VehicleCatalog.findCarById("peugeot_207")?.name)
        assertEquals("Peugeot 207", VehicleCatalog.findCarById("PEUGEOT_207")?.name)
    }

    @Test
    fun unknownIdIsNull() {
        assertNull(VehicleCatalog.findCarById("unknown"))
    }

    @Test
    fun idsAreUniqueAndAllListed() {
        val ids = VehicleCatalog.AVAILABLE_VEHICLES.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertNotNull(VehicleCatalog.AVAILABLE_VEHICLES.find { it === VehicleCatalog.PEUGEOT_207 })
    }

    @Test
    fun peugeotAssetExists() {
        val file = File("src/main/res/drawable/car_peugeot_207.png")
        assertTrue(file.exists() && file.length() > 5000)
    }
}
