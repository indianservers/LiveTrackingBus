package com.indianservers.parentbustracker.core.location

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object DistanceUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(
        startLatitude: Double,
        startLongitude: Double,
        endLatitude: Double,
        endLongitude: Double,
    ): Double {
        val startLatRadians = Math.toRadians(startLatitude)
        val endLatRadians = Math.toRadians(endLatitude)
        val deltaLatRadians = Math.toRadians(endLatitude - startLatitude)
        val deltaLonRadians = Math.toRadians(endLongitude - startLongitude)

        val haversine = sin(deltaLatRadians / 2.0).pow(2.0) +
            cos(startLatRadians) * cos(endLatRadians) *
            sin(deltaLonRadians / 2.0).pow(2.0)

        val centralAngle = 2.0 * atan2(sqrt(haversine), sqrt(1.0 - haversine))
        return EARTH_RADIUS_METERS * centralAngle
    }
}
