package com.example.ui.i18n

import org.junit.Assert.assertEquals
import org.junit.Test

class AppStringsTest {
    @Test
    fun testLanguageSelectionResolvesCorrectStrings() {
        val itStrings = AppStrings.forLanguage("it")
        assertEquals("Auto Disponibile", itStrings.carAvailable)
        assertEquals("Auto in Uso", itStrings.carInUse)
        assertEquals("Carburante", itStrings.fuel)
        assertEquals("Batteria", itStrings.battery)
        assertEquals("Programma Condiviso", itStrings.sharedSchedule)
        assertEquals("Posizione:", itStrings.currentLocation)
        assertEquals("Garage di Casa", itStrings.defaultLocation)
        assertEquals("Riprova", itStrings.retry)
        assertEquals("IN CORSO", itStrings.activeNow)

        val enStrings = AppStrings.forLanguage("en")
        assertEquals("Car Available", enStrings.carAvailable)
        assertEquals("Car in Use", enStrings.carInUse)
        assertEquals("Fuel", enStrings.fuel)
        assertEquals("Battery", enStrings.battery)
        assertEquals("Shared Schedule", enStrings.sharedSchedule)
        assertEquals("Current Location:", enStrings.currentLocation)
        assertEquals("Home Garage", enStrings.defaultLocation)
        assertEquals("Retry", enStrings.retry)
        assertEquals("NOW", enStrings.activeNow)
    }

    @Test
    fun testGreetingFormatting() {
        val itStrings = AppStrings.forLanguage("it")
        assertEquals("Ciao Alex", itStrings.greeting("Alex"))
        assertEquals("Ciao Sarah", itStrings.greeting("Sarah", "Tom"))

        val enStrings = AppStrings.forLanguage("en")
        assertEquals("Hi Alex", enStrings.greeting("Alex"))
        assertEquals("Hi Sarah", enStrings.greeting("Sarah", "Tom"))
    }

    @Test
    fun testNewBookingTextIncludesDriverDateAndBothTimes() {
        val itStrings = AppStrings.forLanguage("it")
        val itText = itStrings.newBookingText("Sarah", "29/10/2026", "09:00", "13:00")
        assertEquals("Sarah ha prenotato l'auto per il 29/10/2026 dalle 09:00 alle 13:00", itText)

        val enStrings = AppStrings.forLanguage("en")
        val enText = enStrings.newBookingText("Tom", "29/10/2026", "14:30", "18:00")
        assertEquals("Tom booked the car on 29/10/2026 from 14:30 to 18:00", enText)
    }

    @Test
    fun testDarkBlueThemeAndSmartTagStrings() {
        val itStrings = AppStrings.forLanguage("it")
        assertEquals("Dark Blue", itStrings.darkBlueTheme)
        assertEquals("Smart Tag (Bluetooth)", itStrings.smartTagMode)

        val enStrings = AppStrings.forLanguage("en")
        assertEquals("Dark Blue", enStrings.darkBlueTheme)
        assertEquals("Smart Tag (Bluetooth)", enStrings.smartTagMode)
    }
}
