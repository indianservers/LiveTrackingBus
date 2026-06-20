package com.indianservers.parentbustracker.data.tracking

import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerFriendlyLiveTrackingClientTest {
    @Test
    fun `uses SSE when SSE emits location updates`() = runTest {
        val client = ServerFriendlyLiveTrackingClient(
            sseClient = FakeClient(
                events = listOf(
                    LiveTrackingEvent.TransportChanged(TrackingTransportMode.SSE),
                    LiveTrackingEvent.LocationUpdated(fakeLocation(), TrackingTransportMode.SSE),
                ),
            ),
            webSocketClient = FakeClient(),
            pollingClient = FakeClient(),
        )

        val events = client.observeBusLocation(
            apiBaseUrl = "https://indianservers.com/busapi",
            busId = "BUS-001",
            intervalSeconds = 15L,
        ).toList()

        assertEquals(2, events.size)
        assertTrue(events.last() is LiveTrackingEvent.LocationUpdated)
        assertEquals(
            TrackingTransportMode.SSE,
            (events.last() as LiveTrackingEvent.LocationUpdated).transportMode,
        )
    }

    @Test
    fun `falls back from SSE to WebSocket to polling`() = runTest {
        val client = ServerFriendlyLiveTrackingClient(
            sseClient = FakeClient(
                events = listOf(
                    LiveTrackingEvent.Error("SSE unavailable.", TrackingTransportMode.SSE),
                ),
            ),
            webSocketClient = FakeClient(
                events = listOf(
                    LiveTrackingEvent.Error("WebSocket unavailable.", TrackingTransportMode.WEBSOCKET),
                ),
            ),
            pollingClient = FakeClient(
                events = listOf(
                    LiveTrackingEvent.TransportChanged(TrackingTransportMode.POLLING),
                    LiveTrackingEvent.LocationUpdated(fakeLocation(), TrackingTransportMode.POLLING),
                ),
            ),
        )

        val events = client.observeBusLocation(
            apiBaseUrl = "https://indianservers.com/busapi",
            busId = "BUS-001",
            intervalSeconds = 15L,
        ).toList()

        assertEquals(
            listOf(
                TrackingTransportMode.SSE,
                TrackingTransportMode.WEBSOCKET,
                TrackingTransportMode.POLLING,
            ),
            events.mapNotNull {
                when (it) {
                    is LiveTrackingEvent.Error -> it.transportMode
                    is LiveTrackingEvent.TransportChanged -> it.transportMode
                    else -> null
                }
            },
        )
        assertEquals(
            TrackingTransportMode.POLLING,
            (events.last() as LiveTrackingEvent.LocationUpdated).transportMode,
        )
    }

    private class FakeClient(
        private val events: List<LiveTrackingEvent> = emptyList(),
    ) : LiveTrackingClient {
        override fun observeBusLocation(
            apiBaseUrl: String,
            busId: String,
            intervalSeconds: Long,
        ): Flow<LiveTrackingEvent> = flow {
            events.forEach { emit(it) }
        }

        override fun close() = Unit
    }

    private fun fakeLocation() = BusLocation(
        busId = "BUS-001",
        latitude = 16.5062,
        longitude = 80.6480,
        speedKmph = null,
        heading = null,
        lastUpdatedAt = "2026-06-20T17:45:00Z",
        status = "Moving",
    )
}
