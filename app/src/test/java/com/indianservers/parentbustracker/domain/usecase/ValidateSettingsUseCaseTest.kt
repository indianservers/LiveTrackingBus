package com.indianservers.parentbustracker.domain.usecase

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateSettingsUseCaseTest {
    private val useCase = ValidateSettingsUseCase()

    @Test
    fun `empty URL fails`() {
        val result = useCase(apiBaseUrl = " ", selectedBusId = "BUS-001")

        assertFalse(result.isValid)
        assertTrue(result.message.orEmpty().contains("API base URL"))
    }

    @Test
    fun `invalid URL fails`() {
        val result = useCase(apiBaseUrl = "indianservers.com/busapi", selectedBusId = "BUS-001")

        assertFalse(result.isValid)
        assertTrue(result.message.orEmpty().contains("http:// or https://"))
    }

    @Test
    fun `malformed URL fails`() {
        val result = useCase(apiBaseUrl = "https://", selectedBusId = "BUS-001")

        assertFalse(result.isValid)
        assertTrue(result.message.orEmpty().contains("valid API base URL"))
    }

    @Test
    fun `empty bus ID fails`() {
        val result = useCase(apiBaseUrl = "https://indianservers.com/busapi", selectedBusId = " ")

        assertFalse(result.isValid)
        assertTrue(result.message.orEmpty().contains("Selected Bus ID"))
    }

    @Test
    fun `bus ID with URL path characters fails`() {
        val result = useCase(apiBaseUrl = "https://indianservers.com/busapi", selectedBusId = "BUS/001")

        assertFalse(result.isValid)
        assertTrue(result.message.orEmpty().contains("URL path characters"))
    }

    @Test
    fun `valid URL and bus ID passes`() {
        val result = useCase(apiBaseUrl = "https://indianservers.com/busapi", selectedBusId = "BUS-001")

        assertTrue(result.isValid)
        assertNull(result.message)
    }
}
