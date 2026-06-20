package com.indianservers.parentbustracker.presentation.map

import com.indianservers.parentbustracker.core.map.MapConstants

data class BusMapUiState(
    val selectedBusId: String = "",
    val latitude: Double = MapConstants.DEFAULT_MAP_LATITUDE,
    val longitude: Double = MapConstants.DEFAULT_MAP_LONGITUDE,
    val zoom: Double = MapConstants.DEFAULT_MAP_ZOOM,
    val statusText: String = "Waiting for live location update",
)
