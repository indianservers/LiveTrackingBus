package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.core.location.DistanceUtils
import com.indianservers.parentbustracker.core.location.StopApproachConstants
import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.model.BusRouteConfig
import com.indianservers.parentbustracker.domain.model.StopApproachInfo
import com.indianservers.parentbustracker.domain.model.StopApproachState
import kotlin.math.ceil
import kotlin.math.roundToInt

class BuildStopApproachInfoUseCase {
    operator fun invoke(
        location: BusLocation?,
        routeConfig: BusRouteConfig,
    ): StopApproachInfo {
        val selectedStopId = routeConfig.selectedStopId.trim()
        if (selectedStopId.isBlank()) {
            return StopApproachInfo(
                state = StopApproachState.NOT_CONFIGURED,
                statusText = "No pickup stop selected",
            )
        }

        val selectedStop = routeConfig.selectedStop
            ?: return StopApproachInfo(
                state = StopApproachState.UNAVAILABLE,
                selectedStopId = selectedStopId,
                statusText = "Selected pickup stop is not available in route details",
            )

        val stopLatitude = selectedStop.latitude
        val stopLongitude = selectedStop.longitude
        if (stopLatitude == null || stopLongitude == null) {
            return StopApproachInfo(
                state = StopApproachState.UNAVAILABLE,
                selectedStopId = selectedStop.stopId,
                selectedStopName = selectedStop.stopName,
                statusText = "Pickup stop coordinates are not available",
            )
        }

        if (location == null) {
            return StopApproachInfo(
                state = StopApproachState.UNAVAILABLE,
                selectedStopId = selectedStop.stopId,
                selectedStopName = selectedStop.stopName,
                statusText = "Waiting for selected bus location",
            )
        }

        val distanceMeters = DistanceUtils.distanceMeters(
            startLatitude = location.latitude,
            startLongitude = location.longitude,
            endLatitude = stopLatitude,
            endLongitude = stopLongitude,
        )
        val etaMinutes = calculateEtaMinutes(
            distanceMeters = distanceMeters,
            speedKmph = location.speedKmph,
        )
        val state = when {
            distanceMeters <= StopApproachConstants.ARRIVAL_RADIUS_METERS -> StopApproachState.ARRIVED
            distanceMeters <= StopApproachConstants.NEAR_STOP_RADIUS_METERS -> StopApproachState.NEAR_STOP
            distanceMeters <= StopApproachConstants.APPROACHING_RADIUS_METERS -> StopApproachState.APPROACHING
            else -> StopApproachState.EN_ROUTE
        }
        val distanceText = formatDistance(distanceMeters)
        val etaText = "Approx ETA: ${formatEta(etaMinutes)}"

        return StopApproachInfo(
            state = state,
            selectedStopId = selectedStop.stopId,
            selectedStopName = selectedStop.stopName,
            distanceMeters = distanceMeters,
            approxEtaMinutes = etaMinutes,
            distanceText = distanceText,
            etaText = etaText,
            statusText = when (state) {
                StopApproachState.ARRIVED -> "Bus has arrived at ${selectedStop.stopName}"
                StopApproachState.NEAR_STOP -> "Bus is near ${selectedStop.stopName}"
                StopApproachState.APPROACHING -> "Bus is approaching ${selectedStop.stopName}"
                StopApproachState.EN_ROUTE -> "Bus is en route to ${selectedStop.stopName}"
                StopApproachState.NOT_CONFIGURED,
                StopApproachState.UNAVAILABLE -> "Pickup stop status unavailable"
            },
        )
    }

    private fun calculateEtaMinutes(
        distanceMeters: Double,
        speedKmph: Double?,
    ): Int {
        if (distanceMeters <= StopApproachConstants.ARRIVAL_RADIUS_METERS) return 0

        val effectiveSpeed = speedKmph
            ?.takeIf { it >= StopApproachConstants.MIN_ETA_SPEED_KMPH }
            ?.coerceAtMost(StopApproachConstants.MAX_ETA_SPEED_KMPH)
            ?: StopApproachConstants.DEFAULT_ETA_SPEED_KMPH

        val hours = (distanceMeters / 1_000.0) / effectiveSpeed
        return ceil(hours * 60.0).roundToInt().coerceAtLeast(1)
    }

    private fun formatDistance(distanceMeters: Double): String {
        return if (distanceMeters < 1_000.0) {
            "${distanceMeters.roundToInt()} m from pickup stop"
        } else {
            val kilometers = distanceMeters / 1_000.0
            "${String.format("%.1f", kilometers)} km from pickup stop"
        }
    }

    private fun formatEta(minutes: Int): String {
        return when {
            minutes <= 0 -> "Arriving now"
            minutes == 1 -> "1 min"
            minutes < 60 -> "$minutes min"
            else -> {
                val hours = minutes / 60
                val remainingMinutes = minutes % 60
                if (remainingMinutes == 0) {
                    "${hours}h"
                } else {
                    "${hours}h ${remainingMinutes}m"
                }
            }
        }
    }
}
