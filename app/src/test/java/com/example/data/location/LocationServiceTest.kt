package com.example.data.location

import com.example.data.Prenotazione
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class LocationServiceTest {
    @Test
    fun testFallbackWhenLocationNull() {
        val result = LocationService.formatLocation(null, "Home Garage")
        assertEquals("Home Garage", result)
    }

    @Test
    fun testFormatLocationWithLocality() {
        val result = LocationService.formatLocation(
            thoroughfare = "Via Roma",
            locality = "Milano",
            fallback = "Home Garage"
        )
        assertEquals("Via Roma, Milano", result)
    }

    @Test
    fun testFormatLocationWithOnlyLocality() {
        val result = LocationService.formatLocation(
            thoroughfare = null,
            locality = "Roma",
            fallback = "Home Garage"
        )
        assertEquals("Roma", result)
    }

    @Test
    fun testHomeGeofenceWithinOneKilometer() {
        val homeLat = 45.4642
        val homeLon = 9.1900
        val homeHint = "via esempio"

        // Near: ~200 meters away from configured home
        val near = LocationService.isNearHome(45.4655, 9.1910, "Via Vicina", homeLat, homeLon, homeHint)
        org.junit.Assert.assertTrue("Location 200m away should be near home", near)

        // Address contains configured home street hint
        val addressMatch = LocationService.isNearHome(0.0, 0.0, "Via Esempio, 12, Milano", homeLat, homeLon, homeHint)
        org.junit.Assert.assertTrue("Address containing home hint should match", addressMatch)

        // Far away in Rome
        val far = LocationService.isNearHome(41.9028, 12.4964, "Via del Corso, Roma", homeLat, homeLon, homeHint)
        org.junit.Assert.assertFalse("Location in Rome should not be near home", far)

        // No home configured -> never matches
        val unconfigured = LocationService.isNearHome(homeLat, homeLon, "Via Esempio", null, null, null)
        org.junit.Assert.assertFalse("Unconfigured home should not match", unconfigured)
    }

    @Test
    fun testNoActiveBookingAlwaysUsesDefaultGarage() {
        val now = LocalDateTime.of(2026, 11, 8, 14, 0)
        val bookings = listOf(
            Prenotazione("1", "08/11/2026", "09:00", "11:00", "Alex", "")
        )
        val actionUser1 = LocationService.decideLocationAction(
            bookings = bookings,
            now = now,
            currentDeviceUser = "Alex",
            useSmartTag = false,
            isSmartTagDetected = false
        )
        val actionUser2 = LocationService.decideLocationAction(
            bookings = bookings,
            now = now,
            currentDeviceUser = "Sara",
            useSmartTag = false,
            isSmartTagDetected = false
        )
        assertEquals(LocationAction.USE_DEFAULT_GARAGE, actionUser1)
        assertEquals(LocationAction.USE_DEFAULT_GARAGE, actionUser2)
    }

    @Test
    fun testActiveBookingUpdatesOnlyForActiveBookingDriver() {
        val now = LocalDateTime.of(2026, 11, 8, 10, 0)
        val bookings = listOf(
            Prenotazione("1", "08/11/2026", "09:00", "11:00", "Alex", "")
        )
        // User 1 (Alex) opens the app during his active booking -> updates GPS
        val actionUser1 = LocationService.decideLocationAction(
            bookings = bookings,
            now = now,
            currentDeviceUser = "Alex",
            useSmartTag = false,
            isSmartTagDetected = false
        )
        assertEquals(LocationAction.UPDATE_FROM_DEVICE_GPS, actionUser1)

        // User 2 (Sara) opens the app during Alex's active booking -> does NOT update with her GPS
        val actionUser2 = LocationService.decideLocationAction(
            bookings = bookings,
            now = now,
            currentDeviceUser = "Sara",
            useSmartTag = false,
            isSmartTagDetected = false
        )
        assertEquals(LocationAction.READ_SHARED_LOCATION, actionUser2)
    }

    @Test
    fun testSmartTagModeOverridesBookingRules() {
        val now = LocalDateTime.of(2026, 11, 8, 14, 0) // No active booking
        val bookings = emptyList<Prenotazione>()

        // Smart Tag mode ON and detected via Bluetooth -> updates from GPS even without active booking
        val detectedAction = LocationService.decideLocationAction(
            bookings = bookings,
            now = now,
            currentDeviceUser = "Alex",
            useSmartTag = true,
            isSmartTagDetected = true
        )
        assertEquals(LocationAction.UPDATE_FROM_DEVICE_GPS, detectedAction)

        // Smart Tag mode ON and NOT detected -> reads shared Smart Tag location even if user has active booking
        val activeBookings = listOf(
            Prenotazione("1", "08/11/2026", "13:00", "15:00", "Alex", "")
        )
        val notDetectedDuringBooking = LocationService.decideLocationAction(
            bookings = activeBookings,
            now = now,
            currentDeviceUser = "Alex",
            useSmartTag = true,
            isSmartTagDetected = false
        )
        assertEquals(LocationAction.READ_SHARED_LOCATION, notDetectedDuringBooking)
    }
}
