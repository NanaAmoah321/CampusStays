package com.campusstays.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusstays.app.data.UNIVERSITIES
import com.campusstays.app.ui.AppViewModel
import com.campusstays.app.ui.components.DropdownField
import com.campusstays.app.ui.components.SectionLabel
import com.campusstays.app.ui.components.SelectChip
import com.campusstays.app.ui.theme.Ink
import com.campusstays.app.ui.theme.Tan

/**
 * Onboarding Screen Composable.
 * Initial setup wizard presented to new students to collect profile information:
 * - Student Name, Email & Phone
 * - Selected University / Campus
 * - Housing type preference (Hostel, Room, Apartment, Studio)
 * - Annual budget limit & maximum walking distance preference
 * Saves initial profile settings into Room DB (`user_profile` table) with `isOnboarded = true`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(vm: AppViewModel, onFinished: () -> Unit) {
    val context = LocalContext.current
    
    // Local form input state variables
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var campus by remember { mutableStateOf(UNIVERSITIES.first()) }
    var preferredType by remember { mutableStateOf("Hostel") }
    var year by remember { mutableStateOf("2026/27 Academic Year") }
    var budget by remember { mutableStateOf("6000") }
    var maxWalk by remember { mutableStateOf("15") }

    // Form validation check
    val isValid = name.isNotBlank() && email.contains("@")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            
            // Welcome Header Icon & Title
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Tan),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.School,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                "Welcome to Campus Stays",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Tell us about yourself so we can recommend the best student accommodation for your school.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Step 1: Target University / School Dropdown
            Spacer(Modifier.height(8.dp))
            SectionLabel("Your School / University")
            DropdownField(
                value = campus,
                options = UNIVERSITIES,
                label = { it },
                onSelect = { campus = it },
                modifier = Modifier.fillMaxWidth()
            )

            // Step 2: Student Personal Information Input Fields
            Spacer(Modifier.height(4.dp))
            SectionLabel("Personal Information")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                placeholder = { Text("e.g. Abena Darko") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Student Email") },
                placeholder = { Text("student@university.edu.gh") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                placeholder = { Text("024 000 0000") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            // Step 3: Housing Preferences (Type, Budget limit, Walk distance limit)
            Spacer(Modifier.height(4.dp))
            SectionLabel("Accommodation Preferences")
            Text("Preferred Accommodation Type", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Hostel", "Room", "Apartment", "Studio").forEach { t ->
                    SelectChip(t, preferredType == t) { preferredType = t }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it.filter(Char::isDigit) },
                    label = { Text("Max Budget (GH₵/yr)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxWalk,
                    onValueChange = { maxWalk = it.filter(Char::isDigit) },
                    label = { Text("Max Walk (mins)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = year,
                onValueChange = { year = it },
                label = { Text("Academic Year") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Complete Onboarding Action Button - Saves profile to Room DB & transitions to main dashboard
        Button(
            enabled = isValid,
            onClick = {
                vm.updateProfile { p ->
                    p.copy(
                        name = name.trim(),
                        email = email.trim(),
                        phone = phone.trim().ifEmpty { "024 000 0000" },
                        campus = campus,
                        preferredType = preferredType,
                        lookingFor = year.trim(),
                        maxBudget = budget.toIntOrNull() ?: 8000,
                        maxWalkMinutes = maxWalk.toIntOrNull() ?: 15,
                        isOnboarded = true
                    )
                }
                Toast.makeText(context, "Welcome, $name!", Toast.LENGTH_SHORT).show()
                onFinished()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .height(52.dp)
        ) {
            Text("Find My Accommodation", style = MaterialTheme.typography.titleMedium)
        }
    }
}
