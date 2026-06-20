package com.indianservers.parentbustracker.domain.repository

import com.indianservers.parentbustracker.domain.model.BusRouteConfig

interface BusRouteRepository {
    suspend fun getBusRouteConfig(
        apiBaseUrl: String,
        busId: String,
        selectedStopId: String,
    ): Result<BusRouteConfig>
}
