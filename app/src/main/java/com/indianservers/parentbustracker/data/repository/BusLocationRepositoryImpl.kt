package com.indianservers.parentbustracker.data.repository

import com.indianservers.parentbustracker.core.network.ApiClient
import com.indianservers.parentbustracker.data.remote.BusTrackingApi
import com.indianservers.parentbustracker.data.tracking.toDomain
import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.repository.BusLocationRepository

class BusLocationRepositoryImpl(
    private val apiFactory: (String) -> BusTrackingApi = ApiClient::create,
) : BusLocationRepository {
    override suspend fun getLatestBusLocation(
        apiBaseUrl: String,
        busId: String,
    ): Result<BusLocation> {
        if (apiBaseUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("API base URL is not configured."))
        }

        if (busId.isBlank()) {
            return Result.failure(IllegalArgumentException("Selected Bus ID is not configured."))
        }

        return runCatching {
            val response = apiFactory(apiBaseUrl.trim()).getLatestBusLocation(busId.trim())
            val location = response.data

            if (!response.success || location == null) {
                error(response.message ?: "Latest bus location is not available.")
            }

            location.toDomain()
        }
    }
}
