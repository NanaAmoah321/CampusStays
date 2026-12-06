package com.campusstays.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing an accommodation listing (Hostel, Room, Apartment, Studio) near a university campus.
 * Persisted in the "accommodations" table in Room SQLite DB.
 */
@Entity(tableName = "accommodations")
data class Accommodation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,            // "Hostel", "Room", "Apartment", "Studio"
    val campus: String = "University of Ghana (Legon)", // Target university / school campus
    val location: String,        // Street, landmark or area
    val walkMinutes: Int,        // Walking distance in minutes to campus
    val pricePerYear: Int,       // Annual rent in Ghana Cedis (GH₵)
    val occupancy: String,       // Occupancy type (e.g. "4 in a room", "Single room")
    val description: String,     // Detailed accommodation overview
    val rating: Double = 4.5,    // Average student rating (1.0 to 5.0)
    val reviewCount: Int = 12,   // Number of student reviews
    val hasWifi: Boolean = false,
    val hasWater: Boolean = false,
    val hasPower: Boolean = false,
    val hasSecurity: Boolean = false,
    val hasOwnBathroom: Boolean = false,
    val hasKitchen: Boolean = false,
    val isFurnished: Boolean = false,
    val caretakerName: String,   // Name of caretaker or landlord
    val caretakerPhone: String,  // Contact phone number
    val isFeatured: Boolean = false,
    val isSaved: Boolean = false,
    val isUserAdded: Boolean = false,
    val imageColor: Long,        // ARGB colour value for vector placeholder illustration
    val imageRes: Int = 0,       // Drawable resource ID for real hostel photo (e.g. R.drawable.hostel_akuafo)
    val photoCount: Int = 8,
    val createdAt: Long = System.currentTimeMillis(),
    // 0 = local/legacy, 1 = upload pending, 2 = cloud synced, 3 = delete pending, 4 = retired bundled listing
    @ColumnInfo(defaultValue = "0") val syncState: Int = 0,
)


/**
 * Entity representing the active student user profile and housing preferences.
 * Persisted in the "user_profile" table with a fixed primary key ID = 1.
 */
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "Student",
    val email: String = "student@campus.edu",
    val phone: String = "024 000 0000",
    val lookingFor: String = "2026/27 Academic Year",
    val campus: String = "University of Ghana (Legon)", // Target university / school
    val preferredType: String = "Hostel",               // Preferred housing type
    val maxBudget: Int = 8000,                          // Annual budget limit (GH₵)
    val maxWalkMinutes: Int = 15,                        // Maximum walking distance preference
    val newListingAlerts: Boolean = true,
    val darkMode: Boolean = false,
    val isOnboarded: Boolean = false,                    // Flag indicating if profile setup is complete
)

/**
 * MODIFICATION/ADDITION: Added Review Room entity representing customer reviews and feedback.
 * Persisted in the "reviews" table in Room SQLite DB.
 */
@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, // Unique auto-generated primary key
    val accommodationId: Long,                        // Foreign key referencing target Accommodation.id
    val studentName: String,                          // Name of student writing the review
    val rating: Double,                               // Star rating score (1.0 to 5.0)
    val comment: String,                              // Written review comment / feedback
    val createdAt: Long = System.currentTimeMillis(), // Timestamp of review submission
)

/**
 * Entity representing a recent search query entered by the student.
 * Persisted in the "recent_searches" table in Room SQLite DB.
 */
@Entity(tableName = "recent_searches")
data class RecentSearch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val timestamp: Long = System.currentTimeMillis(),
)