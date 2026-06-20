package com.indianservers.parentbustracker.data.remote

import com.indianservers.parentbustracker.data.remote.dto.ApiResponseDto
import com.indianservers.parentbustracker.data.remote.dto.BusConfigDto
import com.indianservers.parentbustracker.data.remote.dto.BusLocationDto
import retrofit2.http.GET
import retrofit2.http.Path

interface BusTrackingApi {
    // Future Phase 2 endpoints:
    // GET /bus/{busId}/location/latest
    // GET /bus/{busId}/config
    // GET /bus/{busId}/stream
    // WebSocket/SSE endpoint can be added when backend support is confirmed.

    @GET("bus/{busId}/location/latest")
    suspend fun getLatestBusLocation(
        @Path("busId") busId: String,
    ): ApiResponseDto<BusLocationDto>

    @GET("bus/{busId}/config")
    suspend fun getBusConfig(
        @Path("busId") busId: String,
    ): ApiResponseDto<BusConfigDto>
}
