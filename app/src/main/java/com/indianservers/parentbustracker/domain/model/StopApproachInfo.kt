package com.indianservers.parentbustracker.domain.model

data class StopApproachInfo(
    val state: StopApproachState = StopApproachState.UNAVAILABLE,
    val selectedStopId: String = "",
    val selectedStopName: String? = null,
    val distanceMeters: Double? = null,
    val approxEtaMinutes: Int? = null,
    val distanceText: String = "Distance to pickup stop unavailable",
    val etaText: String = "Approx ETA unavailable",
    val statusText: String = "Select a pickup stop to show approach status",
) {
    val hasUsableStop: Boolean
        get() = selectedStopId.isNotBlank() && selectedStopName != null
}

enum class StopApproachState(
    val label: String,
) {
    NOT_CONFIGURED("No pickup stop selected"),
    UNAVAILABLE("Pickup stop unavailable"),
    EN_ROUTE("En route to pickup stop"),
    APPROACHING("Approaching pickup stop"),
    NEAR_STOP("Near pickup stop"),
    ARRIVED("Arrived at pickup stop"),
}
