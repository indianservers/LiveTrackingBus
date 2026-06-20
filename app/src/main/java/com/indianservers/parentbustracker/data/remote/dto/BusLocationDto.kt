package com.indianservers.parentbustracker.data.remote.dto

data class BusLocationDto(
    val busId: String,
    val latitude: Double,
    val longitude: Double,
    val speedKmph: Double?,
    val heading: Float?,
    val lastUpdatedAt: String?,
    val status: String?,
)
