package com.campusstays.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import com.campusstays.app.data.AppDatabase
import com.campusstays.app.data.Repository
import com.campusstays.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class for Campus Stays.
 * Initializes the Room database repository, notification channels, and seeds initial accommodation listings on startup.
 */
class CampusStaysApp : Application() {

    /** Singleton repository instance accessible across the application scope. */
    lateinit var repository: Repository
        private set

    /** Application coroutine scope bound to I/O thread. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var hasValidatedInternet = false

    override fun onCreate() {
        super.onCreate()
        // Initialize Room Database & Repository
        repository = Repository(AppDatabase.get(this))

        // Create notification channel for listing alerts
        NotificationHelper.createNotificationChannel(this)

        // Retry queued cloud work when Android reports a validated internet connection.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val connectivity = getSystemService(ConnectivityManager::class.java)
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    if (validated && !hasValidatedInternet) {
                        hasValidatedInternet = true
                        appScope.launch {
                            runCatching { repository.retryPending() }
                            runCatching { repository.refreshSignedInAccountData() }
                        }
                    } else if (!validated) {
                        hasValidatedInternet = false
                    }
                }

                override fun onLost(network: Network) {
                    hasValidatedInternet = false
                }
            }
            runCatching { connectivity.registerDefaultNetworkCallback(callback) }
        }

        // Show a notification when another student sends a connect request.
        appScope.launch {
            runCatching {
                repository.connectCloud.watchNewIncomingRequests { request ->
                    NotificationHelper.showNotification(
                        context = this@CampusStaysApp,
                        title = "New connect request",
                        body = "Someone wants to connect with you. Open Profile → Connect requests to respond.",
                        notificationId = request.id.hashCode(),
                    )
                }
            }
        }
        
        // Pre-populate sample listings if database is empty on first launch
        appScope.launch {
            runCatching { repository.seedIfEmpty() }
            runCatching {
                repository.syncFromCloud { listing ->
                    NotificationHelper.showNotification(
                        context = this@CampusStaysApp,
                        title = "New accommodation available!",
                        body = "${listing.name} - GH\u20B5 ${listing.pricePerYear}/year - ${listing.campus}",
                        notificationId = listing.id.hashCode(),
                    )
                }
            }

            // Subscribe to notification topics if enabled
            val profile = repository.getProfile()
            if (profile != null && profile.newListingAlerts) {
                NotificationHelper.subscribeToListingAlerts(profile.campus)
            }
        }
    }
}
