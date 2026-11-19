package com.campusstays.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.*
import com.campusstays.app.ui.theme.Ink
import com.campusstays.app.ui.theme.Tan

/**
 * Details Screen Composable.
 * Displays comprehensive details for a single selected accommodation listing:
 * - Interactive photo carousel
 * - System share intent (ACTION_SEND)
 * - Heart bookmark toggle
 * - Profile match score breakdown card (e.g., 96% Match)
 * - Facility & amenity tiles
 * - Caretaker contact card
 * - Direct phone dialing (ACTION_DIAL) and SMS prefilled messaging (ACTION_SENDTO)
 */
@Composable
fun DetailsScreen(vm: AppViewModel, id: Long, onBack: () -> Unit) {
    // Observe single accommodation item Flow from Room DB by ID
    val flow = remember(id) { vm.accommodation(id) }
    val item by flow.collectAsStateWithLifecycle(initialValue = null)
    val profile by vm.profile.collectAsStateWithLifecycle()
    val a = item ?: return Box(Modifier.fillMaxSize())

    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var photoIndex by remember { mutableIntStateOf(1) }

    // Calculate match score percentage against active student profile
    val matchScore = vm.calculateMatchScore(a, profile)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            
            // Section 1: Header Image Box with Interactive Photo Carousel & Share/Delete/Heart Actions
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                HouseImage(
                    color = a.imageColor + (photoIndex * 100000L),
                    modifier = Modifier.fillMaxSize().clickable {
                        photoIndex = if (photoIndex < a.photoCount) photoIndex + 1 else 1
                    },
                    houseScale = 0.7f
                )
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack)
                    Spacer(Modifier.weight(1f))
                    
                    // Share listing action using Android System Intent.ACTION_SEND
                    RoundIcon(Icons.Outlined.Share, "Share") {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, a.name)
                            putExtra(Intent.EXTRA_TEXT, "Check out ${a.name} near ${a.campus}! Price: ${formatCedi(a.pricePerYear)}/yr. Location: ${a.location}, ${a.walkMinutes} min walk.")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Listing"))
                    }
                    Spacer(Modifier.width(8.dp))
                    
                    // Delete listing icon if user added this property
                    if (a.isUserAdded) {
                        RoundIcon(Icons.Outlined.Delete, "Delete listing") { confirmDelete = true }
                        Spacer(Modifier.width(8.dp))
                    }
                    
                    // Bookmark heart button
                    HeartButton(a.isSaved, { vm.toggleSaved(a) }, size = 40.dp, onImage = true)
                }
                
                // Photo pagination counter overlay
                Text(
                    "$photoIndex / ${a.photoCount} (Tap to change)",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                        .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Section 2: Housing Details Body
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                
                // Title, University Tag & Type Pill
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.titleLarge)
                        Text(a.campus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Pill(a.type, Modifier.padding(top = 4.dp))
                }

                // Average Rating Stars & Location Line
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingBar(a.rating, reviewCount = a.reviewCount)
                    Spacer(Modifier.width(12.dp))
                    LocationLine("${a.location}, ${a.walkMinutes} min walk")
                }

                // Annual Price Tag
                PriceLine(a.pricePerYear, big = true)

                // Recommendation Match Breakdown Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MatchBadge(matchScore)
                            Spacer(Modifier.width(8.dp))
                            Text("Match for ${profile.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Fits your target campus (${a.campus}), budget limit (${formatCedi(profile.maxBudget)}) and walking distance (${profile.maxWalkMinutes} mins).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Facility & Amenity Tiles Carousel
                val tiles = facilityTiles(a)
                if (tiles.isNotEmpty()) {
                    Text("Facilities & Amenities", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        tiles.forEach { (icon, label) -> FacilityTile(icon, label) }
                    }
                }

                // Occupancy & Description
                Text(a.occupancy, style = MaterialTheme.typography.titleSmall)
                Text(a.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Caretaker / Contact Information Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(Tan.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) { Text(initials(a.caretakerName), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(a.caretakerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Property Caretaker · ${a.caretakerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Section 3: Bottom Contact Action Buttons (Call Caretaker & Message Caretaker)
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Call caretaker using Android Intent.ACTION_DIAL
            Button(
                onClick = { dial(context, a.caretakerPhone) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.Outlined.Call, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Call Caretaker")
            }
            
            // Message caretaker via SMS (ACTION_SENDTO) prefilled with student details
            Button(
                onClick = {
                    val body = "Hi ${a.caretakerName}, my name is ${profile.name} (${profile.email}). I am looking for accommodation for the ${profile.lookingFor} at ${profile.campus}. I am interested in ${a.name}. Is a space currently available?"
                    message(context, a.caretakerPhone, body)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Tan, contentColor = Ink),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Message")
            }
        }
    }

    // Confirmation dialog for deleting user-added listings
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this listing?") },
            text = { Text("${a.name} will be removed from the database.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteListing(a.id); onBack() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

// Helper function to extract facility icon and label pairs for an accommodation
private fun facilityTiles(a: Accommodation): List<Pair<ImageVector, String>> = buildList {
    if (a.hasWifi) add(Icons.Outlined.Wifi to "Wi-Fi")
    if (a.hasWater) add(Icons.Outlined.WaterDrop to "Water")
    if (a.hasPower) add(Icons.Outlined.Bolt to "Power")
    if (a.hasSecurity) add(Icons.Outlined.Shield to "Security")
    if (a.hasOwnBathroom) add(Icons.Outlined.Bathtub to "Bathroom")
    if (a.hasKitchen) add(Icons.Outlined.Kitchen to "Kitchen")
    if (a.isFurnished) add(Icons.Outlined.Chair to "Furnished")
}

@Composable
private fun FacilityTile(icon: ImageVector, label: String) {
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Ink) }
}

// Helper methods to execute Android implicit intents for phone calls and SMS messages
private fun phoneUri(scheme: String, phone: String) =
    Uri.parse("$scheme:" + phone.filter { it.isDigit() || it == '+' })

private fun dial(context: Context, phone: String) {
    launch(context, Intent(Intent.ACTION_DIAL, phoneUri("tel", phone)))
}

private fun message(context: Context, phone: String, body: String) {
    launch(context, Intent(Intent.ACTION_SENDTO, phoneUri("smsto", phone)).putExtra("sms_body", body))
}

private fun launch(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app available for this on your device", Toast.LENGTH_SHORT).show()
    }
}
