package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.repository.BusRouteRepository

class GetBusRouteConfigUseCase(
    private val busRouteRepository: BusRouteRepository,
) {
    suspend operator fun invoke(
        apiBaseUrl: String,
        busId: String,
        selectedStopId: String,
    ) = busRouteRepository.getBusRouteConfig(
        apiBaseUrl = apiBaseUrl.trim(),
        busId = busId.trim(),
        selectedStopId = selectedStopId.trim(),
    )
}
