package com.indianservers.parentbustracker.core.location

import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceUtilsTest {
    @Test
    fun `same coordinates return zero meters`() {
        val distance = DistanceUtils.distanceMeters(
            startLatitude = 16.5062,
            startLongitude = 80.6480,
            endLatitude = 16.5062,
            endLongitude = 80.6480,
        )

        assertEquals(0.0, distance, 0.01)
    }

    @Test
    fun `nearby Vijayawada points return expected distance range`() {
        val distance = DistanceUtils.distanceMeters(
            startLatitude = 16.5062,
            startLongitude = 80.6480,
            endLatitude = 16.5072,
            endLongitude = 80.6480,
        )

        assertEquals(111.0, distance, 2.0)
    }
}
