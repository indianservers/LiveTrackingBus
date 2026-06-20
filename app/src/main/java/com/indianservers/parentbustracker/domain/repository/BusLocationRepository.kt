package com.indianservers.parentbustracker.domain.repository

import com.indianservers.parentbustracker.domain.model.BusLocation

interface BusLocationRepository {
    suspend fun getLatestBusLocation(
        apiBaseUrl: String,
        busId: String,
    ): Result<BusLocation>
}
