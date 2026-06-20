package com.indianservers.parentbustracker.data.remote.dto

data class SchoolStopDto(
    val stopId: String?,
    val stopName: String?,
    val latitude: Double?,
    val longitude: Double?,
    val sequence: Int?,
    val scheduledTime: String?,
)
