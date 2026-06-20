package com.indianservers.parentbustracker.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.parentbustracker.core.navigation.Routes
import com.indianservers.parentbustracker.domain.usecase.GetAppSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SplashViewModel(
    private val getAppSettingsUseCase: GetAppSettingsUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = runCatching {
                getAppSettingsUseCase().first()
            }.getOrDefault(com.indianservers.parentbustracker.domain.model.AppSettings())

            _uiState.value = SplashUiState(
                isLoading = false,
                targetRoute = if (settings.isConfigured) Routes.HOME else Routes.SETTINGS,
                message = if (settings.isConfigured) {
                    "Configuration found"
                } else {
                    "Please configure your bus"
                },
            )
        }
    }
}
