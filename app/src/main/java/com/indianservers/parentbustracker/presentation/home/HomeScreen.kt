package com.indianservers.parentbustracker.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.indianservers.parentbustracker.core.ui.theme.ParentBusTrackerTheme
import com.indianservers.parentbustracker.domain.model.EtaInfo
import com.indianservers.parentbustracker.domain.model.EtaPreview
import com.indianservers.parentbustracker.domain.model.SafetyAlertSeverity
import com.indianservers.parentbustracker.domain.model.StopApproachInfo
import com.indianservers.parentbustracker.domain.model.StopApproachState
import com.indianservers.parentbustracker.presentation.map.BusMapView

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startForegroundTracking()
                Lifecycle.Event.ON_STOP -> viewModel.stopForegroundTracking()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.startForegroundTracking()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopForegroundTracking()
        }
    }

    LaunchedEffect(uiState.isConfigured, uiState.selectedBusId) {
        if (
            uiState.isConfigured &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) {
            viewModel.startForegroundTracking()
        }
    }

    HomeContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
        onRefreshLocation = viewModel::refreshLatestLocation,
        onRefreshRouteConfig = viewModel::refreshRouteConfig,
        onStartTracking = viewModel::startForegroundTracking,
        onStopTracking = viewModel::stopForegroundTracking,
    )
}

@Composable
fun HomeContent(
    uiState: HomeUiState,
    onOpenSettings: () -> Unit,
    onRefreshLocation: () -> Unit,
    onRefreshRouteConfig: () -> Unit,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Live Bus Tracking",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Parents Bus Tracker",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        uiState.safetyAlert?.let { alert ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when (alert.severity) {
                        SafetyAlertSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer
                        SafetyAlertSeverity.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
                        SafetyAlertSeverity.INFO -> MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                shape = RoundedCornerShape(8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = alert.message,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        InfoCard(
            title = "Selected Bus",
            body = listOf(
                uiState.selectedBusId.ifBlank { "No bus selected" },
                uiState.routeConfig.vehicleNumber?.let { "Vehicle: $it" } ?: "Vehicle number unavailable",
                "Only this selected bus is being tracked",
            ).joinToString(separator = "\n"),
        )

        InfoCard(
            title = "Route Preview",
            body = routePreviewText(uiState),
        )

        InfoCard(
            title = "School Stops",
            body = schoolStopsText(uiState),
        )

        InfoCard(
            title = "Bus Trip Status",
            body = listOf(
                "Connection: ${uiState.tripStatus.connectionState.label}",
                "Bus state: ${uiState.tripStatus.movementState.label}",
                "Location: ${uiState.tripStatus.freshness.label}",
                "Pickup stop: ${uiState.stopApproachInfo.state.label}",
                uiState.tripStatus.lastUpdatedText,
            ).joinToString(separator = "\n"),
        )

        InfoCard(
            title = "Pickup Stop ETA",
            body = etaText(
                tripEta = uiState.tripStatus.eta,
                routeEta = uiState.routeConfig.etaPreview,
                stopApproachInfo = uiState.stopApproachInfo,
            ),
        )

        InfoCard(
            title = "API Base URL",
            body = uiState.apiBaseUrl.ifBlank { "Not configured" },
        )

        InfoCard(
            title = "Tracking Status",
            body = listOfNotNull(
                uiState.errorMessage ?: uiState.trackingStatusText,
                if (uiState.isTrackingActive) {
                    uiState.activeTransportMode?.let {
                        "Transport: ${it.label}"
                    } ?: "Transport: connecting"
                } else {
                    null
                },
                uiState.lastUpdatedAt?.let { "Last updated: $it" },
            ).joinToString(separator = "\n"),
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
            shape = RoundedCornerShape(8.dp),
        ) {
            BusMapView(
                selectedBusId = uiState.selectedBusId,
                latitude = uiState.mapLatitude,
                longitude = uiState.mapLongitude,
                zoom = uiState.mapZoom,
                statusText = uiState.markerStatusText,
                routePoints = uiState.routeConfig.routePolyline,
                schoolStops = uiState.routeConfig.stops,
                selectedStopId = uiState.routeConfig.selectedStopId,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenSettings,
            ) {
                Text(text = "Open Settings")
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.isConfigured && !uiState.isRefreshingLocation,
                onClick = onRefreshLocation,
            ) {
                if (uiState.isRefreshingLocation) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = if (uiState.isRefreshingLocation) "Refreshing..." else "Refresh Now")
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.isConfigured && !uiState.isRouteConfigLoading,
                onClick = onRefreshRouteConfig,
            ) {
                if (uiState.isRouteConfigLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = if (uiState.isRouteConfigLoading) "Loading Route..." else "Refresh Route Details")
            }
            if (uiState.isTrackingActive) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onStopTracking,
                ) {
                    Text(text = "Stop Tracking")
                }
            } else {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.isConfigured,
                    onClick = onStartTracking,
                ) {
                    Text(text = "Start Live Tracking")
                }
            }
        }
    }
}

