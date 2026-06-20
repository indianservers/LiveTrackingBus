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
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class WebSocketLiveTrackingClient(
    private val okHttpClient: OkHttpClient = OkHttpClient(),
    private val gson: Gson = Gson(),
) : LiveTrackingClient {
    private var webSocket: WebSocket? = null

    override fun observeBusLocation(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ): Flow<LiveTrackingEvent> = callbackFlow {
        val request = Request.Builder()
            .url(
                TrackingUrlBuilder.websocketUrl(
                    apiBaseUrl = apiBaseUrl,
                    pathPattern = TrackingEndpointConstants.WEBSOCKET_LATEST_LOCATION_PATH,
                    busId = busId,
                ),
            )
            .build()

        trySend(LiveTrackingEvent.TransportChanged(TrackingTransportMode.WEBSOCKET))

        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                parseLocation(text)
                    .onSuccess { location ->
                        trySend(
                            LiveTrackingEvent.LocationUpdated(
                                location = location,
                                transportMode = TrackingTransportMode.WEBSOCKET,
                            ),
                        )
                    }
                    .onFailure { throwable ->
                        trySend(
                            LiveTrackingEvent.Error(
                                message = throwable.message ?: "Invalid WebSocket location update.",
                                transportMode = TrackingTransportMode.WEBSOCKET,
                            ),
                        )
                    }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(
                    LiveTrackingEvent.Error(
                        message = t.message ?: "WebSocket tracking stream unavailable.",
                        transportMode = TrackingTransportMode.WEBSOCKET,
                    ),
                )
                close(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                trySend(LiveTrackingEvent.Closed(TrackingTransportMode.WEBSOCKET))
                close()
            }
        }

        webSocket = okHttpClient.newWebSocket(request, listener)

        awaitClose {
            webSocket?.close(1000, "Tracking stopped")
            webSocket = null
        }
    }

    override fun close() {
        webSocket?.close(1000, "Tracking stopped")
        webSocket = null
    }

    private fun parseLocation(data: String) = runCatching {
        val responseType = object : TypeToken<ApiResponseDto<BusLocationDto>>() {}.type
        val response = gson.fromJson<ApiResponseDto<BusLocationDto>>(data, responseType)
        val dto = response.data

        if (!response.success || dto == null) {
            error(response.message ?: "WebSocket location update is empty.")
        }

        dto.toDomain()
    }
}
