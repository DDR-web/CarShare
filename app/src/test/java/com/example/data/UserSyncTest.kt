package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserSyncTest {
    @Test
    fun testParseUserNamesRow() {
        val row = listOf("Alex", "Sara")
        val parsed = if (row.size >= 2) Pair(row[0].trim(), row[1].trim()) else null
        assertEquals(Pair("Alex", "Sara"), parsed)
    }

    @Test
    fun testParseIncompleteRow() {
        val row = listOf("SoloUno")
        val parsed = if (row.size >= 2) Pair(row[0].trim(), row[1].trim()) else null
        assertNull(parsed)
    }
}
