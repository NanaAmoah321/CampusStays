package com.campusstays.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.HouseImage
import com.campusstays.app.ui.components.formatCedi

/**
 * Accommodation Comparison Screen.
 * Displays selected accommodations side-by-side for comparison of price, location, rating,
 * room types, occupancy, facilities, and caretaker contacts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenDetails: (Long) -> Unit = {},
) {
    val all by vm.all.collectAsStateWithLifecycle()
    val compareIds by vm.compareList.collectAsStateWithLifecycle()

    val selected = remember(all, compareIds) {
        compareIds.mapNotNull { id -> all.find { it.id == id } }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selected.size in 2..3) "Compare (${selected.size} Places)" else "Compare Places",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selected.isNotEmpty()) {
                        TextButton(onClick = { vm.clearCompare() }) {
                            Text("Clear all")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (selected.size < 2) {
            EmptyCompareState(
                onBack = onBack,
                modifier = Modifier.padding(paddingValues)
            )
        } else {
            CompareTable(
                items = selected,
                onRemove = { id -> vm.toggleCompare(id) },
                onOpenDetails = onOpenDetails,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

/**
 * Displayed when fewer than two accommodations are selected for comparison.
 */
@Composable
private fun EmptyCompareState(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Select at least 2 properties to compare",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap the 'Compare' checkbox on 2 or 3 accommodation cards to compare prices, walk distance, facilities, and caretaker info side-by-side.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text("Browse Accommodations")
        }
    }
}

/**
 * Side-by-side comparison table layout for selected accommodations.
 */
@Composable
private fun CompareTable(
    items: List<Accommodation>,
    onRemove: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val minPrice = items.minOfOrNull { it.pricePerYear } ?: Int.MAX_VALUE
    val minWalk = items.minOfOrNull { it.walkMinutes } ?: Int.MAX_VALUE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Fixed Left Column for Labels
            Column(
                modifier = Modifier.width(105.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.height(145.dp)) // Header space matching photo box
                
                LabelCell("Campus")
                LabelCell("Annual Price")
                LabelCell("Walk Distance")
                LabelCell("Rating")
                LabelCell("Room Type")
                LabelCell("Occupancy")
                
                SectionHeaderLabel("FACILITIES")
                LabelCell("Wi-Fi")
                LabelCell("Generator")
                LabelCell("Bathroom")
                LabelCell("Kitchen")
                LabelCell("Security")
                LabelCell("Furniture")
                
                SectionHeaderLabel("CARETAKER")
                LabelCell("Name")
                LabelCell("Contact")
                
                Box(Modifier.height(44.dp)) // Action button space
            }

            Spacer(Modifier.width(8.dp))

            // Right Horizontally Scrollable Section for Accommodations
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { a ->
                    val columnWidth = if (items.size == 2) 145.dp else 135.dp
                    Column(
                        modifier = Modifier.width(columnWidth),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Accommodation Card Header with Photo & Remove Action
                        Box(Modifier.height(145.dp)) {
                            HouseImage(
                                color = a.imageColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(95.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = { onRemove(a.id) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remove",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = a.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                            )
                        }

                        // Basic Details Cells
                        ValueCell(a.campus)
                        
                        // Price Cell (Highlights cheapest in green)
                        PriceValueCell(
                            price = a.pricePerYear,
                            isHighlighted = a.pricePerYear == minPrice
                        )

                        // Walking Distance Cell (Highlights closest in green)
                        WalkValueCell(
                            walkMinutes = a.walkMinutes,
                            isHighlighted = a.walkMinutes == minWalk
                        )

                        ValueCell("${a.rating} ★ (${a.reviewCount})")
                        ValueCell(a.type)
                        ValueCell(a.occupancy)

                        SectionHeaderLabel("")

                        // Facilities Checklist Cells
                        FacilityValueCell(a.hasWifi, "Wi-Fi")
                        FacilityValueCell(a.hasPower, "Generator")
                        FacilityValueCell(a.hasOwnBathroom, "Own Bath", "Shared")
                        FacilityValueCell(a.hasKitchen, "Kitchen")
                        FacilityValueCell(a.hasSecurity, "Security")
                        FacilityValueCell(a.isFurnished, "Furnished", "Unfurnished")

                        SectionHeaderLabel("")

                        // Caretaker Contact Cells
                        ValueCell(a.caretakerName)
                        ValueCell(a.caretakerPhone)

                        // View Details Button
                        Button(
                            onClick = { onOpenDetails(a.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("View", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelCell(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ValueCell(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PriceValueCell(price: Int, isHighlighted: Boolean) {
    val bgColor = if (isHighlighted) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val textColor = if (isHighlighted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isHighlighted) 1.5.dp else 0.dp,
                color = if (isHighlighted) Color(0xFF2E7D32) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = formatCedi(price),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isHighlighted) {
                Text(
                    text = "Cheapest",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
private fun WalkValueCell(walkMinutes: Int, isHighlighted: Boolean) {
    val bgColor = if (isHighlighted) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val textColor = if (isHighlighted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isHighlighted) 1.5.dp else 0.dp,
                color = if (isHighlighted) Color(0xFF2E7D32) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = "$walkMinutes mins",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isHighlighted) {
                Text(
                    text = "Closest",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
private fun FacilityValueCell(hasFacility: Boolean, positiveLabel: String, negativeLabel: String = positiveLabel) {
    val icon = if (hasFacility) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel
    val tint = if (hasFacility) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val text = if (hasFacility) positiveLabel else negativeLabel

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = if (hasFacility) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeaderLabel(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        if (text.isNotEmpty()) {
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
