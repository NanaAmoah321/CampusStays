package com.campusstays.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.campusstays.app.ui.components.CompareFloatingBar
import com.campusstays.app.ui.screens.*
import com.google.firebase.auth.FirebaseAuth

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
    var authenticating by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(FirebaseAuth.getInstance().currentUser == null) }
    val auth = FirebaseAuth.getInstance()
    var uid by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(auth.currentUser?.uid) }
    androidx.compose.runtime.DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { uid = it.currentUser?.uid }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (uid == null || authenticating) {
        OnboardingScreen(vm, onFinished = { authenticating = false })
        return
    }
    val nav = androidx.compose.runtime.key(uid) { rememberNavController() }
    var resolved by androidx.compose.runtime.remember(uid) { androidx.compose.runtime.mutableStateOf(false) }
    var role by androidx.compose.runtime.remember(uid) { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var error by androidx.compose.runtime.remember(uid) { androidx.compose.runtime.mutableStateOf("") }
    var retry by androidx.compose.runtime.remember(uid) { androidx.compose.runtime.mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(uid, retry) {
        if (uid != null) {
            resolved = false
            try { role = vm.resolveRole(); resolved = true; error = "" }
            catch (e: Exception) { error = "Could not load account role. Check your connection and retry." }
        }
    }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val compareList by vm.compareList.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = TABS.any { it.route == currentRoute }
    val showCompareBar = compareList.size in 2..3 && currentRoute != "compare"

    if (uid != null && (!resolved || role !in listOf("student", "caretaker"))) {
        val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.Center) {
            if (!resolved) {
                if (error.isEmpty()) CircularProgressIndicator()
                else { Text(error); Button(onClick = { retry++ }) { Text("Retry") } }
            } else {
                Text("How will you use CampusStays?", style = MaterialTheme.typography.headlineSmall)
                Text("Choose your account type.")
                Button(onClick = { scope.launch { try { role = vm.chooseRole("student") } catch (e: Exception) { error = "Could not save role. Please retry." } } }) { Text("I'm a Student") }
                Button(onClick = { scope.launch { try { role = vm.chooseRole("caretaker") } catch (e: Exception) { error = "Could not save role. Please retry." } } }) { Text("I'm a Caretaker") }
                if (error.isNotEmpty()) Text(error)
            }
            TextButton(onClick = { vm.logOut() }) { Text("Sign out") }
        }
        return
    }
    val isFirebaseAuthenticated = uid != null
    val startDest = if (!isFirebaseAuthenticated) "onboarding" else if (role == "caretaker") "caretaker" else "home"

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
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, tab.label) },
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
                ProfileScreen(vm, onSaved = { nav.switchTab("saved") }, onAddListing = { nav.navigate("caretaker") })
            }
            
            // Accommodation Listing Details Route
            composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                DetailsScreen(vm, entry.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            
            // Add New Accommodation Listing Route
            composable("caretaker") { if (role == "caretaker") CaretakerDashboardScreen(vm, onBack = { nav.navigate("profile") }, onAdd = { nav.navigate("add") }, onOpen = { nav.navigate("details/$it") }) }
            composable("add") { if (role == "caretaker") AddListingScreen(vm, onDone = { nav.popBackStack() }) }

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
