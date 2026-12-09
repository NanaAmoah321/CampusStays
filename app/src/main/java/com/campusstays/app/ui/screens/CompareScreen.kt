package com.campusstays.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.*

/**
 * Compare Screen Composable (Matilda's Feature).
 * Renders a side-by-side comparison matrix for up to 3 selected student accommodations.
 * Compares annual prices (highlights cheapest), walking distances (highlights closest),
 * star ratings, room occupancy, facilities checklist, and caretaker contacts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenDetails: (Long) -> Unit,
) {
    val allAccommodations by vm.all.collectAsStateWithLifecycle()
    val compareIds by vm.compareList.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()

    val selectedAccommodations = remember(allAccommodations, compareIds) {
        allAccommodations.filter { it.id in compareIds }
    }

    val cheapestPrice = remember(selectedAccommodations) {
        selectedAccommodations.minOfOrNull { it.pricePerYear }
    }

    val closestWalk = remember(selectedAccommodations) {
        selectedAccommodations.minOfOrNull { it.walkMinutes }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Side-by-Side Comparison",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (selectedAccommodations.isNotEmpty()) {
                TextButton(onClick = { vm.clearCompare() }) {
                    Text("Clear All")
                }
            }
        }

        if (selectedAccommodations.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyNote("Select at least 2 accommodations using the 'Compare' checkbox to view side-by-side comparison.")
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    selectedAccommodations.forEach { a ->
                        val isCheapest = a.pricePerYear == cheapestPrice
                        val isClosest = a.walkMinutes == closestWalk
                        val matchScore = vm.calculateMatchScore(a, profile)

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(260.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Property Header Image & Remove Button
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    HouseImage(
                                        color = a.imageColor,
                                        imageRes = a.imageRes,
                    photoData = a.photoData,
                                        type = a.type,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = { vm.toggleCompare(a.id) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.5f))
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Remove from comparison",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Title & Campus
                                Column {
                                    Text(
                                        a.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        a.campus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                MatchBadge(matchScore)

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Price Comparison Row (Highlights cheapest in green)
                                Column {
                                    SectionLabel("Annual Price")
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatCedi(a.pricePerYear),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCheapest) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isCheapest) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "(Best Price)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                }

                                // Distance Comparison Row (Highlights closest walk)
                                Column {
                                    SectionLabel("Distance to Campus")
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${a.walkMinutes} min walk",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isClosest) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isClosest) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "(Closest)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                }

                                // Rating & Occupancy
                                Column {
                                    SectionLabel("Rating & Setup")
                                    RatingBar(a.rating, reviewCount = a.reviewCount)
                                    Text(a.occupancy, style = MaterialTheme.typography.bodySmall)
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Facilities Comparison List
                                SectionLabel("Facilities")
                                FacilityRow("Wi-Fi", a.hasWifi)
                                FacilityRow("Running Water", a.hasWater)
                                FacilityRow("Backup Generator", a.hasPower)
                                FacilityRow("Security", a.hasSecurity)
                                FacilityRow("Private Bathroom", a.hasOwnBathroom)
                                FacilityRow("Kitchen Area", a.hasKitchen)
                                FacilityRow("Furnished", a.isFurnished)

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Caretaker Info
                                Column {
                                    SectionLabel("Caretaker Contact")
                                    Text(a.caretakerName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(a.caretakerPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Button(
                                    onClick = { onOpenDetails(a.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("View Details")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FacilityRow(label: String, available: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            if (available) Icons.Outlined.Check else Icons.Outlined.Close,
            contentDescription = null,
            tint = if (available) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (available) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}
