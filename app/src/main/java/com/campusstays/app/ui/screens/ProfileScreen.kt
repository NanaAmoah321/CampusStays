package com.campusstays.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.data.UserProfile
import com.campusstays.app.notifications.NotificationHelper
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.Pill
import com.campusstays.app.ui.components.formatCedi
import com.campusstays.app.ui.components.initials
import com.campusstays.app.ui.theme.Danger
import com.campusstays.app.ui.theme.Ink

/**
 * Profile Screen Composable.
 * Manages student user details and accommodation preferences stored in Room DB:
 * - Student avatar initials, name, email & target academic year
 * - Selected university / campus dropdown menu
 * - Preferred housing type selection
 * - Annual budget limit & max walking distance preference
 * - Dark mode toggle & notification switches
 * - Edit Profile dialog for updating Room DB records
 * - "List an Accommodation" shortcut button
 * - Log out / Reset profile action
 */
@Composable
fun ProfileScreen(vm: AppViewModel, onSaved: () -> Unit, onAddListing: () -> Unit, onFindRoommates: () -> Unit, onOpenRequests: () -> Unit) {
    // Observe persistent profile and saved listings from AppViewModel
    val profile by vm.profile.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    
    // Modal dialog state handlers
    var editing by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(if (profile.role == "caretaker") "Caretaker Profile" else "Student Profile", style = MaterialTheme.typography.headlineSmall)

        // Section 1: Student Avatar & Summary Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Ink), contentAlignment = Alignment.Center) {
                Text(initials(profile.name), color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (profile.role == "student") Text("Target: ${profile.lookingFor}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { editing = true }) { Icon(Icons.Outlined.Edit, "Edit profile") }
        }

        // Section 2: Student Housing Preferences & Application Settings Card
        SettingsCard {
            if (profile.role == "student") {
            // Saved Accommodations shortcut
            SettingRow(Icons.Outlined.FavoriteBorder, "Saved places", Modifier.clickable(onClick = onSaved)) {
                Pill("${saved.size}")
            }
            DividerLine()
            
            // University / Campus Dropdown
            MenuSettingRow(Icons.Outlined.School, "My School / Campus", profile.campus, UNIVERSITIES) { c ->
                vm.updateProfile { it.copy(campus = c) }
            }
            DividerLine()
            
            // Preferred Accommodation Type Dropdown
            MenuSettingRow(Icons.Outlined.Bed, "Preferred type", profile.preferredType, listOf("Hostel", "Room", "Apartment", "Studio")) { t ->
                vm.updateProfile { it.copy(preferredType = t) }
            }
            DividerLine()
            
            // Annual Budget Limit Setting
            SettingRow(
                Icons.Outlined.AccountBalanceWallet,
                "Budget limit",
                subtitle = "${formatCedi(profile.maxBudget)} / year"
            ) {
                TextButton(onClick = { editing = true }) { Text("Change") }
            }
            DividerLine()
            
            // Maximum Walking Distance Limit Setting
            SettingRow(
                Icons.AutoMirrored.Outlined.DirectionsWalk,
                "Walking distance limit",
                subtitle = "${profile.maxWalkMinutes} minutes to campus"
            ) {
                TextButton(onClick = { editing = true }) { Text("Change") }
            }

            DividerLine()
            // New Listing Alert Notifications Toggle
            SettingRow(Icons.Outlined.Notifications, "New listing alerts") {
                Switch(
                    checked = profile.newListingAlerts,
                    onCheckedChange = { on ->
                        vm.updateProfile { it.copy(newListingAlerts = on) }
                        if (on) {
                            NotificationHelper.subscribeToListingAlerts(profile.campus)
                        } else {
                            NotificationHelper.unsubscribeFromListingAlerts(profile.campus)
                        }
                    }
                )
            }
            DividerLine()
            }
            // System Dark Mode Toggle
            SettingRow(Icons.Outlined.DarkMode, "Dark mode") {
                Switch(profile.darkMode, { on -> vm.updateProfile { it.copy(darkMode = on) } })
            }
            DividerLine()
            // Account Log Out Action
            SettingRow(
                Icons.AutoMirrored.Outlined.Logout,
                "Log Out",
                Modifier.clickable { confirmLogout = true }
            ) {
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        
        // Roommate Finder section
        if (profile.role == "student") {
            com.campusstays.app.ui.components.RoommateFinderCard(vm, onFindMatches = onFindRoommates)
            com.campusstays.app.ui.components.ConnectionsShortcut(vm, onOpenRequests)
        }

        // Section 3: Landlord / Lister Shortcut Card
        if (profile.role == "caretaker") SettingsCard {
            SettingRow(Icons.Outlined.AddCircleOutline, "Caretaker Dashboard", Modifier.clickable(onClick = onAddListing)) {
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(8.dp))
        // Section 4: Log Out Button
        OutlinedButton(
            onClick = { confirmLogout = true },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Danger.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Out", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }

    // Modal Edit Profile Dialog - Updates student parameters in Room DB
    if (editing) EditProfileDialog(profile, onDismiss = { editing = false }) { updated ->
        vm.updateProfile { updated }; editing = false
    }
    
    // Modal Log Out confirmation dialog
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Log Out?") },
            text = { Text("Are you sure you want to log out of Campus Stays? You will be signed out of your account and returned to the Sign In screen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        vm.logOut()
                    }
                ) {
                    Text("Log Out", color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Helper container composable for grouping profile setting rows into styled cards.
 */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) { Column(Modifier.padding(vertical = 4.dp), content = content) }
}

@Composable
private fun DividerLine() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)

/**
 * Reusable Setting Row Component.
 */
@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable () -> Unit,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

/**
 * Reusable Dropdown Setting Row Component.
 */
@Composable
private fun MenuSettingRow(icon: ImageVector, title: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SettingRow(icon, title, Modifier.clickable { open = true }, subtitle = value) {
            Icon(Icons.Outlined.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(open, onDismissRequest = { open = false }, offset = DpOffset(66.dp, 0.dp)) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false }) }
        }
    }
}

/**
 * Edit Profile Dialog Composable.
 * Form dialog allowing students to edit name, email, phone, budget, and walking preferences.
 */
@Composable
private fun EditProfileDialog(profile: UserProfile, onDismiss: () -> Unit, onSave: (UserProfile) -> Unit) {
    var name by remember { mutableStateOf(profile.name) }
    val email = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email ?: profile.email
    var phone by remember { mutableStateOf(profile.phone.filter { it in '0'..'9' }.take(10)) }
    var year by remember { mutableStateOf(profile.lookingFor) }
    var budget by remember { mutableStateOf(profile.maxBudget.toString()) }
    var maxWalk by remember { mutableStateOf(profile.maxWalkMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (profile.role == "caretaker") "Edit Caretaker Profile" else "Edit Student Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true)
                OutlinedTextField(email, {}, label = { Text("Account email") }, readOnly = true, singleLine = true)
                OutlinedTextField(phone, { phone = it.filter { ch -> ch in '0'..'9' }.take(10) }, label = { Text("Phone number") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    supportingText = { Text(if (profile.role == "caretaker") "Used on all your listings (10 digits)" else "Enter exactly 10 digits") },
                    isError = phone.isNotEmpty() && phone.length != 10)
                if (profile.role == "student") {
                OutlinedTextField(year, { year = it }, label = { Text("Academic year") }, singleLine = true)
                OutlinedTextField(
                    budget, { budget = it.filter(Char::isDigit) },
                    label = { Text("Max Budget (GH₵/yr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    maxWalk, { maxWalk = it.filter(Char::isDigit) },
                    label = { Text("Max Walk (mins)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phone.length == 10,
                onClick = {
                    onSave(
                        profile.copy(
                            name = name.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            lookingFor = year.trim(),
                            maxBudget = if (profile.role == "student") budget.toIntOrNull() ?: 8000 else profile.maxBudget,
                            maxWalkMinutes = if (profile.role == "student") maxWalk.toIntOrNull() ?: 15 else profile.maxWalkMinutes
                        )
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
