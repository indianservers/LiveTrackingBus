package com.indianservers.parentbustracker.presentation.settings

import com.indianservers.parentbustracker.core.network.NetworkConstants

data class SettingsUiState(
    val apiBaseUrl: String = NetworkConstants.DEFAULT_API_BASE_URL,
    val selectedBusId: String = "",
    val selectedStopId: String = "",
    val alertsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val validationMessage: String? = null,
    val confirmationMessage: String? = null,
    val saveSucceeded: Boolean = false,
)
