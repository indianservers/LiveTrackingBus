package com.indianservers.parentbustracker.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {
    @Test
    fun `isConfigured is false when API URL is missing`() {
        val settings = AppSettings(apiBaseUrl = "", selectedBusId = "BUS-001")

        assertFalse(settings.isConfigured)
    }

    @Test
    fun `isConfigured is false when bus ID is missing`() {
        val settings = AppSettings(apiBaseUrl = "https://indianservers.com/busapi", selectedBusId = "")

        assertFalse(settings.isConfigured)
    }

    @Test
    fun `isConfigured is true when URL and bus ID are present`() {
        val settings = AppSettings(apiBaseUrl = "https://indianservers.com/busapi", selectedBusId = "BUS-001")

        assertTrue(settings.isConfigured)
    }
}
