package com.indianservers.parentbustracker.data.tracking

import com.indianservers.parentbustracker.data.remote.dto.BusLocationDto
import com.indianservers.parentbustracker.domain.model.BusLocation

fun BusLocationDto.toDomain(): BusLocation {
    return BusLocation(
        busId = busId,
        latitude = latitude,
        longitude = longitude,
        speedKmph = speedKmph,
        heading = heading,
        lastUpdatedAt = lastUpdatedAt,
        status = status,
    )
}
