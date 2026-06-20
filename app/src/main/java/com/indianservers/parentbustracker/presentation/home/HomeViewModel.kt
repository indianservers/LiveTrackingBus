package com.indianservers.parentbustracker.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.parentbustracker.core.map.MapConstants
import com.indianservers.parentbustracker.domain.alerts.AlertNotifier
import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.usecase.BuildSafetyAlertUseCase
import com.indianservers.parentbustracker.domain.usecase.BuildTripStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.GetBusRouteConfigUseCase
import com.indianservers.parentbustracker.domain.usecase.GetAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.GetLatestBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveNetworkStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveLiveBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ShouldNotifyAlertUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

class HomeViewModel(
    private val getAppSettingsUseCase: GetAppSettingsUseCase,
    private val getLatestBusLocationUseCase: GetLatestBusLocationUseCase,
    private val observeLiveBusLocationUseCase: ObserveLiveBusLocationUseCase,
    private val buildTripStatusUseCase: BuildTripStatusUseCase,
    private val getBusRouteConfigUseCase: GetBusRouteConfigUseCase,
    private val buildSafetyAlertUseCase: BuildSafetyAlertUseCase,
    private val shouldNotifyAlertUseCase: ShouldNotifyAlertUseCase,
    private val observeNetworkStatusUseCase: ObserveNetworkStatusUseCase,
    private val alertNotifier: AlertNotifier,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var trackingJob: Job? = null
    private var routeConfigJob: Job? = null
    private val fetchMutex = Mutex()
    private var latestBusLocation: BusLocation? = null

    init {
        alertNotifier.createChannel()

        viewModelScope.launch {
            observeNetworkStatusUseCase().collect { isOnline ->
                _uiState.value = _uiState.value.copy(isNetworkAvailable = isOnline)
                updateSafetyAlert()
            }
        }

        viewModelScope.launch {
            getAppSettingsUseCase().collect { settings ->
                val currentState = _uiState.value
                val selectedBusChanged = currentState.selectedBusId != settings.selectedBusId
                if (selectedBusChanged) {
                    latestBusLocation = null
                }
                _uiState.value = currentState.copy(
                    apiBaseUrl = settings.apiBaseUrl,
                    selectedBusId = settings.selectedBusId,
                    selectedStopId = settings.selectedStopId,
                    alertsEnabled = settings.alertsEnabled,
                    notificationsEnabled = settings.notificationsEnabled,
                    isConfigured = settings.isConfigured,
                    mapLatitude = if (selectedBusChanged) {
                        MapConstants.DEFAULT_MAP_LATITUDE
                    } else {
                        currentState.mapLatitude
                    },
                    mapLongitude = if (selectedBusChanged) {
                        MapConstants.DEFAULT_MAP_LONGITUDE
                    } else {
                        currentState.mapLongitude
                    },
                    markerStatusText = if (selectedBusChanged) {
                        "Waiting for live location update"
                    } else {
                        currentState.markerStatusText
                    },
                    lastUpdatedAt = if (selectedBusChanged) null else currentState.lastUpdatedAt,
                    routeConfig = if (selectedBusChanged) {
                        com.indianservers.parentbustracker.domain.model.BusRouteConfig()
                    } else {
                        currentState.routeConfig.copy(
                            selectedStopId = settings.selectedStopId.ifBlank {
                                currentState.routeConfig.selectedStopId
                            },
                        )
                    },
                    routeConfigError = if (selectedBusChanged) null else currentState.routeConfigError,
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = settings.selectedBusId,
                        location = if (selectedBusChanged) null else latestBusLocation,
                        isTrackingActive = currentState.isTrackingActive,
                    ),
                    isLoading = false,
                    errorMessage = if (settings.selectedBusId.isBlank()) {
                        "No bus selected. Please configure bus ID in settings."
                    } else {
                        null
                    },
                    trackingStatusText = if (settings.selectedBusId.isBlank()) {
                        "Map ready. Configure a bus ID before refreshing location."
                    } else if (currentState.isTrackingActive) {
                        liveTrackingStatusText(currentState.activeTransportMode, currentState.trackingIntervalSeconds)
                    } else {
                        currentState.trackingStatusText
                    },
                )
                updateSafetyAlert()

                if (!settings.isConfigured) {
                    stopForegroundTracking()
                    routeConfigJob?.cancel()
                } else if (
                    selectedBusChanged ||
                    currentState.apiBaseUrl != settings.apiBaseUrl ||
                    currentState.selectedStopId != settings.selectedStopId
                ) {
                    loadRouteConfig(
                        apiBaseUrl = settings.apiBaseUrl,
                        busId = settings.selectedBusId,
                        selectedStopId = settings.selectedStopId,
                    )
                }
            }
        }
    }

    fun refreshLatestLocation() {
        if (_uiState.value.isRefreshingLocation) return

        viewModelScope.launch {
            fetchLatestLocation(showLoading = true)
        }
    }

    fun startForegroundTracking() {
        val currentState = _uiState.value

        if (!currentState.isConfigured) {
            _uiState.value = currentState.copy(
                errorMessage = "No bus selected. Please configure bus ID in settings.",
                isTrackingActive = false,
            )
            return
        }

        if (trackingJob?.isActive == true) return

        trackingJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isTrackingActive = true,
                errorMessage = null,
                trackingStatusText = "Connecting to live tracking...",
                tripStatus = buildTripStatusUseCase(
                    selectedBusId = currentState.selectedBusId,
                    location = latestBusLocation,
                    isTrackingActive = true,
                ),
            )

            observeLiveBusLocationUseCase(
                apiBaseUrl = currentState.apiBaseUrl,
                busId = currentState.selectedBusId,
                intervalSeconds = currentState.trackingIntervalSeconds,
            ).collect { event ->
                if (!isActive) return@collect
                handleLiveTrackingEvent(event)
            }
        }
    }

    fun stopForegroundTracking() {
        trackingJob?.cancel()
        trackingJob = null
        observeLiveBusLocationUseCase.close()
        _uiState.value = _uiState.value.copy(
            isTrackingActive = false,
            isRefreshingLocation = false,
            activeTransportMode = null,
            tripStatus = buildTripStatusUseCase(
                selectedBusId = _uiState.value.selectedBusId,
                location = latestBusLocation,
                isTrackingActive = false,
            ),
            trackingStatusText = if (_uiState.value.isConfigured) {
                "Live tracking paused."
            } else {
                "Map ready. Configure a bus ID before refreshing location."
            },
        )
    }

    override fun onCleared() {
        stopForegroundTracking()
        routeConfigJob?.cancel()
        super.onCleared()
    }

    fun refreshRouteConfig() {
        val currentState = _uiState.value
        if (!currentState.isConfigured) return
        loadRouteConfig(
            apiBaseUrl = currentState.apiBaseUrl,
            busId = currentState.selectedBusId,
            selectedStopId = currentState.selectedStopId,
        )
    }

    private fun loadRouteConfig(
        apiBaseUrl: String,
        busId: String,
        selectedStopId: String,
    ) {
        routeConfigJob?.cancel()
        routeConfigJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRouteConfigLoading = true,
                routeConfigError = null,
            )

            val result = getBusRouteConfigUseCase(
                apiBaseUrl = apiBaseUrl,
                busId = busId,
                selectedStopId = selectedStopId,
            )

            _uiState.value = result.fold(
                onSuccess = { routeConfig ->
                    _uiState.value.copy(
                        routeConfig = routeConfig,
                        isRouteConfigLoading = false,
                        routeConfigError = null,
                    )
                },
                onFailure = { throwable ->
                    _uiState.value.copy(
                        isRouteConfigLoading = false,
                        routeConfigError = throwable.message ?: "Route details are not available.",
                    )
                },
            )
            updateSafetyAlert()
        }
    }

    private suspend fun fetchLatestLocation(showLoading: Boolean) {
        if (!fetchMutex.tryLock()) return

        try {
            fetchLatestLocationLocked(showLoading)
        } finally {
            fetchMutex.unlock()
        }
    }

    private suspend fun fetchLatestLocationLocked(showLoading: Boolean) {
        val currentState = _uiState.value

        if (currentState.apiBaseUrl.isBlank() || currentState.selectedBusId.isBlank()) {
            _uiState.value = currentState.copy(
                errorMessage = "No bus selected. Please configure bus ID in settings.",
                isRefreshingLocation = false,
            )
            return
        }

        if (showLoading) {
            _uiState.value = _uiState.value.copy(
                isRefreshingLocation = true,
                errorMessage = null,
                trackingStatusText = "Fetching latest location...",
            )
        } else {
            _uiState.value = _uiState.value.copy(
                errorMessage = null,
                trackingStatusText = "Live tracking active. Updating every ${currentState.trackingIntervalSeconds} seconds.",
            )
        }

        val latestLocation = getLatestBusLocationUseCase(
            apiBaseUrl = currentState.apiBaseUrl,
            busId = currentState.selectedBusId,
        )

        _uiState.value = latestLocation.fold(
            onSuccess = { location ->
                latestBusLocation = location
                _uiState.value.copy(
                    mapLatitude = location.latitude,
                    mapLongitude = location.longitude,
                    trackingStatusText = if (_uiState.value.isTrackingActive) {
                        liveTrackingStatusText(
                            transportMode = _uiState.value.activeTransportMode,
                            intervalSeconds = _uiState.value.trackingIntervalSeconds,
                        )
                    } else {
                        "Latest location loaded."
                    },
                    markerStatusText = location.status ?: "Latest location loaded",
                    lastUpdatedAt = location.lastUpdatedAt,
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = _uiState.value.selectedBusId,
                        location = location,
                        isTrackingActive = _uiState.value.isTrackingActive,
                    ),
                    isRefreshingLocation = false,
                    errorMessage = null,
                )
            },
            onFailure = { throwable ->
                _uiState.value.copy(
                    trackingStatusText = if (_uiState.value.isTrackingActive) {
                        "Live tracking active. Retrying next scheduled update."
                    } else {
                        "Map ready. Live tracking will start in next phase."
                    },
                    isRefreshingLocation = false,
                    errorMessage = throwable.message ?: "Unable to fetch latest bus location.",
                )
            },
        )
        updateSafetyAlert()
    }

    private fun handleLiveTrackingEvent(event: LiveTrackingEvent) {
        when (event) {
            is LiveTrackingEvent.TransportChanged -> {
                _uiState.value = _uiState.value.copy(
                    activeTransportMode = event.transportMode,
                    isTrackingActive = true,
                    trackingStatusText = liveTrackingStatusText(
                        transportMode = event.transportMode,
                        intervalSeconds = _uiState.value.trackingIntervalSeconds,
                    ),
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = _uiState.value.selectedBusId,
                        location = latestBusLocation,
                        isTrackingActive = true,
                    ),
                    errorMessage = null,
                )
                updateSafetyAlert()
            }

            is LiveTrackingEvent.LocationUpdated -> {
                val location = event.location
                latestBusLocation = location
                _uiState.value = _uiState.value.copy(
                    mapLatitude = location.latitude,
                    mapLongitude = location.longitude,
                    activeTransportMode = event.transportMode,
                    isTrackingActive = true,
                    trackingStatusText = liveTrackingStatusText(
                        transportMode = event.transportMode,
                        intervalSeconds = _uiState.value.trackingIntervalSeconds,
                    ),
                    markerStatusText = location.status ?: "Latest location loaded",
                    lastUpdatedAt = location.lastUpdatedAt,
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = _uiState.value.selectedBusId,
                        location = location,
                        isTrackingActive = true,
                    ),
                    isRefreshingLocation = false,
                    errorMessage = null,
                )
                updateSafetyAlert()
            }

            is LiveTrackingEvent.Error -> {
                _uiState.value = _uiState.value.copy(
                    activeTransportMode = event.transportMode,
                    trackingStatusText = if (event.canFallback) {
                        "${event.transportMode.label} unavailable. Trying fallback transport."
                    } else {
                        liveTrackingStatusText(
                            transportMode = event.transportMode,
                            intervalSeconds = _uiState.value.trackingIntervalSeconds,
                        )
                    },
                    errorMessage = event.message,
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = _uiState.value.selectedBusId,
                        location = latestBusLocation,
                        isTrackingActive = _uiState.value.isTrackingActive,
                    ),
                )
                updateSafetyAlert()
            }

            is LiveTrackingEvent.Closed -> {
                _uiState.value = _uiState.value.copy(
                    activeTransportMode = event.transportMode,
                    trackingStatusText = if (event.canFallback) {
                        "${event.transportMode.label} closed. Trying fallback transport."
                    } else {
                        "Live tracking paused."
                    },
                    tripStatus = buildTripStatusUseCase(
                        selectedBusId = _uiState.value.selectedBusId,
                        location = latestBusLocation,
                        isTrackingActive = event.canFallback,
                    ),
                )
                updateSafetyAlert()
            }
        }
    }

    private fun updateSafetyAlert() {
        val state = _uiState.value
        val alert = if (state.alertsEnabled) {
            buildSafetyAlertUseCase(
                tripStatus = state.tripStatus,
                isNetworkAvailable = state.isNetworkAvailable,
                routeConfigError = state.routeConfigError,
                selectedBusId = state.selectedBusId,
            )
        } else {
            null
        }

        _uiState.value = state.copy(safetyAlert = alert)

        if (state.notificationsEnabled && shouldNotifyAlertUseCase(alert)) {
            alert?.let(alertNotifier::showAlert)
        }
    }

    private fun liveTrackingStatusText(
        transportMode: com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode?,
        intervalSeconds: Long,
    ): String {
        return when (transportMode) {
            com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode.SSE ->
                "Live tracking active via SSE."
            com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode.WEBSOCKET ->
                "Live tracking active via WebSocket."
            com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode.POLLING ->
                "Live tracking active via polling every $intervalSeconds seconds."
            null -> "Live tracking active."
        }
    }
}
