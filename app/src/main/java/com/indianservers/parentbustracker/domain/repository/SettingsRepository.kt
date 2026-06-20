package com.indianservers.parentbustracker.domain.repository

import com.indianservers.parentbustracker.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val appSettings: Flow<AppSettings>

    suspend fun saveSettings(
        apiBaseUrl: String,
        selectedBusId: String,
        selectedStopId: String = "",
        alertsEnabled: Boolean = true,
        notificationsEnabled: Boolean = false,
    )

    suspend fun resetSettings()
}
