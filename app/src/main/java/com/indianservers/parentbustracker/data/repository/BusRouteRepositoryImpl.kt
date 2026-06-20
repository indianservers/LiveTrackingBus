package com.indianservers.parentbustracker.data.repository

import com.indianservers.parentbustracker.core.network.ApiClient
import com.indianservers.parentbustracker.data.remote.BusTrackingApi
import com.indianservers.parentbustracker.data.remote.dto.BusConfigDto
import com.indianservers.parentbustracker.data.remote.dto.RoutePointDto
import com.indianservers.parentbustracker.data.remote.dto.SchoolStopDto
import com.indianservers.parentbustracker.domain.model.BusRouteConfig
import com.indianservers.parentbustracker.domain.model.EtaPreview
import com.indianservers.parentbustracker.domain.model.RoutePoint
import com.indianservers.parentbustracker.domain.model.SchoolStop
import com.indianservers.parentbustracker.domain.repository.BusRouteRepository

class BusRouteRepositoryImpl(
    private val apiFactory: (String) -> BusTrackingApi = ApiClient::create,
) : BusRouteRepository {
    override suspend fun getBusRouteConfig(
        apiBaseUrl: String,
        busId: String,
        selectedStopId: String,
    ): Result<BusRouteConfig> {
        if (apiBaseUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("API base URL is not configured."))
        }

        if (busId.isBlank()) {
            return Result.failure(IllegalArgumentException("Selected Bus ID is not configured."))
        }

        return runCatching {
            val response = apiFactory(apiBaseUrl.trim()).getBusConfig(busId.trim())
            val config = response.data

            if (!response.success || config == null) {
                error(response.message ?: "Bus route configuration is not available.")
            }

            config.toDomain(parentSelectedStopId = selectedStopId.trim())
        }
    }
}

private fun BusConfigDto.toDomain(parentSelectedStopId: String): BusRouteConfig {
    val routeStops = (stops ?: pickupPoints).orEmpty()
        .mapNotNull { it.toDomainOrNull() }
        .sortedBy { it.sequence ?: Int.MAX_VALUE }

    val resolvedSelectedStopId = parentSelectedStopId
        .ifBlank { selectedStopId.orEmpty() }

    return BusRouteConfig(
        busId = busId,
        busName = busName,
        routeName = routeName,
        vehicleNumber = vehicleNumber,
        isActive = isActive,
        stops = routeStops,
        routePolyline = routePolyline.orEmpty().mapNotNull { it.toDomainOrNull() },
        selectedStopId = resolvedSelectedStopId,
        etaPreview = EtaPreview(
            selectedStopId = resolvedSelectedStopId,
            etaText = etaText,
            isAvailable = !etaText.isNullOrBlank(),
        ),
    )
}

private fun SchoolStopDto.toDomainOrNull(): SchoolStop? {
    val id = stopId?.trim().orEmpty()
    val name = stopName?.trim().orEmpty()
    if (id.isBlank() && name.isBlank()) return null

    return SchoolStop(
        stopId = id.ifBlank { name },
        stopName = name.ifBlank { id },
        latitude = latitude,
        longitude = longitude,
        sequence = sequence,
        scheduledTime = scheduledTime,
    )
}

private fun RoutePointDto.toDomainOrNull(): RoutePoint? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    return RoutePoint(latitude = lat, longitude = lon)
}
