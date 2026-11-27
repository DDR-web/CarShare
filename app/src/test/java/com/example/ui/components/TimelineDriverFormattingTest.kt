package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineDriverFormattingTest {
    @Test
    fun testFormattingWithKnownNames() {
        val result1 = DriverLabelFormatter.format("Alex", "Alex", "Sara", "Utente 1", "Utente 2")
        val result2 = DriverLabelFormatter.format("Sara", "Alex", "Sara", "Utente 1", "Utente 2")
        assertEquals("Alex", result1)
        assertEquals("Sara", result2)
    }

    @Test
    fun testFormattingWithEmptyNamesFallback() {
        val result1 = DriverLabelFormatter.format("Utente 1", "", "", "Utente 1", "Utente 2")
        val result2 = DriverLabelFormatter.format("Utente 2", "", "", "Utente 1", "Utente 2")
        assertEquals("Utente 1", result1)
        assertEquals("Utente 2", result2)
    }

    @Test
    fun testFormattingWithCustomConducente() {
        val result = DriverLabelFormatter.format("Meccanico", "Alex", "Sara", "Utente 1", "Utente 2")
        assertEquals("Meccanico", result)
    }

    @Test
    fun testExactMatchBeatsSubstringMatch() {
        assertEquals("Alberto", DriverLabelFormatter.format("Alberto", "Al", "Alberto", "U1", "U2"))
        assertEquals(1, DriverLabelFormatter.findUserIndex("Alberto", listOf("Al", "Alberto")))
        assertEquals(0, DriverLabelFormatter.findUserIndex("Al", listOf("Al", "Alberto")))
    }
}
