package com.indianservers.parentbustracker.data.repository

import com.indianservers.parentbustracker.data.local.AppPreferences
import com.indianservers.parentbustracker.domain.repository.SettingsRepository

class SettingsRepositoryImpl(
    private val appPreferences: AppPreferences,
) : SettingsRepository {
    override val appSettings = appPreferences.appSettings

    override suspend fun saveSettings(
        apiBaseUrl: String,
        selectedBusId: String,
        selectedStopId: String,
        alertsEnabled: Boolean,
        notificationsEnabled: Boolean,
    ) {
        appPreferences.saveSettings(
            apiBaseUrl = apiBaseUrl,
            selectedBusId = selectedBusId,
            selectedStopId = selectedStopId,
            alertsEnabled = alertsEnabled,
            notificationsEnabled = notificationsEnabled,
        )
    }

    override suspend fun resetSettings() {
        appPreferences.resetSettings()
    }
}
