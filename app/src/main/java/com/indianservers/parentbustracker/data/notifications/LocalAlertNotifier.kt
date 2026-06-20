package com.indianservers.parentbustracker.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.indianservers.parentbustracker.R
import com.indianservers.parentbustracker.core.alerts.AlertConstants
import com.indianservers.parentbustracker.domain.alerts.AlertNotifier
import com.indianservers.parentbustracker.domain.model.SafetyAlert

class LocalAlertNotifier(
    private val context: Context,
) : AlertNotifier {
    override fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            AlertConstants.ALERT_NOTIFICATION_CHANNEL_ID,
            AlertConstants.ALERT_NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Optional selected-bus safety alerts"
        }

        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    override fun showAlert(alert: SafetyAlert) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            )
            if (permission != PackageManager.PERMISSION_GRANTED) return
        }

        val notification = NotificationCompat.Builder(
            context,
            AlertConstants.ALERT_NOTIFICATION_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_launcher_bus)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(alert.type.ordinal + 1000, notification)
    }
}
