package com.campusstays.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Roommate preferences for the student (one row, id = 1), stored in "roommate_preferences".
 * Feature: Roommate Preference & Matching Finder.
 */
@Entity(tableName = "roommate_preferences")
data class RoommatePreference(
    @PrimaryKey val id: Int = 1,
    val lookingForRoommate: Boolean = false,
    val roomSize: Int = 2,                          // 2 or 4 students per room
    val myGender: String = "Prefer not to say",
    val roommateGender: String = "No preference",
    val studyTime: String = "Flexible",             // Early bird / Night owl / Flexible
    val noiseLevel: String = "Quiet room",
    val budgetSplit: String = "Split equally",
    val maxShare: Int = 0,                          // Max rent share per person (GH₵/yr), 0 = not set
)

/** The choices shown in the Find a Roommate form. */
object RoommateOptions {
    val ROOM_SIZES = listOf(2, 4)
    val MY_GENDERS = listOf("Male", "Female", "Prefer not to say")
    val ROOMMATE_GENDERS = listOf("Male", "Female", "No preference")
    val STUDY_TIMES = listOf("Early bird", "Night owl", "Flexible")
    val NOISE_LEVELS = listOf("Quiet room", "Some noise is fine", "Group study is fine")
    val BUDGET_SPLITS = listOf("Split equally", "Flexible, agree later")
}

/** Database queries for roommate preferences. */
@Dao
interface RoommateDao {
    @Query("SELECT * FROM roommate_preferences WHERE id = 1")
    fun observe(): Flow<RoommatePreference?>

    @Query("SELECT * FROM roommate_preferences WHERE id = 1")
    suspend fun get(): RoommatePreference?

    @Upsert
    suspend fun upsert(preference: RoommatePreference)
}

/** Public fields shown only to students who have explicitly opted into roommate discovery. */
data class RoommateProfile(
    val uid: String,
    val name: String,
    val campus: String,
    val academicYear: String,
    val roomSize: Int,
    val myGender: String,
    val roommateGender: String,
    val studyTime: String,
    val noiseLevel: String,
    val budgetSplit: String,
    val maxShare: Int,
    val updatedAt: Long,
)
