package com.campusstays.app.ui.screens

import android.annotation.SuppressLint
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
import androidx.core.net.toUri

@Composable
fun DetailsScreen(vm: AppViewModel, id: Long, onBack: () -> Unit) {
    val flow = remember(id) { vm.accommodation(id) }
    val item by flow.collectAsStateWithLifecycle(initialValue = null)
    val profile by vm.profile.collectAsStateWithLifecycle()
    val a = item ?: return Box(Modifier.fillMaxSize())

    // MODIFICATION/ADDITION: Observe customer reviews stream and state for review dialog
    val reviewsFlow = remember(a.id) { vm.reviews(a.id) }
    val reviews by reviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var showReviewDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var photoIndex by remember { mutableIntStateOf(1) }
    val photoLabels = listOf(
        "Front Exterior & Entrance",
        "Student Room & Study Desk",
        "Private / Shared Bathroom",
        "Kitchen & Cooking Area",
        "Compound & Security Gate",
        "Study Lounge & Common Room",
        "Balcony & View",
        "Laundry Area"
    )

    val matchScore = vm.calculateMatchScore(a, profile)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {

            // Section 1: Header Image Box with Interactive Photo Carousel & Share/Delete/Heart Actions
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                HouseImage(
                    color = a.imageColor + (photoIndex * 100000L),
                    imageRes = a.imageRes,
                    type = a.type,
                    sceneIndex = photoIndex,
                    modifier = Modifier.fillMaxSize().clickable {
                        photoIndex = if (photoIndex < a.photoCount) photoIndex + 1 else 1
                    },
                    houseScale = 0.7f
                )

                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack)
                    Spacer(Modifier.weight(1f))

                    RoundIcon(Icons.Outlined.Share, "Share") {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, a.name)
                            putExtra(Intent.EXTRA_TEXT, "Check out ${a.name} near ${a.campus}! Price: ${formatCedi(a.pricePerYear)}/yr. Location: ${a.location}, ${a.walkMinutes} min walk.")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Listing"))
                    }
                    Spacer(Modifier.width(8.dp))

                    if (vm.ownsListing(a)) {
                        RoundIcon(Icons.Outlined.Delete, "Delete listing") { confirmDelete = true }
                        Spacer(Modifier.width(8.dp))
                    }

                    HeartButton(a.isSaved, { vm.toggleSaved(a) }, size = 40.dp, onImage = true)
                }

                val currentLabel = photoLabels.getOrElse(photoIndex - 1) { "Photo $photoIndex" }
                Text(
                    "📷 $photoIndex / ${a.photoCount}: $currentLabel (Tap to view next)",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                        .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }


            // Section 2: Housing Details Body
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.titleLarge)
                        Text(a.campus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Pill(a.type, Modifier.padding(top = 4.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingBar(a.rating, reviewCount = a.reviewCount)
                    Spacer(Modifier.width(12.dp))
                    LocationLine("${a.location}, ${a.walkMinutes} min walk")
                }

                PriceLine(a.pricePerYear, big = true)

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

                val tiles = facilityTiles(a)
                if (tiles.isNotEmpty()) {
                    Text("Facilities & Amenities", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        tiles.forEach { (icon, label) -> FacilityTile(icon, label) }
                    }
                }

                Text(a.occupancy, style = MaterialTheme.typography.titleSmall)
                Text(a.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Caretaker Information Card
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
                
                // Roommate Finder (only for shared rooms like "2 in a room")
                if (a.sharedRoomSize() != null) {
                    RoommateFinderCard(vm, listing = a)
                }

                // MODIFICATION/ADDITION: Student Reviews & Feedback Section
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

                        // Header Row with Title and "Write a Review" button
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Student Reviews & Feedback",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${reviews.size} total reviews",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // "Write a Review" button opening review dialog
                            Button(
                                onClick = { showReviewDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Outlined.RateReview, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Write a Review", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Summary Rating Overview Box
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Text(
                                String.format(java.util.Locale.US, "%.1f", a.rating),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                RatingBar(a.rating)
                                Text(
                                    "Based on ${a.reviewCount} student ratings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        // Scrollable List of Customer Review Cards
                        if (reviews.isEmpty()) {
                            EmptyNote("No student reviews yet. Be the first to leave feedback for this accommodation!")
                        } else {
                            reviews.forEach { review ->
                                ReviewCard(review)
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Bottom Action Buttons
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { dial(context, a.caretakerPhone) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.Outlined.Call, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Call Caretaker")
            }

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

    // MODIFICATION/ADDITION: Display AddReviewDialog modal when user taps "Write a Review"
    if (showReviewDialog) {
        AddReviewDialog(
            defaultStudentName = profile.name,
            onDismiss = { showReviewDialog = false },
            onSubmit = { name, rating, comment ->
                vm.addReview(a.id, name, rating, comment)
            }
        )
    }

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

/**
 * MODIFICATION/ADDITION: ReviewCard Composable.
 * Renders individual student review card displaying Student Name, Star Rating, Date, and Comment.
 */
@Composable
private fun ReviewCard(review: com.campusstays.app.data.Review) {
    val formattedDate = remember(review.createdAt) {
        val sdf = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.US)
        sdf.format(java.util.Date(review.createdAt))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Tan.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initials(review.studentName),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    review.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RatingBar(review.rating)
        }
        Text(
            review.comment,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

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

@SuppressLint("UseKtx")
private fun phoneUri(scheme: String, phone: String) =
    ("$scheme:" + phone.filter { it.isDigit() || it == '+' }).toUri()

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