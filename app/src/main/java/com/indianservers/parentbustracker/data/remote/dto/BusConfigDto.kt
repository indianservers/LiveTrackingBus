package com.indianservers.parentbustracker.data.remote.dto

data class BusConfigDto(
    val busId: String,
    val busName: String?,
    val routeName: String?,
    val vehicleNumber: String?,
    val isActive: Boolean?,
    val stops: List<SchoolStopDto>? = null,
    val pickupPoints: List<SchoolStopDto>? = null,
    val routePolyline: List<RoutePointDto>? = null,
    val selectedStopId: String? = null,
    val etaText: String? = null,
)
