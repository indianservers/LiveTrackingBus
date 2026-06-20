package com.indianservers.parentbustracker.data.tracking

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.indianservers.parentbustracker.core.tracking.TrackingEndpointConstants
import com.indianservers.parentbustracker.data.remote.dto.ApiResponseDto
import com.indianservers.parentbustracker.data.remote.dto.BusLocationDto
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import okhttp3.Response

class SseLiveTrackingClient(
    private val okHttpClient: OkHttpClient = OkHttpClient(),
    private val gson: Gson = Gson(),
) : LiveTrackingClient {
    private var eventSource: EventSource? = null

    override fun observeBusLocation(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ): Flow<LiveTrackingEvent> = callbackFlow {
        val request = Request.Builder()
            .url(
                TrackingUrlBuilder.httpUrl(
                    apiBaseUrl = apiBaseUrl,
                    pathPattern = TrackingEndpointConstants.SSE_LATEST_LOCATION_PATH,
                    busId = busId,
                ),
            )
            .header("Accept", "text/event-stream")
            .build()

        trySend(LiveTrackingEvent.TransportChanged(TrackingTransportMode.SSE))

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String,
            ) {
                parseLocation(data)
                    .onSuccess { location ->
                        trySend(
                            LiveTrackingEvent.LocationUpdated(
                                location = location,
                                transportMode = TrackingTransportMode.SSE,
                            ),
                        )
                    }
                    .onFailure { throwable ->
                        trySend(
                            LiveTrackingEvent.Error(
                                message = throwable.message ?: "Invalid SSE location update.",
                                transportMode = TrackingTransportMode.SSE,
                            ),
                        )
                    }
            }

            override fun onFailure(
                eventSource: EventSource,
                t: Throwable?,
                response: Response?,
            ) {
                trySend(
                    LiveTrackingEvent.Error(
                        message = t?.message ?: "SSE tracking stream unavailable.",
                        transportMode = TrackingTransportMode.SSE,
                    ),
                )
                close(t)
            }

            override fun onClosed(eventSource: EventSource) {
                trySend(LiveTrackingEvent.Closed(TrackingTransportMode.SSE))
                close()
            }
        }

        eventSource = EventSources.createFactory(okHttpClient)
            .newEventSource(request, listener)

        awaitClose {
            eventSource?.cancel()
            eventSource = null
        }
    }

    override fun close() {
        eventSource?.cancel()
        eventSource = null
    }

    private fun parseLocation(data: String) = runCatching {
        val responseType = object : TypeToken<ApiResponseDto<BusLocationDto>>() {}.type
        val response = gson.fromJson<ApiResponseDto<BusLocationDto>>(data, responseType)
        val dto = response.data

        if (!response.success || dto == null) {
            error(response.message ?: "SSE location update is empty.")
        }

        dto.toDomain()
    }
}
