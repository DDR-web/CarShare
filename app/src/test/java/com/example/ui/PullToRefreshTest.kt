package com.example.ui

import org.junit.Assert.assertNotNull
import org.junit.Test

class PullToRefreshTest {
    @Test
    fun testRefreshAllMethodExists() {
        val vmClass = CarShareViewModel::class.java
        // Verify isRefreshing property exists
        val isRefreshingMethod = vmClass.methods.find { it.name == "isRefreshing" || it.name == "getIsRefreshing" }
        assertNotNull("isRefreshing property must exist on CarShareViewModel", isRefreshingMethod)

        // Verify refreshAll method exists
        val refreshAllMethod = vmClass.methods.find { it.name == "refreshAll" }
        assertNotNull("refreshAll method must exist on CarShareViewModel", refreshAllMethod)
    }
}
