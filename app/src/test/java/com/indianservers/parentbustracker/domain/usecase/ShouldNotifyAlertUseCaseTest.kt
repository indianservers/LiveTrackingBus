package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.model.SafetyAlert
import com.indianservers.parentbustracker.domain.model.SafetyAlertSeverity
import com.indianservers.parentbustracker.domain.model.SafetyAlertType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShouldNotifyAlertUseCaseTest {
    @Test
    fun `deduplicates alerts during cooldown`() {
        var now = 1_000L
        val useCase = ShouldNotifyAlertUseCase(nowMillis = { now })
        val alert = SafetyAlert(
            type = SafetyAlertType.LOCATION_STALE,
            title = "Stale",
            message = "Location stale",
            severity = SafetyAlertSeverity.WARNING,
        )

        assertTrue(useCase(alert))
        assertFalse(useCase(alert))

        now += 121_000L
        assertTrue(useCase(alert))
    }
}
