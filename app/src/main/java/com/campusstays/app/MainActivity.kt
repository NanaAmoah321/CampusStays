package com.campusstays.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusstays.app.notifications.NotificationHelper
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.CampusStaysNavHost
import com.campusstays.app.ui.theme.CampusStaysTheme

/**
 * Main Activity entry point for the Campus Stays Compose UI.
 * Handles edge-to-edge system bars, dynamic dark theme toggling, push notification permissions, and Jetpack Navigation routing.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Instantiate AppViewModel with application-scoped repository factory
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory)
            val profile by vm.profile.collectAsStateWithLifecycle()
            val dark = profile.darkMode

            // Runtime permission launcher for Android 13+ Push Notifications
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted && profile.newListingAlerts) {
                    NotificationHelper.subscribeToListingAlerts(profile.campus)
                }
            }

            // Dynamically adjust status/navigation bar styles and request notification permission if enabled
            LaunchedEffect(dark, profile.newListingAlerts, profile.campus) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)

                if (profile.newListingAlerts) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            NotificationHelper.subscribeToListingAlerts(profile.campus)
                        }
                    } else {
                        NotificationHelper.subscribeToListingAlerts(profile.campus)
                    }
                } else {
                    NotificationHelper.unsubscribeFromListingAlerts(profile.campus)
                }
            }

            // Apply Material 3 theme and launch navigation graph
            CampusStaysTheme(darkTheme = dark) {
                CampusStaysNavHost(vm)
            }
        }
    }
}

