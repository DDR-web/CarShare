package com.example.ui.components

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CarPlatformCardTest {
    @Test
    fun testCarAssetExistsAndIsNotEmpty() {
        val file = File("src/main/res/drawable/car_skoda_fabia.png")
        assertTrue("car_skoda_fabia.png must exist", file.exists())
        assertTrue("car_skoda_fabia.png must not be empty", file.length() > 5000)
    }
}
