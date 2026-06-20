package com.indianservers.parentbustracker.domain.model

data class AppSettings(
    val apiBaseUrl: String = "",
    val selectedBusId: String = "",
    val selectedStopId: String = "",
    val alertsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
) {
    val isConfigured: Boolean
        get() = apiBaseUrl.isNotBlank() && selectedBusId.isNotBlank()
}
