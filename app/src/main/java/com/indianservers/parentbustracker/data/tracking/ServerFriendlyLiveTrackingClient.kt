package com.indianservers.parentbustracker.data.tracking

import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow

class ServerFriendlyLiveTrackingClient(
    private val sseClient: LiveTrackingClient,
    private val webSocketClient: LiveTrackingClient,
    private val pollingClient: LiveTrackingClient,
) : LiveTrackingClient {
    override fun observeBusLocation(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ): Flow<LiveTrackingEvent> = flow {
        val sseHandled = collectUntilFallback(
            client = sseClient,
            apiBaseUrl = apiBaseUrl,
            busId = busId,
            intervalSeconds = intervalSeconds,
            fallbackFrom = TrackingTransportMode.SSE,
        ) { emit(it) }

        if (!sseHandled) {
            return@flow
        }

        val webSocketHandled = collectUntilFallback(
            client = webSocketClient,
            apiBaseUrl = apiBaseUrl,
            busId = busId,
            intervalSeconds = intervalSeconds,
            fallbackFrom = TrackingTransportMode.WEBSOCKET,
        ) { emit(it) }

        if (!webSocketHandled) {
            return@flow
        }

        pollingClient.observeBusLocation(
            apiBaseUrl = apiBaseUrl,
            busId = busId,
            intervalSeconds = intervalSeconds,
        ).collect { emit(it) }
    }

    override fun close() {
        sseClient.close()
        webSocketClient.close()
        pollingClient.close()
    }

    private suspend fun collectUntilFallback(
        client: LiveTrackingClient,
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
        fallbackFrom: TrackingTransportMode,
        emitEvent: suspend (LiveTrackingEvent) -> Unit,
    ): Boolean {
        var shouldFallback = false

        client.observeBusLocation(
            apiBaseUrl = apiBaseUrl,
            busId = busId,
            intervalSeconds = intervalSeconds,
        )
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                emitEvent(
                    LiveTrackingEvent.Error(
                        message = throwable.message ?: "${fallbackFrom.label} tracking unavailable.",
                        transportMode = fallbackFrom,
                    ),
                )
                shouldFallback = true
            }
            .collect { event ->
                emitEvent(event)
                when (event) {
                    is LiveTrackingEvent.Closed -> shouldFallback = event.canFallback
                    is LiveTrackingEvent.Error -> shouldFallback = event.canFallback
                    else -> Unit
                }
            }

        return shouldFallback
    }
}
