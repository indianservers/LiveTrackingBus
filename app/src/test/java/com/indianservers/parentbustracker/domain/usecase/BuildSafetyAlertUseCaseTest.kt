package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.model.BusMovementState
import com.indianservers.parentbustracker.domain.model.LocationFreshness
import com.indianservers.parentbustracker.domain.model.SafetyAlertType
import com.indianservers.parentbustracker.domain.model.StopApproachInfo
import com.indianservers.parentbustracker.domain.model.StopApproachState
import com.indianservers.parentbustracker.domain.model.TrackingConnectionState
import com.indianservers.parentbustracker.domain.model.TripStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuildSafetyAlertUseCaseTest {
    private val useCase = BuildSafetyAlertUseCase()

    @Test
    fun `network offline takes priority`() {
        val alert = useCase(
            tripStatus = TripStatus(),
            isNetworkAvailable = false,
            routeConfigError = null,
            selectedBusId = "BUS-001",
        )

        assertEquals(SafetyAlertType.NETWORK_OFFLINE, alert?.type)
    }

    @Test
    fun `stale location creates warning alert`() {
        val alert = useCase(
            tripStatus = TripStatus(
                busId = "BUS-001",
                connectionState = TrackingConnectionState.CONNECTED,
                freshness = LocationFreshness.STALE,
                lastUpdatedText = "Updated 5 minutes ago",
            ),
            isNetworkAvailable = true,
            routeConfigError = null,
            selectedBusId = "BUS-001",
        )

        assertEquals(SafetyAlertType.LOCATION_STALE, alert?.type)
    }

    @Test
    fun `offline bus creates critical alert`() {
        val alert = useCase(
            tripStatus = TripStatus(
                busId = "BUS-001",
                movementState = BusMovementState.OFFLINE,
            ),
            isNetworkAvailable = true,
            routeConfigError = null,
            selectedBusId = "BUS-001",
        )

        assertEquals(SafetyAlertType.BUS_OFFLINE, alert?.type)
    }

    @Test
    fun `no selected bus suppresses alert`() {
        val alert = useCase(
            tripStatus = TripStatus(),
            isNetworkAvailable = false,
            routeConfigError = "Route error",
            selectedBusId = "",
        )

        assertNull(alert)
    }

    @Test
    fun `near selected stop creates near stop alert`() {
        val alert = useCase(
            tripStatus = TripStatus(
                busId = "BUS-001",
                connectionState = TrackingConnectionState.CONNECTED,
                freshness = LocationFreshness.FRESH,
            ),
            isNetworkAvailable = true,
            routeConfigError = null,
            selectedBusId = "BUS-001",
            stopApproachInfo = StopApproachInfo(
                state = StopApproachState.NEAR_STOP,
                selectedStopId = "STOP-1",
                selectedStopName = "School Gate",
                distanceMeters = 120.0,
                approxEtaMinutes = 1,
                distanceText = "120 m from pickup stop",
                etaText = "Approx ETA: 1 min",
                statusText = "Bus is near School Gate",
            ),
        )

        assertEquals(SafetyAlertType.NEAR_SELECTED_STOP, alert?.type)
    }
}
