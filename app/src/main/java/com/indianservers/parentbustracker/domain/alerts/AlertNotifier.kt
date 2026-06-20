package com.indianservers.parentbustracker.domain.alerts

import com.indianservers.parentbustracker.domain.model.SafetyAlert

interface AlertNotifier {
    fun createChannel()
    fun showAlert(alert: SafetyAlert)
}
