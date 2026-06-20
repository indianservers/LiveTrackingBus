package com.indianservers.parentbustracker.domain.model

data class BusRouteConfig(
    val busId: String = "",
    val busName: String? = null,
    val routeName: String? = null,
    val vehicleNumber: String? = null,
    val isActive: Boolean? = null,
    val stops: List<SchoolStop> = emptyList(),
    val routePolyline: List<RoutePoint> = emptyList(),
    val selectedStopId: String = "",
    val etaPreview: EtaPreview = EtaPreview(),
) {
    val selectedStop: SchoolStop?
        get() = stops.firstOrNull { it.stopId.equals(selectedStopId, ignoreCase = true) }
}

data class SchoolStop(
    val stopId: String,
    val stopName: String,
    val latitude: Double?,
    val longitude: Double?,
    val sequence: Int?,
    val scheduledTime: String?,
)

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
)

data class EtaPreview(
    val selectedStopId: String = "",
    val etaText: String? = null,
    val isAvailable: Boolean = false,
)
