package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.model.BusMovementState
import com.indianservers.parentbustracker.domain.model.LocationFreshness
import com.indianservers.parentbustracker.domain.model.SafetyAlert
import com.indianservers.parentbustracker.domain.model.SafetyAlertSeverity
import com.indianservers.parentbustracker.domain.model.SafetyAlertType
import com.indianservers.parentbustracker.domain.model.StopApproachInfo
import com.indianservers.parentbustracker.domain.model.StopApproachState
import com.indianservers.parentbustracker.domain.model.TrackingConnectionState
import com.indianservers.parentbustracker.domain.model.TripStatus

class BuildSafetyAlertUseCase {
    operator fun invoke(
        tripStatus: TripStatus,
        isNetworkAvailable: Boolean,
        routeConfigError: String?,
        selectedBusId: String,
        stopApproachInfo: StopApproachInfo = StopApproachInfo(),
    ): SafetyAlert? {
        if (selectedBusId.isBlank()) return null

        if (!isNetworkAvailable) {
            return SafetyAlert(
                type = SafetyAlertType.NETWORK_OFFLINE,
                title = "Network unavailable",
                message = "Connect to the internet to receive bus tracking updates.",
                severity = SafetyAlertSeverity.WARNING,
            )
        }

        if (!routeConfigError.isNullOrBlank()) {
            return SafetyAlert(
                type = SafetyAlertType.ROUTE_CONFIG_UNAVAILABLE,
                title = "Route details unavailable",
                message = routeConfigError,
                severity = SafetyAlertSeverity.INFO,
            )
        }

        if (tripStatus.movementState == BusMovementState.OFFLINE) {
            return SafetyAlert(
                type = SafetyAlertType.BUS_OFFLINE,
                title = "Bus appears offline",
                message = "The selected bus is not currently reporting an active location.",
                severity = SafetyAlertSeverity.CRITICAL,
            )
        }

        if (tripStatus.freshness == LocationFreshness.STALE) {
            return SafetyAlert(
                type = SafetyAlertType.LOCATION_STALE,
                title = "Bus location is stale",
                message = "${tripStatus.lastUpdatedText}. The bus marker may be outdated.",
                severity = SafetyAlertSeverity.WARNING,
            )
        }

        if (stopApproachInfo.state == StopApproachState.ARRIVED) {
            return SafetyAlert(
                type = SafetyAlertType.NEAR_SELECTED_STOP,
                title = "Bus arrived at pickup stop",
                message = "${stopApproachInfo.selectedStopName ?: "Selected stop"} is very close to the bus marker.",
                severity = SafetyAlertSeverity.CRITICAL,
            )
        }

        if (stopApproachInfo.state == StopApproachState.NEAR_STOP) {
            return SafetyAlert(
                type = SafetyAlertType.NEAR_SELECTED_STOP,
                title = "Bus is near pickup stop",
                message = listOf(
                    stopApproachInfo.statusText,
                    stopApproachInfo.distanceText,
                    stopApproachInfo.etaText,
                ).joinToString(separator = ". "),
                severity = SafetyAlertSeverity.WARNING,
            )
        }

        if (tripStatus.connectionState == TrackingConnectionState.DISCONNECTED) {
            return SafetyAlert(
                type = SafetyAlertType.TRACKING_DISCONNECTED,
                title = "Tracking disconnected",
                message = "Live updates are paused for the selected bus.",
                severity = SafetyAlertSeverity.INFO,
            )
        }

        return null
    }
}
