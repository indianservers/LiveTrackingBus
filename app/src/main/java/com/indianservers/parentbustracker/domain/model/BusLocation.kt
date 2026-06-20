package com.indianservers.parentbustracker.domain.model

data class BusLocation(
    val busId: String,
    val latitude: Double,
    val longitude: Double,
    val speedKmph: Double?,
    val heading: Float?,
    val lastUpdatedAt: String?,
    val status: String?,
)
