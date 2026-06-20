package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.domain.repository.SettingsRepository

class GetAppSettingsUseCase(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke() = settingsRepository.appSettings
}
