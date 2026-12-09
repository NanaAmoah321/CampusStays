package com.campusstays.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import android.widget.Toast
import com.campusstays.app.ui.components.encodeListingPhoto
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.campusstays.app.ui.components.HouseImage
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.ui.AppViewModel

@Composable
fun CaretakerDashboardScreen(vm: AppViewModel, onBack: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val all by vm.all.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val signedIn = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null
    val mine = all.filter { vm.ownsListing(it) && it.syncState != 3 }
    var filter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<Accommodation?>(null) }
    var deleting by remember { mutableStateOf<Accommodation?>(null) }
    val shown = mine.filter { filter == "All" || (filter == "Available" && it.isAvailable) || (filter == "Booked" && !it.isAvailable) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Caretaker Dashboard", style = MaterialTheme.typography.headlineSmall)
            Text("Manage your accommodation listings", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardStat("Active", mine.count { it.isAvailable }.toString(), Modifier.weight(1f))
                DashboardStat("Booked", mine.count { !it.isAvailable }.toString(), Modifier.weight(1f))
                val rated = mine.filter { it.reviewCount > 0 }
                DashboardStat("Avg rating", if (rated.isEmpty()) "—" else String.format("%.1f", rated.map { it.rating }.average()), Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = onAdd, enabled = signedIn, modifier = Modifier.fillMaxWidth()) { Text("+ Add accommodation") }
            if (!signedIn) Text("Sign in to manage or publish listings.")
            Text("My listings", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Available", "Booked").forEach { value ->
                    FilterChip(selected = filter == value, onClick = { filter = value }, label = { Text(value) })
                }
            }
        }
        if (shown.isEmpty()) item { Text("No listings here yet.") }
        items(shown, key = { it.id }) { a ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HouseImage(a.imageColor, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)), imageRes = a.imageRes, type = a.type, photoData = a.photoData)
                    Text(a.name, style = MaterialTheme.typography.titleMedium)
                    Text(a.campus)
                    Text("GH₵ ${a.pricePerYear} / year")
                    Text(if (a.syncState == 1) "Cloud sync pending" else if (a.isAvailable) "Available" else "Booked")
                    Row {
                        TextButton(onClick = { onOpen(a.id) }) { Text("View") }
                        TextButton(onClick = { editing = a }) { Text(if (a.photoData.isBlank()) "Edit / add photo" else "Edit") }
                        TextButton(onClick = { deleting = a }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    OutlinedButton(onClick = { vm.updateListing(a, a.pricePerYear, a.description, a.caretakerPhone, !a.isAvailable) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (a.isAvailable) "Mark as booked" else "Mark as available")
                    }
                }
            }
        }
    }
    editing?.let { a ->
        var price by remember(a.id) { mutableStateOf(a.pricePerYear.toString()) }
        var description by remember(a.id) { mutableStateOf(a.description) }
        val phone = profile.phone.filter { it in '0'..'9' }
        var photoData by remember(a.id) { mutableStateOf(a.photoData) }
        var loadingPhoto by remember(a.id) { mutableStateOf(false) }
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                loadingPhoto = true
                scope.launch {
                    try {
                        photoData = encodeListingPhoto(context, uri)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Could not load photo. Choose another image.", Toast.LENGTH_SHORT).show()
                    } finally { loadingPhoto = false }
                }
            }
        }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Edit listing") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HouseImage(a.imageColor, Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)), imageRes = a.imageRes, type = a.type, photoData = photoData)
                OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !loadingPhoto, modifier = Modifier.fillMaxWidth()) {
                    Text(if (loadingPhoto) "Preparing photo..." else if (photoData.isBlank()) "Add accommodation photo" else "Replace photo")
                }
                if (photoData.isNotBlank()) TextButton(onClick = { photoData = "" }, enabled = !loadingPhoto) { Text("Remove photo") }
                OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Annual rent (GH₵)") })
                OutlinedTextField(description, { description = it }, label = { Text("Description") })
                OutlinedTextField(profile.name, {}, label = { Text("Caretaker name") }, readOnly = true)
                OutlinedTextField(phone, {}, label = { Text("Profile contact phone") }, readOnly = true,
                    supportingText = { Text("Change this number in your profile.") })
            }
        }, confirmButton = {
            TextButton(enabled = !loadingPhoto && (price.toIntOrNull() ?: 0) > 0 && phone.length == 10, onClick = {
                vm.updateListing(a, price.toInt(), description.trim(), phone.trim(), a.isAvailable, photoData)
                editing = null
            }) { Text("Save") }
        }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } })
    }
    deleting?.let { a ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete listing?") },
            text = { Text("Remove ${a.name} from CampusStays?") },
            confirmButton = { TextButton(onClick = { vm.deleteListing(a.id); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}

@Composable
private fun DashboardStat(label: String, value: String, modifier: Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
