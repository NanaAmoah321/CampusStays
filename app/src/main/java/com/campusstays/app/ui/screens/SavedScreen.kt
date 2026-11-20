package com.campusstays.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.EmptyNote
import com.campusstays.app.ui.components.ListingRow
import com.campusstays.app.ui.components.Pill
import com.campusstays.app.ui.components.SelectChip

/**
 * Saved Screen Composable.
 * Displays all accommodations bookmarked/saved by the student.
 * Updates in real-time as user toggles heart icons across screens.
 */
@Composable
fun SavedScreen(vm: AppViewModel, onOpen: (Long) -> Unit) {
    // Observe saved listings flow and student profile flow from AppViewModel
    val saved by vm.saved.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val compareList by vm.compareList.collectAsStateWithLifecycle()
    
    // Remember selected housing category filter chip
    var category by rememberSaveable { mutableStateOf("All") }
    val type = CATEGORIES.first { it.first == category }.second
    
    // Filter saved accommodations by selected category
    val visible = saved.filter { type == null || it.type == type }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Section 1: Header Title & Total Saved Count Badge
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Saved Places", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Pill(if (saved.size == 1) "1 place" else "${saved.size} places")
            }
        }

        // Section 2: Housing Category Selection Chips
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATEGORIES.forEach { (label, _) -> SelectChip(label, category == label) { category = label } }
            }
        }

        // Section 3: Saved Accommodation Rows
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

        // Section 4: Empty state helper note
        if (visible.isEmpty()) {
            item {
                EmptyNote(
                    if (saved.isEmpty()) "You haven't saved any accommodation yet.\nTap the heart icon on any place to save it here."
                    else "No saved places in this category."
                )
            }
        }
    }
}
