package com.campusstays.app.ui

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.campusstays.app.data.RoleCreationResult
import com.campusstays.app.data.RoleResolutionState
import com.campusstays.app.ui.components.CompareFloatingBar
import com.campusstays.app.ui.screens.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/** Data model representing a bottom navigation tab item. */
private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/** Navigation tabs definitions for main bottom navigation bar. */
private val TABS = listOf(
    Tab("home", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab("search?focus={focus}", "Search", Icons.Outlined.Search, Icons.Filled.Search),
    Tab("saved", "Saved", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    Tab("profile", "Profile", Icons.Outlined.Person, Icons.Filled.Person),
)

/** Extension function on NavHostController for switching bottom tabs cleanly. */
private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * Main Application Navigation Host.
 * Manages destination routes, bottom navigation bar visibility, screen transitions,
 * and onboarding flow checks.
 */
@Composable
fun CampusStaysNavHost(vm: AppViewModel) {
    var authenticating by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser == null) }
    val auth = FirebaseAuth.getInstance()
    var uid by remember { mutableStateOf(auth.currentUser?.uid) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            val authenticatedUid = it.currentUser?.uid
            uid = authenticatedUid
            // If Firebase restores/completes a session after a slow auth callback,
            // leave the onboarding screen and let role resolution choose the dashboard.
            if (authenticatedUid != null) authenticating = false
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (uid == null || authenticating) {
        OnboardingScreen(vm, onFinished = { authenticating = false })
        return
    }

    val nav = key(uid) { rememberNavController() }
    var retryCount by remember(uid) { mutableIntStateOf(0) }
    var roleState by remember(uid, retryCount) { mutableStateOf<RoleResolutionState?>(null) }
    var isResolvingRole by remember(uid, retryCount) { mutableStateOf(true) }

    LaunchedEffect(uid, retryCount) {
        if (uid != null) {
            isResolvingRole = true
            try {
                roleState = vm.resolveRole()
            } catch (e: Exception) {
                Log.e("CampusStaysAuth", "Failed to resolve authenticated account role", e)
                roleState = RoleResolutionState.TemporarilyUnavailable(e)
            } finally {
                isResolvingRole = false
            }
        }
    }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val compareList by vm.compareList.collectAsStateWithLifecycle()
    val pendingRequestCount by vm.pendingRequestCount.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = TABS.any { it.route == currentRoute }
    val showCompareBar = compareList.size in 2..3 && currentRoute != "compare"

    val currentRoleState = roleState
    if (uid != null && (isResolvingRole || currentRoleState !is RoleResolutionState.Resolved)) {
        val scope = rememberCoroutineScope()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isResolvingRole -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Resolving account details...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                currentRoleState is RoleResolutionState.TemporarilyUnavailable -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Connection Issue", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Could not retrieve your account details from the cloud. Please check your network and retry.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { retryCount++ },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Retry Connection")
                        }
                        TextButton(onClick = { vm.logOut() }) {
                            Text("Sign Out")
                        }
                    }
                }
                currentRoleState is RoleResolutionState.MissingRole -> {
                    var isSavingRole by remember { mutableStateOf(false) }
                    var roleError by remember { mutableStateOf<String?>(null) }

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("How will you use CampusStays?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Choose your account type to continue.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Button(
                            enabled = !isSavingRole,
                            onClick = {
                                scope.launch {
                                    isSavingRole = true
                                    roleError = null
                                    when (val result = vm.chooseRole("student")) {
                                        is RoleCreationResult.Success -> {
                                            roleState = RoleResolutionState.Resolved("student")
                                        }
                                        is RoleCreationResult.AlreadyExists -> {
                                            roleState = RoleResolutionState.Resolved(result.existingRole)
                                        }
                                        is RoleCreationResult.Failure -> {
                                            roleError = "Could not save role. Please check your connection and retry."
                                        }
                                    }
                                    isSavingRole = false
                                }
                            },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (isSavingRole) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                            else Text("I'm a Student")
                        }

                        Button(
                            enabled = !isSavingRole,
                            onClick = {
                                scope.launch {
                                    isSavingRole = true
                                    roleError = null
                                    when (val result = vm.chooseRole("caretaker")) {
                                        is RoleCreationResult.Success -> {
                                            roleState = RoleResolutionState.Resolved("caretaker")
                                        }
                                        is RoleCreationResult.AlreadyExists -> {
                                            roleState = RoleResolutionState.Resolved(result.existingRole)
                                        }
                                        is RoleCreationResult.Failure -> {
                                            roleError = "Could not save role. Please check your connection and retry."
                                        }
                                    }
                                    isSavingRole = false
                                }
                            },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (isSavingRole) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                            else Text("I'm a Caretaker")
                        }

                        if (roleError != null) {
                            Text(roleError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { vm.logOut() }) { Text("Sign Out") }
                    }
                }
                else -> {
                    CircularProgressIndicator()
                }
            }
        }
        return
    }

    val resolvedRole = (currentRoleState as? RoleResolutionState.Resolved)?.role ?: "student"
    val isFirebaseAuthenticated = uid != null
    val startDest = if (!isFirebaseAuthenticated) "onboarding" else if (resolvedRole == "caretaker") "caretaker" else "home"

    // Main Scaffold with Bottom Navigation Bar
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                if (showCompareBar) {
                    CompareFloatingBar(
                        count = compareList.size,
                        onClick = { nav.navigate("compare") }
                    )
                }
                if (showBar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { nav.switchTab(tab.route.substringBefore("?")) },
                                icon = {
                                    BadgedBox(badge = {
                                        if (tab.route == "profile" && pendingRequestCount > 0) Badge { Text(pendingRequestCount.toString()) }
                                    }) {
                                        Icon(if (selected) tab.selectedIcon else tab.icon, tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        // Navigation Graph Destinations
        NavHost(nav, startDestination = startDest, modifier = Modifier.padding(padding)) {
            // Onboarding Setup Route
            composable("onboarding") {
                OnboardingScreen(
                    vm = vm,
                    onFinished = {
                        nav.navigate("home") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }

            // Home Dashboard Route
            composable("home") {
                HomeScreen(
                    vm,
                    onOpen = { nav.navigate("details/$it") },
                    onSearch = { nav.switchTab("search?focus=true") },
                    onFilters = { nav.navigate("filters") },
                    onSeeAll = { vm.resetFilters(); nav.switchTab("search") },
                )
            }

            // Search & Filter Results Route
            composable(
                "search?focus={focus}",
                arguments = listOf(navArgument("focus") { type = NavType.BoolType; defaultValue = false }),
            ) { entry ->
                SearchScreen(
                    vm,
                    onOpen = { nav.navigate("details/$it") },
                    onFilters = { nav.navigate("filters") },
                    focusSearch = entry.arguments?.getBoolean("focus") ?: false,
                )
            }

            // Filter Settings Dialog Route
            composable("filters") {
                FiltersScreen(
                    vm,
                    onBack = { nav.popBackStack() },
                    onApply = {
                        if (nav.previousBackStackEntry?.destination?.route?.startsWith("search") == true) nav.popBackStack()
                        else { nav.popBackStack(); nav.switchTab("search") }
                    },
                )
            }

            // Saved Bookmarks Route
            composable("saved") { SavedScreen(vm, onOpen = { nav.navigate("details/$it") }) }

            // Student Profile Route
            composable("profile") {
                ProfileScreen(vm, onSaved = { nav.switchTab("saved") }, onAddListing = { nav.navigate("caretaker") }, onFindRoommates = { nav.navigate("roommates") }, onOpenRequests = { nav.navigate("connect_requests") })
            }

            composable("roommates") {
                RoommateMatchesScreen(vm, onBack = { nav.popBackStack() }, onOpenRequests = { nav.navigate("connect_requests") })
            }

            composable("connect_requests") {
                ConnectRequestsScreen(vm, onBack = { nav.popBackStack() })
            }

            // Accommodation Listing Details Route
            composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                DetailsScreen(vm, entry.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }

            // Add New Accommodation Listing Route
            composable("caretaker") { if (resolvedRole == "caretaker") CaretakerDashboardScreen(vm, onBack = { nav.navigate("profile") }, onAdd = { nav.navigate("add") }, onOpen = { nav.navigate("details/$it") }) }
            composable("add") { if (resolvedRole == "caretaker") AddListingScreen(vm, onDone = { nav.popBackStack() }) }

            // Accommodation Comparison Route
            composable("compare") {
                CompareScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenDetails = { id -> nav.navigate("details/$id") }
                )
            }
        }
    }
}
