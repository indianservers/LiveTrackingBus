package com.indianservers.parentbustracker.domain.tracking

enum class TrackingTransportMode(
    val label: String,
) {
    SSE("SSE"),
    WEBSOCKET("WebSocket"),
    POLLING("Polling"),
}
