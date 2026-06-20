package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.repository.BusLocationRepository

class GetLatestBusLocationUseCase(
    private val busLocationRepository: BusLocationRepository,
) {
    suspend operator fun invoke(apiBaseUrl: String, busId: String) =
        busLocationRepository.getLatestBusLocation(
            apiBaseUrl = apiBaseUrl.trim(),
            busId = busId.trim(),
        )
}
