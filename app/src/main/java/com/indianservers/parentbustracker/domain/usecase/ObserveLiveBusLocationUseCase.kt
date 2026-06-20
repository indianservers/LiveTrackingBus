package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient

class ObserveLiveBusLocationUseCase(
    private val liveTrackingClient: LiveTrackingClient,
) {
    operator fun invoke(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ) = liveTrackingClient.observeBusLocation(
        apiBaseUrl = apiBaseUrl.trim(),
        busId = busId.trim(),
        intervalSeconds = intervalSeconds,
    )

    fun close() {
        liveTrackingClient.close()
    }
}
