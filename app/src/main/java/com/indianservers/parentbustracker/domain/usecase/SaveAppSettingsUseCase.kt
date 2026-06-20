package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.repository.SettingsRepository

class SaveAppSettingsUseCase(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(
        apiBaseUrl: String,
        selectedBusId: String,
        selectedStopId: String = "",
        alertsEnabled: Boolean = true,
        notificationsEnabled: Boolean = false,
    ) {
        settingsRepository.saveSettings(
            apiBaseUrl = apiBaseUrl.trim(),
            selectedBusId = selectedBusId.trim(),
            selectedStopId = selectedStopId.trim(),
            alertsEnabled = alertsEnabled,
            notificationsEnabled = notificationsEnabled,
        )
    }
}
