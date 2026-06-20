package com.indianservers.parentbustracker.domain.model

data class SafetyAlert(
    val type: SafetyAlertType,
    val title: String,
    val message: String,
    val severity: SafetyAlertSeverity,
)

enum class SafetyAlertType {
    TRACKING_DISCONNECTED,
    LOCATION_STALE,
    BUS_OFFLINE,
    ROUTE_CONFIG_UNAVAILABLE,
    NETWORK_OFFLINE,
    NEAR_SELECTED_STOP,
}

enum class SafetyAlertSeverity {
    INFO,
    WARNING,
    CRITICAL,
}
