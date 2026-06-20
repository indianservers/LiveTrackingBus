package com.indianservers.parentbustracker.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.parentbustracker.core.network.NetworkConstants
import com.indianservers.parentbustracker.domain.repository.SettingsRepository
import com.indianservers.parentbustracker.domain.usecase.GetAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.SaveAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.ValidateSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val getAppSettingsUseCase: GetAppSettingsUseCase,
    private val saveAppSettingsUseCase: SaveAppSettingsUseCase,
    private val validateSettingsUseCase: ValidateSettingsUseCase,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = getAppSettingsUseCase().first()
            _uiState.value = SettingsUiState(
                apiBaseUrl = settings.apiBaseUrl.ifBlank { NetworkConstants.DEFAULT_API_BASE_URL },
                selectedBusId = settings.selectedBusId,
                selectedStopId = settings.selectedStopId,
                alertsEnabled = settings.alertsEnabled,
                notificationsEnabled = settings.notificationsEnabled,
            )
        }
    }

    fun onApiBaseUrlChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            apiBaseUrl = value,
            validationMessage = null,
            confirmationMessage = null,
            saveSucceeded = false,
        )
    }

    fun onSelectedBusIdChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            selectedBusId = value,
            validationMessage = null,
            confirmationMessage = null,
            saveSucceeded = false,
        )
    }

    fun onSelectedStopIdChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            selectedStopId = value,
            validationMessage = null,
            confirmationMessage = null,
            saveSucceeded = false,
        )
    }

    fun onAlertsEnabledChanged(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            alertsEnabled = value,
            notificationsEnabled = if (value) _uiState.value.notificationsEnabled else false,
            validationMessage = null,
            confirmationMessage = null,
            saveSucceeded = false,
        )
    }

    fun onNotificationsEnabledChanged(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            notificationsEnabled = value,
            alertsEnabled = if (value) true else _uiState.value.alertsEnabled,
            validationMessage = null,
            confirmationMessage = null,
            saveSucceeded = false,
        )
    }

    fun save() {
        val current = _uiState.value
        val validation = validateSettingsUseCase(
            apiBaseUrl = current.apiBaseUrl,
            selectedBusId = current.selectedBusId,
        )

        if (!validation.isValid) {
            _uiState.value = current.copy(
                validationMessage = validation.message,
                confirmationMessage = null,
                saveSucceeded = false,
            )
            return
        }

        viewModelScope.launch {
            saveAppSettingsUseCase(
                apiBaseUrl = current.apiBaseUrl,
                selectedBusId = current.selectedBusId,
                selectedStopId = current.selectedStopId,
                alertsEnabled = current.alertsEnabled,
                notificationsEnabled = current.notificationsEnabled,
            )
            _uiState.value = _uiState.value.copy(
                apiBaseUrl = current.apiBaseUrl.trim(),
                selectedBusId = current.selectedBusId.trim(),
                selectedStopId = current.selectedStopId.trim(),
                alertsEnabled = current.alertsEnabled,
                notificationsEnabled = current.notificationsEnabled,
                validationMessage = null,
                confirmationMessage = "Settings saved successfully.",
                saveSucceeded = true,
            )
        }
    }

    fun resetToDefault() {
        viewModelScope.launch {
            settingsRepository.resetSettings()
            _uiState.value = SettingsUiState(
                apiBaseUrl = NetworkConstants.DEFAULT_API_BASE_URL,
                selectedBusId = "",
                selectedStopId = "",
                alertsEnabled = true,
                notificationsEnabled = false,
                confirmationMessage = "Defaults restored. Enter a bus ID to continue.",
            )
        }
    }
}
