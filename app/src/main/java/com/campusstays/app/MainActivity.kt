package com.campusstays.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.CampusStaysNavHost
import com.campusstays.app.ui.theme.CampusStaysTheme

/**
 * Main Activity entry point for the Campus Stays Compose UI.
 * Handles edge-to-edge system bars, dynamic dark theme toggling, and Jetpack Navigation routing.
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

            // Dynamically adjust status and navigation bar styles when dark mode toggle changes
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // Apply Material 3 theme and launch navigation graph
            CampusStaysTheme(darkTheme = dark) {
                CampusStaysNavHost(vm)
            }
        }
    }
}

