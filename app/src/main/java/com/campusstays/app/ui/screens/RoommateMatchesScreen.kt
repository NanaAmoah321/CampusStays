package com.campusstays.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.RoommateProfile
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.ConnectActions
import com.campusstays.app.ui.components.ConnectionsShortcut

@Composable
fun RoommateMatchesScreen(vm: AppViewModel, onBack: () -> Unit, onOpenRequests: () -> Unit) {
    val matches by vm.roommateMatches.collectAsStateWithLifecycle()
    val preference by vm.roommatePreference.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Discover Roommates", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        ConnectionsShortcut(vm, onOpenRequests)
        Text("These students match your preferences and you match theirs. Only students who opted in are shown.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!preference.lookingForRoommate) {
            EmptyRoommateState("Turn on Find a Roommate in your Profile and save your preferences to discover matches.")
        } else if (matches.isEmpty()) {
            EmptyRoommateState("No mutual matches yet. Your profile is available to students whose preferences match yours. Check again as more students join.")
        } else {
            Text(matches.size.toString() + " mutual " + if (matches.size == 1) "match" else "matches",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            matches.forEach { RoommateMatchCard(it, vm) }
        }
    }
}

@Composable
private fun RoommateMatchCard(person: RoommateProfile, vm: AppViewModel) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(person.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(person.campus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                    Text("Mutual match", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (person.academicYear.isNotBlank()) Text("Academic year: " + person.academicYear)
            Text("Room preference: " + person.roomSize + " in a room")
            Text("Gender: " + person.myGender)
            Text("Study time: " + person.studyTime)
            Text("Study environment: " + person.noiseLevel)
            Text("Budget sharing: " + person.budgetSplit)
            Text("Maximum rent share: " + if (person.maxShare > 0) "GH₵ " + person.maxShare + "/year" else "Not specified")
            Text("Your preferences are mutually compatible. Agree on the specific accommodation and rent before making arrangements.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ConnectActions(vm, person.uid)
        }
    }
}

@Composable
private fun EmptyRoommateState(message: String) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(32.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
