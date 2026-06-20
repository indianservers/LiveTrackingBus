package com.indianservers.parentbustracker.data.tracking

import com.indianservers.parentbustracker.core.tracking.TrackingConstants
import com.indianservers.parentbustracker.domain.repository.BusLocationRepository
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

class PollingLiveTrackingClient(
    private val busLocationRepository: BusLocationRepository,
) : LiveTrackingClient {
    override fun observeBusLocation(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ): Flow<LiveTrackingEvent> = flow {
        emit(LiveTrackingEvent.TransportChanged(TrackingTransportMode.POLLING))

        val safeIntervalMillis = intervalSeconds.coerceIn(
            TrackingConstants.MIN_TRACKING_INTERVAL_SECONDS,
            TrackingConstants.MAX_TRACKING_INTERVAL_SECONDS,
        ) * 1_000L

        while (currentCoroutineContext().isActive) {
            val result = busLocationRepository.getLatestBusLocation(
                apiBaseUrl = apiBaseUrl,
                busId = busId,
            )

            result.fold(
                onSuccess = { location ->
                    emit(
                        LiveTrackingEvent.LocationUpdated(
                            location = location,
                            transportMode = TrackingTransportMode.POLLING,
                        ),
                    )
                },
                onFailure = { throwable ->
                    emit(
                        LiveTrackingEvent.Error(
                            message = throwable.message ?: "Unable to fetch latest bus location.",
                            transportMode = TrackingTransportMode.POLLING,
                            canFallback = false,
                        ),
                    )
                },
            )

            delay(safeIntervalMillis)
        }
    }

    override fun close() = Unit
}
