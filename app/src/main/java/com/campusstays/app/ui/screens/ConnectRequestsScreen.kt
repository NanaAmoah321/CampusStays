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
import com.campusstays.app.data.Connection
import com.campusstays.app.data.RequestWithProfile
import com.campusstays.app.data.RoommateProfile
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.ConnectMessages
import com.campusstays.app.ui.components.ConnectedPill
import com.campusstays.app.ui.components.ContactReveal

/** Lists pending connect requests (with Accept/Decline) and accepted connections (with phone numbers). */
@Composable
fun ConnectRequestsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val pending by vm.pendingRequests.collectAsStateWithLifecycle()
    val connections by vm.connections.collectAsStateWithLifecycle()
    ConnectMessages(vm)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Connect Requests", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "Your phone number is only shared with students whose request you accept, and theirs with you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Waiting for you (" + pending.size + ")", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (pending.isEmpty()) {
            EmptyNote("No pending requests right now.")
        } else {
            pending.forEach { PendingRequestCard(vm, it) }
        }

        Text("Connected (" + connections.size + ")", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (connections.isEmpty()) {
            EmptyNote("When a request is accepted, the student and their phone number appear here.")
        } else {
            connections.forEach { ConnectionCard(vm, it) }
        }
    }
}

@Composable
private fun PendingRequestCard(vm: AppViewModel, item: RequestWithProfile) {
    RequestCardShell {
        StudentHeader(item.profile)
        item.profile?.let { PublicPreferences(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.respondToRequest(item.request, accept = true) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            ) { Text("Accept") }
            OutlinedButton(
                onClick = { vm.respondToRequest(item.request, accept = false) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            ) { Text("Decline") }
        }
    }
}

@Composable
private fun ConnectionCard(vm: AppViewModel, item: Connection) {
    RequestCardShell {
        StudentHeader(item.profile)
        ConnectedPill()
        ContactReveal(vm, item.otherUid)
    }
}

@Composable
private fun RequestCardShell(content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Name and campus from the public roommate profile, or a neutral fallback if they've opted out since. */
@Composable
private fun StudentHeader(profile: RoommateProfile?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(profile?.name ?: "A student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                profile?.campus ?: "Profile no longer listed in Discover Roommates",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PublicPreferences(person: RoommateProfile) {
    if (person.academicYear.isNotBlank()) Text("Academic year: " + person.academicYear)
    Text("Room preference: " + person.roomSize + " in a room")
    Text("Gender: " + person.myGender)
    Text("Study time: " + person.studyTime)
    Text("Study environment: " + person.noiseLevel)
    Text("Budget sharing: " + person.budgetSplit)
    Text("Maximum rent share: " + if (person.maxShare > 0) "GH₵ " + person.maxShare + "/year" else "Not specified")
}

@Composable
private fun EmptyNote(message: String) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(message, Modifier.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
