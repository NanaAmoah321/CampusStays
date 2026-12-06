package com.campusstays.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.campusstays.app.MainActivity
import com.campusstays.app.R
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Helper object for managing system notification channels, Push Notification creation,
 * and Firebase Cloud Messaging (FCM) topic subscriptions.
 */
object NotificationHelper {

    const val CHANNEL_ID = "campus_stays_alerts"
    private const val CHANNEL_NAME = "Campus Stays Alerts"
    private const val CHANNEL_DESC = "Notifications for new accommodation listings and student updates"
    private const val TAG = "NotificationHelper"

    /**
     * Registers the high-priority notification channel required for Android 8.0 (API 26) and above.
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                enableLights(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created: $CHANNEL_ID")
        }
    }

    /**
     * Sanitizes a university/campus string into a valid FCM topic identifier.
     * FCM topics allow alphanumerics, hyphens, underscores, dots, and tildes.
     */
    fun sanitizeTopic(campus: String): String {
        val sanitized = campus.lowercase()
            .replace(Regex("[^a-z0-9_-]"), "_")
            .take(32)
            .trim('_')
        return "campus_$sanitized"
    }

    /**
     * Subscribes the current device to FCM notification topics:
     * - Global topics: "new_listings" & "new_listing"
     * - Campus-specific topic derived from [campus]
     */
    fun subscribeToListingAlerts(campus: String) {
        FirebaseMessaging.getInstance().subscribeToTopic("new_listings")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Subscribed to global topic: new_listings")
                }
            }

        FirebaseMessaging.getInstance().subscribeToTopic("new_listing")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Subscribed to global topic: new_listing")
                }
            }

        val campusTopic = sanitizeTopic(campus)
        FirebaseMessaging.getInstance().subscribeToTopic(campusTopic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Subscribed to campus topic: $campusTopic")
                }
            }
    }

    /**
     * Unsubscribes the device from FCM notification topics.
     */
    fun unsubscribeFromListingAlerts(campus: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic("new_listings")
        FirebaseMessaging.getInstance().unsubscribeFromTopic("new_listing")

        val campusTopic = sanitizeTopic(campus)
        FirebaseMessaging.getInstance().unsubscribeFromTopic(campusTopic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Unsubscribed from campus topic: $campusTopic")
                }
            }
    }

    /**
     * Displays a system notification on the device with heads-up display capability.
     *
     * Each call uses a unique [notificationId] for both the notification itself and the
     * underlying [PendingIntent] request code. This prevents the extras/content of a newer
     * notification from overwriting those of a still-visible earlier one.
     */
    fun showNotification(context: Context, title: String, body: String, notificationId: Int = System.currentTimeMillis().toInt()) {
        createNotificationChannel(context)

        // Intent to launch MainActivity when student taps notification.
        // A per-notification data URI makes the intent unique so PendingIntents never collide.
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = "campusstays://listing_alert/$notificationId".toUri()
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(context, notificationId, intent, pendingIntentFlags)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "Cannot post notification: POST_NOTIFICATIONS permission not granted.")
                return
            }
        }

        with(NotificationManagerCompat.from(context)) {
            notify(notificationId, builder.build())
        }
    }
}
