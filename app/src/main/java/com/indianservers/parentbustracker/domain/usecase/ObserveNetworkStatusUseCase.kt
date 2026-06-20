package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.network.NetworkStatusProvider

class ObserveNetworkStatusUseCase(
    private val networkStatusProvider: NetworkStatusProvider,
) {
    operator fun invoke() = networkStatusProvider.observeIsOnline()
}
