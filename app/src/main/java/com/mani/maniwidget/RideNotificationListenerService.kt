package com.mani.maniwidget

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class RideNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: ""
        if (!isRideApp(pkg)) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""

        val combinedText = "$title $text $bigText".lowercase()

        val isNewRide = combinedText.contains("trip") ||
                combinedText.contains("ride") ||
                combinedText.contains("booking") ||
                combinedText.contains("otp") ||
                combinedText.contains("ஏற்றுக்கொள்")

        if (isNewRide) {
            sbn.notification.contentIntent?.send()
        }
    }

    private fun isRideApp(pkg: String): Boolean {
        return pkg.contains("olacabs") ||
                pkg.contains("rapido") ||
                pkg.contains("uber") ||
                pkg.contains("redtaxi") ||
                pkg.contains("vaigaimeter")
    }
}
