package com.campusstays.app

import android.util.Log
import com.campusstays.app.notifications.NotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service for handling push notification events, token refreshes,
 * and background/foreground listing alerts.
 */
class CampusStaysMessagingService : FirebaseMessagingService() {

    /**
     * Short-lived scope used to persist a refreshed FCM token.
     * FirebaseMessagingService instances are short lived, so the scope is cancelled in
     * [onDestroy] to avoid leaking work after the service is torn down.
     */
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "From: ${remoteMessage.from}")

        // Extract title and body from notification payload or data map
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "New Listing Alert!"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "A new hostel or accommodation near your campus is now available! Tap to check details."

        Log.d(TAG, "Notification Received - Title: $title, Body: $body")

        // Construct and display heads-up notification using NotificationHelper
        NotificationHelper.showNotification(
            context = applicationContext,
            title = title,
            body = body,
        )
    }

    /**
     * Called when a new FCM registration token is issued for this device.
     *
     * The token is persisted to Firestore so the backend can target this specific device
     * (for example to send listing alerts outside the topic fan-out).
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM device token: $token")

        val app = application ?: return
        if (app !is CampusStaysApp) {
            Log.w(TAG, "Application context is not CampusStaysApp; skipping token persistence.")
            return
        }

        serviceScope.launch {
            runCatching {
                val profile = app.repository.getProfile()
                app.repository.cloudRepo.saveFcmToken(token, profile?.campus)
            }.onFailure {
                Log.e(TAG, "Failed to persist refreshed FCM token", it)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "CampusStaysMessaging"
    }
}
