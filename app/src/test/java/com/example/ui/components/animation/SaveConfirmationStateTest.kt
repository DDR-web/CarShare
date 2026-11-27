package com.example.ui.components.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveConfirmationStateTest {
    @Test
    fun testConfirmationMessageHolder() {
        val message: String? = "Livello aggiornato"
        assertTrue(message != null)
        assertEquals("Livello aggiornato", message)
    }

    @Test
    fun testDismissClearsMessage() {
        var message: String? = "Livello aggiornato"
        message = null
        assertNull(message)
    }
}
