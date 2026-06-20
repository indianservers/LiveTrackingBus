package com.indianservers.parentbustracker.domain.usecase

import com.indianservers.parentbustracker.core.alerts.AlertConstants
import com.indianservers.parentbustracker.domain.model.SafetyAlert
import com.indianservers.parentbustracker.domain.model.SafetyAlertType

class ShouldNotifyAlertUseCase(
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val lastNotificationAt = mutableMapOf<SafetyAlertType, Long>()

    operator fun invoke(alert: SafetyAlert?): Boolean {
        if (alert == null) return false

        val now = nowMillis()
        val lastShownAt = lastNotificationAt[alert.type]
        val cooldownMillis = AlertConstants.ALERT_COOLDOWN_SECONDS * 1_000L

        if (lastShownAt != null && now - lastShownAt < cooldownMillis) {
            return false
        }

        lastNotificationAt[alert.type] = now
        return true
    }
}
