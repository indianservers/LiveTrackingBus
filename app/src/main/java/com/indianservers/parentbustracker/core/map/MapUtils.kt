package com.indianservers.parentbustracker.core.map

import org.osmdroid.util.GeoPoint

object MapUtils {
    fun busGeoPoint(latitude: Double, longitude: Double): GeoPoint {
        return GeoPoint(latitude, longitude)
    }

    fun markerTitle(selectedBusId: String): String {
        val busLabel = selectedBusId.ifBlank { "Not configured" }
        return "Selected Bus: $busLabel"
    }
}
