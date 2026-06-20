package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.model.BusMovementState
import com.indianservers.parentbustracker.domain.model.EtaInfo
import com.indianservers.parentbustracker.domain.model.LocationFreshness
import com.indianservers.parentbustracker.domain.model.TrackingConnectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildTripStatusUseCaseTest {
    @Test
    fun `fresh moving location is parent friendly`() {
        val useCase = BuildTripStatusUseCase(
            nowMillis = { 1_781_976_630_000L },
        )

        val status = useCase(
            selectedBusId = "BUS-001",
            location = busLocation(
                speedKmph = 24.0,
                status = "moving",
                lastUpdatedAt = "2026-06-20T17:30:00Z",
            ),
            isTrackingActive = true,
        )

        assertEquals(TrackingConnectionState.CONNECTED, status.connectionState)
        assertEquals(BusMovementState.MOVING, status.movementState)
        assertEquals(LocationFreshness.FRESH, status.freshness)
        assertEquals("Updated 30 seconds ago", status.lastUpdatedText)
        assertTrue(status.eta is EtaInfo.Unavailable)
    }

    @Test
    fun `old location is stale`() {
        val useCase = BuildTripStatusUseCase(
            nowMillis = { 1_781_976_630_000L },
        )

        val status = useCase(
            selectedBusId = "BUS-001",
            location = busLocation(
                speedKmph = 0.0,
                status = "stopped",
                lastUpdatedAt = "2026-06-20T17:20:00Z",
            ),
            isTrackingActive = true,
        )

        assertEquals(BusMovementState.STOPPED, status.movementState)
        assertEquals(LocationFreshness.STALE, status.freshness)
    }

    @Test
    fun `offline status is recognized`() {
        val useCase = BuildTripStatusUseCase()

        val status = useCase(
            selectedBusId = "BUS-001",
            location = busLocation(
                speedKmph = null,
                status = "offline",
                lastUpdatedAt = null,
            ),
            isTrackingActive = false,
        )

        assertEquals(BusMovementState.OFFLINE, status.movementState)
        assertEquals(LocationFreshness.UNKNOWN, status.freshness)
    }

    @Test
    fun `missing bus selection returns disconnected state`() {
        val useCase = BuildTripStatusUseCase()

        val status = useCase(
            selectedBusId = "",
            location = null,
            isTrackingActive = false,
        )

        assertEquals(TrackingConnectionState.DISCONNECTED, status.connectionState)
        assertEquals("No bus selected", status.summary)
    }

    private fun busLocation(
        speedKmph: Double?,
        status: String?,
        lastUpdatedAt: String?,
    ) = BusLocation(
        busId = "BUS-001",
        latitude = 16.5062,
        longitude = 80.6480,
        speedKmph = speedKmph,
        heading = null,
        lastUpdatedAt = lastUpdatedAt,
        status = status,
    )
}
