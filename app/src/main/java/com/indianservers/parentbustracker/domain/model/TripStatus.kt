package com.indianservers.parentbustracker.domain.model

data class TripStatus(
    val busId: String = "",
    val connectionState: TrackingConnectionState = TrackingConnectionState.DISCONNECTED,
    val movementState: BusMovementState = BusMovementState.UNKNOWN,
    val freshness: LocationFreshness = LocationFreshness.UNKNOWN,
    val lastUpdatedAt: String? = null,
    val lastUpdatedText: String = "No bus update received yet",
    val eta: EtaInfo = EtaInfo.Unavailable,
    val summary: String = "Waiting for selected bus update",
)

enum class TrackingConnectionState(
    val label: String,
) {
    CONNECTED("Connected"),
    CONNECTING("Connecting"),
    DISCONNECTED("Disconnected"),
}

enum class BusMovementState(
    val label: String,
) {
    MOVING("Moving"),
    STOPPED("Stopped"),
    IDLE("Idle"),
    OFFLINE("Offline"),
    UNKNOWN("Unknown"),
}

enum class LocationFreshness(
    val label: String,
) {
    FRESH("Fresh"),
    STALE("Stale"),
    UNKNOWN("Unknown"),
}

sealed interface EtaInfo {
    data class Available(
        val text: String,
    ) : EtaInfo

    data object Unavailable : EtaInfo
}
