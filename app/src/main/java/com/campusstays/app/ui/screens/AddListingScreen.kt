package com.campusstays.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.campusstays.app.ui.components.HouseImage
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.Facility
import com.campusstays.app.ui.components.DropdownField
import com.campusstays.app.ui.components.SectionLabel
import com.campusstays.app.ui.components.SelectChip

// Color palette options for auto-assigning placeholder vector graphics
private val PHOTO_COLORS = listOf(0xFFA67C5B, 0xFF8C6B4F, 0xFFB0806A, 0xFF5E7A94, 0xFF7D8C6A, 0xFF9C8470)

/**
 * Add Listing Screen Composable.
 * Form enabling landlords or students to publish a new accommodation listing:
 * - Accommodation name, school campus, street/area location
 * - Housing type selection & occupancy details
 * - Annual rent price & walking distance to campus
 * - Facility checkboxes (Wi-Fi, Water, Power, Security, Kitchen, etc.)
 * - Caretaker contact info derived from the authenticated profile
 * Inserts the record directly into Room DB (`accommodations` table) with `isUserAdded = true`.
 */
@Composable
fun AddListingScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val profile by vm.profile.collectAsStateWithLifecycle()

    // Local form state variables
    var photoData by remember { mutableStateOf("") }
    var loadingPhoto by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            loadingPhoto = true
            scope.launch {
                try {
                    val encoded = com.campusstays.app.ui.components.encodeListingPhoto(context, uri)
                    photoData = encoded
                } catch (e: Exception) {
                    Toast.makeText(context, "Could not load photo. Choose another image.", Toast.LENGTH_SHORT).show()
                } finally { loadingPhoto = false }
            }
        }
    }
    var name by remember { mutableStateOf("") }
    var campus by remember { mutableStateOf(profile.campus) }
    var type by remember { mutableStateOf("Hostel") }
    var location by remember { mutableStateOf("") }
    var walk by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var occupancy by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val caretaker = profile.name
    val phone = profile.phone.filter { it in '0'..'9' }
    var facilities by remember { mutableStateOf(setOf<Facility>()) }
    var power by remember { mutableStateOf(false) }

    // Validation check ensuring mandatory fields are filled
    val valid = !loadingPhoto && com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null && (price.toIntOrNull() ?: 0) > 0 && name.isNotBlank() && location.isNotBlank() && walk.toIntOrNull() != null &&
        price.toIntOrNull() != null && caretaker.isNotBlank() && phone.length == 10

    Column(Modifier.fillMaxSize()) {
        // Section 1: Navigation Header
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text("List an Accommodation", style = MaterialTheme.typography.titleLarge)
        }

        // Section 2: Form Input Body
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Listing photo")
            if (photoData.isNotBlank()) {
                HouseImage(0xFFA67C5B, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)), photoData = photoData)
                TextButton(onClick = { photoData = "" }) { Text("Remove photo") }
            }
            OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !loadingPhoto, modifier = Modifier.fillMaxWidth()) {
                Text(if (loadingPhoto) "Preparing photo..." else if (photoData.isBlank()) "Add accommodation photo" else "Replace photo")
            }
            // Accommodation Name
            Field(name, { name = it }, "Accommodation Name (e.g. Akuafo Heights Hostel)")

            // Target University / School Campus Selector
            SectionLabel("School / Campus")
            DropdownField(
                value = campus,
                options = UNIVERSITIES,
                label = { it },
                onSelect = { campus = it },
                modifier = Modifier.fillMaxWidth()
            )

            // Housing Type Selector Chips
            SectionLabel("Type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Hostel", "Room", "Apartment", "Studio").forEach { t -> SelectChip(t, type == t) { type = t } }
            }

            // Location, Distance, and Price Inputs
            Field(location, { location = it }, "Street / Area (e.g. Ayeduase Gate)")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(walk, { walk = it.filter(Char::isDigit) }, "Walk to Campus (mins)", Modifier.weight(1f), KeyboardType.Number)
                Field(price, { price = it.filter(Char::isDigit) }, "Price / Year (GH₵)", Modifier.weight(1.3f), KeyboardType.Number)
            }
            Field(occupancy, { occupancy = it }, "Room Setup (e.g. 2 in a room, Single room)")
            Field(description, { description = it }, "Detailed Description", singleLine = false)

            // Facility Checkboxes
            SectionLabel("Facilities & Amenities")
            (Facility.entries.map { it.label to (it in facilities) } + ("Backup power" to power)).chunked(2).forEach { pair ->
                Row {
                    pair.forEach { (label, checked) ->
                        Row(
                            Modifier.weight(1f).clickable {
                                if (label == "Backup power") power = !power
                                else {
                                    val f = Facility.entries.first { it.label == label }
                                    facilities = if (checked) facilities - f else facilities + f
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Caretaker Contact Section with Profile Auto-fill Shortcut
            SectionLabel("Caretaker / Contact Details")
            OutlinedTextField(caretaker, {}, label = { Text("Caretaker / Owner Name") }, readOnly = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, {}, label = { Text("Profile phone number") }, readOnly = true, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Update your phone number in Profile. It is used on all your listings.") },
                isError = phone.length != 10)
            Spacer(Modifier.height(8.dp))
        }

        // Section 3: Submit Action Button - Inserts listing into Room DB
        Button(
            enabled = valid,
            onClick = {
                vm.addListing(
                    Accommodation(
                        name = name.trim(), campus = campus, type = type, location = location.trim(),
                        walkMinutes = walk.toInt(), pricePerYear = price.toInt(),
                        occupancy = occupancy.trim().ifEmpty { if (type == "Room") "Single room" else type },
                        description = description.trim().ifEmpty { "No detailed description provided." },
                        rating = 0.0, reviewCount = 0,
                        hasWifi = Facility.WIFI in facilities, hasWater = Facility.WATER in facilities,
                        hasPower = power, hasSecurity = Facility.SECURITY in facilities,
                        hasOwnBathroom = Facility.BATHROOM in facilities, hasKitchen = Facility.KITCHEN in facilities,
                        isFurnished = Facility.FURNISHED in facilities,
                        caretakerName = caretaker.trim(), caretakerPhone = phone.trim(),
                        isUserAdded = true, imageColor = PHOTO_COLORS.random(), photoCount = 1, photoData = photoData,
                    )
                )
                Toast.makeText(context, "Listing saved; cloud sync may be pending.", Toast.LENGTH_SHORT).show()
                onDone()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(52.dp),
        ) { Text("Save Accommodation Listing") }
    }
}

/**
 * Reusable Outlined Input Field helper.
 */
@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value, onChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier,
    )
}
