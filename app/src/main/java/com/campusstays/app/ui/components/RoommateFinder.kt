package com.campusstays.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusstays.app.data.Accommodation
import com.campusstays.app.data.RoommateOptions
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.theme.Ink

/** Returns how many students share the room (e.g. "4 in a room" -> 4), or null for single rooms. */
fun Accommodation.sharedRoomSize(): Int? =
    Regex("(\\d+)\\s+in a room", RegexOption.IGNORE_CASE)
        .find(occupancy)?.groupValues?.get(1)?.toIntOrNull()

/**
 * "Find a Roommate" card. Used on the Profile screen, and on the Details screen
 * for shared rooms (pass the listing so the card can compare room sizes).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoommateFinderCard(
    vm: AppViewModel,
    listing: Accommodation? = null,
    modifier: Modifier = Modifier,
    onFindMatches: (() -> Unit)? = null,
) {
    val saved by vm.roommatePreference.collectAsStateWithLifecycle()
    // "draft" holds edits until the student taps Save
    var draft by remember(saved) { mutableStateOf(saved) }
    val changed = draft != saved
    val listingSize = listing?.sharedRoomSize()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

            // Header with on/off switch
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Groups, null, Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Find a Roommate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "For shared rooms (2 or 4 in a room)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = draft.lookingForRoommate,
                    onCheckedChange = { draft = draft.copy(lookingForRoommate = it) },
                )
            }

            if (draft.lookingForRoommate) {

                // On the Details screen: compare this room with the student's preferred room size
                if (listingSize != null) {
                    val fits = draft.roomSize == listingSize
                    Text(
                        if (fits) "This room is $listingSize in a room, which matches your preference."
                        else "This room is $listingSize in a room, but you prefer ${draft.roomSize} in a room.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (fits) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                ChipGroup("Room type", RoommateOptions.ROOM_SIZES, draft.roomSize, { "$it in a room" }) {
                    draft = draft.copy(roomSize = it)
                }
                ChipGroup("My gender", RoommateOptions.MY_GENDERS, draft.myGender) {
                    draft = draft.copy(myGender = it)
                }
                ChipGroup("Roommate gender", RoommateOptions.ROOMMATE_GENDERS, draft.roommateGender) {
                    draft = draft.copy(roommateGender = it)
                }
                ChipGroup("Study time", RoommateOptions.STUDY_TIMES, draft.studyTime) {
                    draft = draft.copy(studyTime = it)
                }
                ChipGroup("Study environment", RoommateOptions.NOISE_LEVELS, draft.noiseLevel) {
                    draft = draft.copy(noiseLevel = it)
                }
                ChipGroup("Budget sharing", RoommateOptions.BUDGET_SPLITS, draft.budgetSplit) {
                    draft = draft.copy(budgetSplit = it)
                }
                OutlinedTextField(
                    value = if (draft.maxShare == 0) "" else draft.maxShare.toString(),
                    onValueChange = { text ->
                        draft = draft.copy(maxShare = text.filter(Char::isDigit).take(6).toIntOrNull() ?: 0)
                    },
                    label = { Text("Max rent share per person (GH₵/yr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (draft.lookingForRoommate && !changed && onFindMatches != null) {
                OutlinedButton(
                    onClick = onFindMatches,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Discover compatible roommates") }
            }

            if (draft.lookingForRoommate || changed) {
                Button(
                    onClick = { vm.updateRoommatePreference { draft } },
                    enabled = changed,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text(if (changed) "Save preferences" else "Saved") }
            }
        }
    }
}

/** A labelled row of chips where one option is selected. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroup(
    label: String,
    options: List<T>,
    selected: T,
    text: (T) -> String = { it.toString() },
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                SelectChip(text(option), option == selected) { onSelect(option) }
            }
        }
    }
}