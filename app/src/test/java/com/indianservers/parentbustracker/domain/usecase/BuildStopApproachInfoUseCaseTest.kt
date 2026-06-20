package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.model.BusRouteConfig
import com.indianservers.parentbustracker.domain.model.SchoolStop
import com.indianservers.parentbustracker.domain.model.StopApproachState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildStopApproachInfoUseCaseTest {
    private val useCase = BuildStopApproachInfoUseCase()

    @Test
    fun `missing selected stop returns not configured`() {
        val info = useCase(
            location = busLocation(latitude = 16.5062, longitude = 80.6480),
            routeConfig = BusRouteConfig(),
        )

        assertEquals(StopApproachState.NOT_CONFIGURED, info.state)
    }

    @Test
    fun `very close bus is arrived at selected stop`() {
        val info = useCase(
            location = busLocation(latitude = 16.5062, longitude = 80.6480),
            routeConfig = routeConfig(stopLatitude = 16.5062, stopLongitude = 80.6480),
        )

        assertEquals(StopApproachState.ARRIVED, info.state)
        assertEquals(0, info.approxEtaMinutes)
        assertTrue(info.etaText.contains("Arriving now"))
    }

    @Test
    fun `bus within near stop radius creates near stop status`() {
        val info = useCase(
            location = busLocation(latitude = 16.5062, longitude = 80.6480, speedKmph = 18.0),
            routeConfig = routeConfig(stopLatitude = 16.5072, stopLongitude = 80.6480),
        )

        assertEquals(StopApproachState.NEAR_STOP, info.state)
        assertEquals(1, info.approxEtaMinutes)
        assertTrue(info.distanceText.endsWith("m from pickup stop"))
    }

    @Test
    fun `bus within one kilometer is approaching stop`() {
        val info = useCase(
            location = busLocation(latitude = 16.5062, longitude = 80.6480, speedKmph = 24.0),
            routeConfig = routeConfig(stopLatitude = 16.5122, stopLongitude = 80.6480),
        )

        assertEquals(StopApproachState.APPROACHING, info.state)
        assertTrue(info.etaText.startsWith("Approx ETA:"))
    }

    @Test
    fun `missing speed uses conservative fallback ETA`() {
        val info = useCase(
            location = busLocation(latitude = 16.5062, longitude = 80.6480, speedKmph = null),
            routeConfig = routeConfig(stopLatitude = 16.5122, stopLongitude = 80.6480),
        )

        assertEquals(StopApproachState.APPROACHING, info.state)
        assertTrue(requireNotNull(info.approxEtaMinutes) >= 1)
    }

    private fun routeConfig(
        stopLatitude: Double?,
        stopLongitude: Double?,
    ) = BusRouteConfig(
        busId = "BUS-001",
        selectedStopId = "STOP-1",
        stops = listOf(
            SchoolStop(
                stopId = "STOP-1",
                stopName = "School Gate",
                latitude = stopLatitude,
                longitude = stopLongitude,
                sequence = 1,
                scheduledTime = "08:15",
            ),
        ),
    )

    private fun busLocation(
        latitude: Double,
        longitude: Double,
        speedKmph: Double? = 18.0,
    ) = BusLocation(
        busId = "BUS-001",
        latitude = latitude,
        longitude = longitude,
        speedKmph = speedKmph,
        heading = null,
        lastUpdatedAt = "2026-06-20T08:10:00Z",
        status = "Moving",
    )
}
