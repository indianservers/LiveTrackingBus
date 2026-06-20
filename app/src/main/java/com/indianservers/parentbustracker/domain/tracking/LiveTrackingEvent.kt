package com.indianservers.parentbustracker.domain.tracking

import com.indianservers.parentbustracker.domain.model.BusLocation

sealed interface LiveTrackingEvent {
    data class TransportChanged(
        val transportMode: TrackingTransportMode,
    ) : LiveTrackingEvent

    data class LocationUpdated(
        val location: BusLocation,
        val transportMode: TrackingTransportMode,
    ) : LiveTrackingEvent

    data class Error(
        val message: String,
        val transportMode: TrackingTransportMode,
        val canFallback: Boolean = true,
    ) : LiveTrackingEvent

    data class Closed(
        val transportMode: TrackingTransportMode,
        val canFallback: Boolean = true,
    ) : LiveTrackingEvent
}
