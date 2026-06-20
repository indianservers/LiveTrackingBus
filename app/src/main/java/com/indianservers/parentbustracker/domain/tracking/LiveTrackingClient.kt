package com.indianservers.parentbustracker.domain.tracking

import kotlinx.coroutines.flow.Flow

interface LiveTrackingClient {
    fun observeBusLocation(
        apiBaseUrl: String,
        busId: String,
        intervalSeconds: Long,
    ): Flow<LiveTrackingEvent>

    fun close()
}
