package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.core.tracking.TripStatusConstants
import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.model.BusMovementState
import com.indianservers.parentbustracker.domain.model.EtaInfo
import com.indianservers.parentbustracker.domain.model.LocationFreshness
import com.indianservers.parentbustracker.domain.model.TrackingConnectionState
import com.indianservers.parentbustracker.domain.model.TripStatus
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

class BuildTripStatusUseCase(
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    operator fun invoke(
        selectedBusId: String,
        location: BusLocation?,
        isTrackingActive: Boolean,
        etaInfo: EtaInfo = EtaInfo.Unavailable,
    ): TripStatus {
        if (selectedBusId.isBlank()) {
            return TripStatus(
                connectionState = TrackingConnectionState.DISCONNECTED,
                summary = "No bus selected",
            )
        }

        if (location == null) {
            return TripStatus(
                busId = selectedBusId,
                connectionState = if (isTrackingActive) {
                    TrackingConnectionState.CONNECTING
                } else {
                    TrackingConnectionState.DISCONNECTED
                },
                summary = "Waiting for selected bus update",
            )
        }

        val updateAgeSeconds = location.lastUpdatedAt?.let { parseServerTimeMillis(it) }
            ?.let { max(0L, (nowMillis() - it) / 1_000L) }

        val freshness = when {
            updateAgeSeconds == null -> LocationFreshness.UNKNOWN
            updateAgeSeconds <= TripStatusConstants.FRESH_LOCATION_THRESHOLD_SECONDS ->
                LocationFreshness.FRESH
            else -> LocationFreshness.STALE
        }

        val movementState = movementStateFor(location)
        val lastUpdatedText = updateAgeSeconds?.let { age ->
            when {
                age < 5L -> "Updated just now"
                age < 60L -> "Updated $age seconds ago"
                age < 3_600L -> "Updated ${age / 60L} minutes ago"
                else -> "Updated ${age / 3_600L} hours ago"
            }
        } ?: "Last update time unavailable"

        return TripStatus(
            busId = selectedBusId,
            connectionState = if (isTrackingActive) {
                TrackingConnectionState.CONNECTED
            } else {
                TrackingConnectionState.DISCONNECTED
            },
            movementState = movementState,
            freshness = freshness,
            lastUpdatedAt = location.lastUpdatedAt,
            lastUpdatedText = lastUpdatedText,
            eta = etaInfo,
            summary = "${movementState.label} - ${freshness.label}",
        )
    }

    private fun movementStateFor(location: BusLocation): BusMovementState {
        val normalizedStatus = location.status.orEmpty().trim().lowercase()

        return when {
            "offline" in normalizedStatus -> BusMovementState.OFFLINE
            "idle" in normalizedStatus -> BusMovementState.IDLE
            "stop" in normalizedStatus -> BusMovementState.STOPPED
            "moving" in normalizedStatus -> BusMovementState.MOVING
            location.speedKmph != null && location.speedKmph > 3.0 -> BusMovementState.MOVING
            location.speedKmph != null && location.speedKmph <= 3.0 -> BusMovementState.STOPPED
            else -> BusMovementState.UNKNOWN
        }
    }

    private fun parseServerTimeMillis(value: String): Long? {
        return SERVER_TIME_FORMATS.firstNotNullOfOrNull { format ->
            runCatching { format.parse(value)?.time }.getOrNull()
        }
    }

    private companion object {
        val SERVER_TIME_FORMATS = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
        ).map { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
    }
}