private fun routePreviewText(uiState: HomeUiState): String {
    val route = uiState.routeConfig
    if (uiState.isRouteConfigLoading && route.busId.isBlank()) {
        return "Loading selected bus route details..."
    }

    uiState.routeConfigError?.let {
        return it
    }

    if (route.busId.isBlank()) {
        return "Route details are not available yet"
    }

    val selectedStop = route.selectedStop
    return listOfNotNull(
        route.routeName?.let { "Route: $it" } ?: "Route name unavailable",
        route.busName?.let { "Bus: $it" },
        route.vehicleNumber?.let { "Vehicle: $it" },
        selectedStop?.let { "Selected stop: ${it.stopName}" }
            ?: route.selectedStopId.takeIf { it.isNotBlank() }?.let { "Selected stop ID: $it" }
            ?: "No parent stop selected",
        "Route points: ${route.routePolyline.size}",
    ).joinToString(separator = "\n")
}

private fun schoolStopsText(uiState: HomeUiState): String {
    val stops = uiState.routeConfig.stops
    if (stops.isEmpty()) {
        return "No school stops available for this selected bus yet"
    }

    val visibleStopsText = stops.take(8).joinToString(separator = "\n") { stop ->
        val prefix = if (stop.stopId.equals(uiState.routeConfig.selectedStopId, ignoreCase = true)) {
            "Selected"
        } else {
            stop.sequence?.let { "#$it" } ?: "Stop"
        }
        val time = stop.scheduledTime?.let { " - $it" }.orEmpty()
        "$prefix: ${stop.stopName}$time"
    }
    val overflowText = if (stops.size > 8) "\n${stops.size - 8} more stops" else ""
    return visibleStopsText + overflowText
}

private fun etaText(
    tripEta: EtaInfo,
    routeEta: EtaPreview,
    stopApproachInfo: StopApproachInfo,
): String {
    return when {
        tripEta is EtaInfo.Available -> tripEta.text
        routeEta.isAvailable && !routeEta.etaText.isNullOrBlank() -> routeEta.etaText
        stopApproachInfo.state == StopApproachState.NOT_CONFIGURED -> "Select a pickup stop in Settings to show Approx ETA"
        stopApproachInfo.state == StopApproachState.UNAVAILABLE -> stopApproachInfo.statusText
        else -> "Approx ETA not available yet"
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenConfiguredPreview() {
    ParentBusTrackerTheme {
        HomeContent(
            uiState = HomeUiState(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
                isConfigured = true,
                isLoading = false,
                isTrackingActive = true,
                tripStatus = com.indianservers.parentbustracker.domain.model.TripStatus(
                    busId = "BUS-001",
                    connectionState = com.indianservers.parentbustracker.domain.model.TrackingConnectionState.CONNECTED,
                    movementState = com.indianservers.parentbustracker.domain.model.BusMovementState.MOVING,
                    freshness = com.indianservers.parentbustracker.domain.model.LocationFreshness.FRESH,
                    lastUpdatedText = "Updated 20 seconds ago",
                    summary = "Moving - Fresh",
                ),
            ),
            onOpenSettings = {},
            onRefreshLocation = {},
            onRefreshRouteConfig = {},
            onStartTracking = {},
            onStopTracking = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenNoBusPreview() {
    ParentBusTrackerTheme {
        HomeContent(
            uiState = HomeUiState(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "",
                isConfigured = false,
                isLoading = false,
                errorMessage = "No bus selected. Please configure bus ID in settings.",
            ),
            onOpenSettings = {},
            onRefreshLocation = {},
            onRefreshRouteConfig = {},
            onStartTracking = {},
            onStopTracking = {},
        )
    }
}
