package com.campusstays.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.Facility
import com.campusstays.app.ui.Filters
import com.campusstays.app.ui.PRICE_MAX
import com.campusstays.app.ui.PRICE_MIN
import com.campusstays.app.ui.components.DropdownField
import com.campusstays.app.ui.components.SectionLabel
import com.campusstays.app.ui.components.SelectChip
import com.campusstays.app.ui.components.formatCedi
import kotlin.math.roundToInt

// Helper values and formatting functions for distance and university campus pickers
private val DISTANCES = listOf<Int?>(null, 5, 10, 15, 20)
private fun distanceLabel(m: Int?) = if (m == null) "Any walking distance" else "Within $m minutes"

private val CAMPUS_OPTIONS = listOf<String?>(null) + UNIVERSITIES
private fun campusLabel(c: String?) = c ?: "All Campuses / Schools"

/**
 * Filters Screen Composable.
 * Allows students to configure complex filtering criteria including university campus, housing type,
 * annual price range slider, walking distance limit, and mandatory facilities (Wi-Fi, Water, Generator, etc.).
 * Displays dynamic live result count button at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersScreen(vm: AppViewModel, onBack: () -> Unit, onApply: () -> Unit) {
    // Current ViewModel filter state and database listing list
    val current by vm.filters.collectAsStateWithLifecycle()
    val all by vm.all.collectAsStateWithLifecycle()
    
    // Draft filter state modified locally until user taps "Show N Results"
    var draft by remember { mutableStateOf(current) }
    
    // Live calculation of matching listings count as user adjusts draft sliders and checkboxes
    val count = all.count(draft::matches)

    Column(Modifier.fillMaxSize()) {
        // Section 1: Top Navigation Bar & Reset Filters Action
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text("Filter Accommodations", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { draft = Filters(query = draft.query) }) { Text("Reset") }
        }

        // Section 2: Filter Options Form
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Text query filter
            OutlinedTextField(
                value = draft.query,
                onValueChange = { draft = draft.copy(query = it) },
                placeholder = { Text("Name, area or landmark") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // University / School Campus Dropdown Filter
            SectionLabel("School / University")
            DropdownField(
                value = campusLabel(draft.campus),
                options = CAMPUS_OPTIONS,
                label = ::campusLabel,
                onSelect = { draft = draft.copy(campus = it) },
                modifier = Modifier.fillMaxWidth(),
            )

            // Housing Type Selection Chips (Hostel, Room, Apartment, Studio)
            SectionLabel("Accommodation Type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Hostel", "Room", "Apartment", "Studio").forEach { t ->
                    SelectChip(t, t in draft.types) {
                        draft = draft.copy(types = if (t in draft.types) draft.types - t else draft.types + t)
                    }
                }
            }

            // Annual Price Range Slider with dual thumbs and currency formatting (GH₵)
            SectionLabel("Price Range (Annual)")
            RangeSlider(
                value = draft.minPrice.toFloat()..draft.maxPrice.toFloat(),
                onValueChange = { r ->
                    draft = draft.copy(
                        minPrice = (r.start / 100f).roundToInt() * 100,
                        maxPrice = (r.endInclusive / 100f).roundToInt() * 100,
                    )
                },
                valueRange = PRICE_MIN.toFloat()..PRICE_MAX.toFloat(),
                steps = 27,
                colors = SliderDefaults.colors(
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    thumbColor = MaterialTheme.colorScheme.primary,
                ),
            )
            Row {
                Text(formatCedi(draft.minPrice), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(formatCedi(draft.maxPrice), style = MaterialTheme.typography.titleSmall)
            }

            // Campus Walking Distance Dropdown Filter
            SectionLabel("Distance from campus")
            DropdownField(
                value = distanceLabel(draft.maxWalkMinutes),
                options = DISTANCES,
                label = ::distanceLabel,
                onSelect = { draft = draft.copy(maxWalkMinutes = it) },
                modifier = Modifier.fillMaxWidth(),
            )

            // Facility & Amenity Checkboxes
            SectionLabel("Required Facilities")
            Facility.entries.chunked(2).forEach { pair ->
                Row {
                    pair.forEach { f ->
                        val checked = f in draft.facilities
                        Row(
                            Modifier.weight(1f).clickable {
                                draft = draft.copy(facilities = if (checked) draft.facilities - f else draft.facilities + f)
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                modifier = Modifier.padding(8.dp),
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                            )
                            Text(f.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Section 3: Bottom Apply Filters Button displaying live matching result count
        Button(
            onClick = { vm.setFilters(draft); onApply() },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(52.dp),
        ) {
            Text(if (count == 1) "Show 1 Result" else "Show $count Results", style = MaterialTheme.typography.titleSmall)
        }
    }
}
