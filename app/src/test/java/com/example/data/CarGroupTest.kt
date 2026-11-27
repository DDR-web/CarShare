package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarGroupTest {
    @Test
    fun generatedInviteCodeHasValidFormat() {
        repeat(50) {
            val code = InviteCodeHelper.generateCode()
            assertEquals(InviteCodeHelper.CODE_LENGTH, code.length)
            assertTrue(code.all { it in 'A'..'Z' || it in '0'..'9' })
        }
    }

    @Test
    fun extractCodeParsesQrPayloadAndRawInputs() {
        assertEquals("A7K9P2", InviteCodeHelper.extractCode("carshare://join?code=A7K9P2"))
        assertEquals("A7K9P2", InviteCodeHelper.extractCode("carshare://join?code=a7k9p2&v=1"))
        assertEquals("A7K9P2", InviteCodeHelper.extractCode("a7k-9p2"))
        assertEquals("A7K9P2", InviteCodeHelper.extractCode("  A7K 9P2  "))
    }

    @Test
    fun extractCodeRejectsInvalidInputs() {
        assertNull(InviteCodeHelper.extractCode(""))
        assertNull(InviteCodeHelper.extractCode("ABC"))
        assertNull(InviteCodeHelper.extractCode("ABCDEFG"))
        assertNull(InviteCodeHelper.extractCode("AB!@12"))
    }

    @Test
    fun qrPayloadRoundTripsThroughExtractCode() {
        val code = InviteCodeHelper.generateCode()
        val payload = InviteCodeHelper.toQrPayload(code)
        assertEquals(code, InviteCodeHelper.extractCode(payload))
    }
}
