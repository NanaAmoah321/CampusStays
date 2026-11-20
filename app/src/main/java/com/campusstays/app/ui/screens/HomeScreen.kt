package com.campusstays.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.*

/**
 * Filter categories for housing types shown as horizontal selection chips.
 * Maps human-readable UI labels ("Hostels", "Rooms", etc.) to raw data entity strings.
 */
val CATEGORIES = listOf("All" to null, "Hostels" to "Hostel", "Rooms" to "Room", "Apartments" to "Apartment", "Studios" to "Studio")

/**
 * Home Screen Composable.
 * Primary dashboard displaying university campus selection, search bar, housing category chips,
 * personalized recommendations based on profile match score, featured accommodations carousel, and nearby listings list.
 */
@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpen: (Long) -> Unit,
    onSearch: () -> Unit,
    onFilters: () -> Unit,
    onSeeAll: () -> Unit,
) {
    // Collect reactive StateFlows from AppViewModel with lifecycle safety
    val all by vm.all.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val recommendedList by vm.recommended.collectAsStateWithLifecycle()
    val compareList by vm.compareList.collectAsStateWithLifecycle()
    
    // Remember current selected category chip state across recompositions
    var category by rememberSaveable { mutableStateOf("All") }
    val context = LocalContext.current

    // Calculate housing type filter from selected category chip
    val selectedType = CATEGORIES.first { it.first == category }.second
    
    // Filter accommodations for the active student campus (or fallback to all if none found)
    val campusAccommodations = all.filter {
        it.campus.equals(profile.campus, ignoreCase = true) || it.campus.contains(profile.campus, ignoreCase = true)
    }.ifEmpty { all }

    // Filter visible items by housing type
    val visible = campusAccommodations.filter { selectedType == null || it.type == selectedType }
    val featured = visible.filter { it.isFeatured }
    val recommendedForUser = recommendedList.filter { (a, _) -> selectedType == null || a.type == selectedType }

    // Main vertically scrollable dashboard layout
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Section 1: Top Header - School/Campus Selector & Notification Toggle
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Accommodations near", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    var open by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            Modifier.clickable { open = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                profile.campus,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(Icons.Outlined.KeyboardArrowDown, "Change school")
                        }
                        // Dropdown menu allowing students to switch between universities
                        DropdownMenu(open, onDismissRequest = { open = false }) {
                            UNIVERSITIES.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c) },
                                    onClick = {
                                        vm.updateProfile { it.copy(campus = c) }
                                        open = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                // Listing alert notification toggle icon
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            val on = !profile.newListingAlerts
                            vm.updateProfile { it.copy(newListingAlerts = on) }
                            Toast.makeText(context, if (on) "New listing alerts on" else "New listing alerts off", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (profile.newListingAlerts) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                        "Listing alerts",
                    )
                }
            }
        }

        // Section 2: Quick Search Bar Component
        item { SearchBox(onClick = onSearch, onFilter = onFilters) }

        // Section 3: Housing Category Filter Chips (All, Hostels, Rooms, Apartments, Studios)
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATEGORIES.forEach { (label, _) -> SelectChip(label, category == label) { category = label } }
            }
        }

        // Section 4: "Recommended for You" Horizontal Carousel decorated with AI Match Scores
        if (recommendedForUser.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recommended for You", style = MaterialTheme.typography.titleMedium)
                        Text("Based on your budget & preferences", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("See all", style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onSeeAll))
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(recommendedForUser, key = { it.first.id }) { (a, matchScore) ->
                        RecommendedCard(
                            a,
                            matchScore,
                            isCompared = a.id in compareList,
                            onClick = { onOpen(a.id) },
                            onToggleSave = { vm.toggleSaved(a) },
                            onToggleCompare = { vm.toggleCompare(a.id) }
                        )
                    }
                }
            }
        }

        // Section 5: Featured Accommodations Carousel
        if (featured.isNotEmpty()) {
            item {
                Text("Featured Places", style = MaterialTheme.typography.titleMedium)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featured, key = { it.id }) { a ->
                        FeaturedCard(
                            a,
                            isCompared = a.id in compareList,
                            onClick = { onOpen(a.id) },
                            onToggleSave = { vm.toggleSaved(a) },
                            onToggleCompare = { vm.toggleCompare(a.id) }
                        )
                    }
                }
            }
        }

        // Section 6: All Available Listings Near Campus
        item { Text("All Places Near Campus", style = MaterialTheme.typography.titleMedium) }
        items(visible, key = { it.id }) { a ->
            val score = vm.calculateMatchScore(a, profile)
            ListingRow(
                a,
                matchScore = score,
                isCompared = a.id in compareList,
                onClick = { onOpen(a.id) },
                onToggleSave = { vm.toggleSaved(a) },
                onToggleCompare = { vm.toggleCompare(a.id) }
            )
        }

        // Section 7: Empty state handler
        if (visible.isEmpty()) {
            item { EmptyNote("No places found for ${profile.campus} in this category.") }
        }
    }
}

/**
 * Search Box Component.
 * Styled input container that navigates to the dedicated Search screen when tapped.
 */
@Composable
fun SearchBox(onClick: () -> Unit, onFilter: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Search hostels, rooms, areas...",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(vertical = 14.dp),
        )
        IconButton(onClick = onFilter) { Icon(Icons.Outlined.Tune, "Filters") }
    }
}

/**
 * Recommended Card Component.
 * Renders an accommodation card displaying a match percentage score badge (e.g. "96% Match") and optional Compare checkbox.
 */
@Composable
private fun RecommendedCard(
    a: Accommodation,
    matchScore: Int,
    isCompared: Boolean = false,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleCompare: (() -> Unit)? = null,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (isCompared) 2.dp else 1.dp,
            if (isCompared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.width(250.dp),
    ) {
        Box {
            HouseImage(a.imageColor, Modifier.fillMaxWidth().height(135.dp))
            MatchBadge(matchScore, Modifier.align(Alignment.TopStart).padding(10.dp))
            HeartButton(a.isSaved, onToggleSave, Modifier.align(Alignment.TopEnd).padding(10.dp), onImage = true)
            if (onToggleCompare != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clickable { onToggleCompare() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = isCompared,
                            onCheckedChange = { onToggleCompare() },
                            modifier = Modifier.scale(0.8f).size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "Compare",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.ui.graphics.Color(0xFF3B3433)
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                RatingBar(a.rating, reviewCount = a.reviewCount)
            }
            LocationLine(a.walkText())
            PriceLine(a.pricePerYear)
        }
    }
}
