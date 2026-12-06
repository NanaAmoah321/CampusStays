package com.campusstays.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.SortOption
import com.campusstays.app.ui.components.EmptyNote
import com.campusstays.app.ui.components.ListingRow
import com.campusstays.app.ui.components.SelectChip

/**
 * Search Screen Composable.
 * Provides real-time text query searching, quick filter chips, active filter badge counters,
 * customizable sorting order (Recommended, Rating, Price, Distance), multi-select amenity tags,
 * and persistent recent search history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onFilters: () -> Unit, focusSearch: Boolean) {
    // Observe state flows for active filters, search results, student profile
    val filters by vm.filters.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val compareList by vm.compareList.collectAsStateWithLifecycle()
    
    // Focus Requester to automatically focus search input field when opened from search icon
    val focus = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(focusSearch) { if (focusSearch) runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Search Accommodations", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))

        // Section 1: Multi-Select Amenity Search Tags
        val amenityTags = listOf("Wi-Fi", "Self-Contained", "Generator / Power", "Under GH₵ 5,000", "Single Room")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            amenityTags.forEach { tag ->
                val selected = tag in filters.amenityTags
                SelectChip(
                    label = "🏷️ $tag",
                    selected = selected,
                    onClick = { vm.toggleAmenityTag(tag) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Section 2: Real-time Text Search Field & Filter Button with Active Badge Counter
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = filters.query,
                onValueChange = vm::setQuery,
                placeholder = { Text("Search name, street or campus") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (filters.query.isNotEmpty()) {
                        IconButton(onClick = { vm.setQuery("") }) {
                            Icon(Icons.Outlined.Close, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        // Search action
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .onFocusChanged { isFocused = it.isFocused },
            )
            Spacer(Modifier.width(8.dp))
            // Badge indicator showing number of active filter parameters
            BadgedBox(badge = {
                if (filters.activeCount > 0) Badge { Text("${filters.activeCount}") }
            }) {
                FilledTonalIconButton(onClick = onFilters, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Outlined.Tune, "Filters")
                }
            }
        }

        // Section 4: Result Count Header & Sort Dropdown Selector
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${results.size} ${if (results.size == 1) "place" else "places"} found",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )

            // Sorting Selector Dropdown
            Box {
                TextButton(onClick = { sortMenuOpen = true }) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(filters.sortBy.label)
                }

                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                vm.setSortBy(option)
                                sortMenuOpen = false
                            }
                        )
                    }
                }
            }

            // Clear all active filters action button
            if (filters.activeCount > 0 || filters.query.isNotEmpty()) {
                TextButton(onClick = vm::resetFilters) { Text("Clear all") }
            }
        }

        // Section 5: Search Result Listings List with AI Match Scores
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(results, key = { it.id }) { a ->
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
            if (results.isEmpty()) item { EmptyNote("Nothing matches yet. Try clearing or widening your search filters.") }
        }
    }
}
