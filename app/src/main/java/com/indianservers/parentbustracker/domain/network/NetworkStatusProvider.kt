package com.indianservers.parentbustracker.domain.network

import kotlinx.coroutines.flow.Flow

interface NetworkStatusProvider {
    fun observeIsOnline(): Flow<Boolean>
}
