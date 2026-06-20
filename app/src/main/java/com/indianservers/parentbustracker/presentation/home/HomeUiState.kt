package com.indianservers.parentbustracker.presentation.home

import com.indianservers.parentbustracker.core.map.MapConstants
import com.indianservers.parentbustracker.core.tracking.TrackingConstants
import com.indianservers.parentbustracker.domain.model.BusRouteConfig
import com.indianservers.parentbustracker.domain.model.SafetyAlert
import com.indianservers.parentbustracker.domain.model.StopApproachInfo
import com.indianservers.parentbustracker.domain.model.TripStatus
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode

data class HomeUiState(
    val apiBaseUrl: String = "",
    val selectedBusId: String = "",
    val selectedStopId: String = "",
    val alertsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val isConfigured: Boolean = false,
    val mapLatitude: Double = MapConstants.DEFAULT_MAP_LATITUDE,
    val mapLongitude: Double = MapConstants.DEFAULT_MAP_LONGITUDE,
    val mapZoom: Double = MapConstants.DEFAULT_MAP_ZOOM,
    val trackingStatusText: String = "Map ready. Live tracking will start in next phase.",
    val markerStatusText: String = "Waiting for live location update",
    val lastUpdatedAt: String? = null,
    val tripStatus: TripStatus = TripStatus(),
    val stopApproachInfo: StopApproachInfo = StopApproachInfo(),
    val routeConfig: BusRouteConfig = BusRouteConfig(),
    val isRouteConfigLoading: Boolean = false,
    val routeConfigError: String? = null,
    val isNetworkAvailable: Boolean = true,
    val safetyAlert: SafetyAlert? = null,
    val isRefreshingLocation: Boolean = false,
    val isTrackingActive: Boolean = false,
    val trackingIntervalSeconds: Long = TrackingConstants.DEFAULT_TRACKING_INTERVAL_SECONDS,
    val activeTransportMode: TrackingTransportMode? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
