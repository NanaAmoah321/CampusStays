package com.campusstays.app.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlin.math.roundToInt

/**
 * Repository layer serving as the single source of truth for the application.
 * Encapsulates access to Room DAOs and Firebase Cloud Firestore, providing reactive Flows to ViewModels.
 */
class Repository(db: AppDatabase) {
    private val accommodations = db.accommodationDao()
    private val profiles = db.profileDao()
    // MODIFICATION/ADDITION: Added ReviewDao reference for review database operations
    private val reviews = db.reviewDao()
    val cloudRepo = CloudRepository(db)

    // Roommate Finder: preferences database access
    private val roommates = db.roommateDao()

    /** Reactive stream of the student's roommate preferences. */
    val roommatePreference: Flow<RoommatePreference?> = roommates.observe()

    /** Saves the student's roommate preferences. */
    suspend fun saveRoommatePreference(preference: RoommatePreference) = roommates.upsert(preference)

    /** Reactive stream of all accommodations in the database. */
    val all: Flow<List<Accommodation>> = accommodations.observeAll()

    /** Reactive stream of bookmarked/saved accommodations. */
    val saved: Flow<List<Accommodation>> = accommodations.observeSaved()

    /** Reactive stream of the current student profile. */
    val profile: Flow<UserProfile?> = profiles.observe()

    /** Returns a Flow for a single accommodation by ID. */
    fun byId(id: Long): Flow<Accommodation?> = accommodations.observeById(id)

    /** Returns a Flow for accommodations belonging to a specific university campus. */
    fun byCampus(campus: String): Flow<List<Accommodation>> = accommodations.observeByCampus(campus)

    /**
     * MODIFICATION/ADDITION: Observes customer reviews for a specific accommodation listing.
     */
    fun observeReviews(accommodationId: Long): Flow<List<Review>> =
        reviews.observeReviewsForAccommodation(accommodationId)

    /**
     * MODIFICATION/ADDITION: Saves a new student review into Room DB and automatically
     * recalculates and updates the accommodation's average rating score and total review count.
     */
    suspend fun addReview(review: Review): Long {
        val newId = reviews.insertReview(review)

        // Fetch all reviews for this accommodation to compute updated average rating and review count
        val allReviews = reviews.getReviewsForAccommodation(review.accommodationId)
        val newCount = allReviews.size
        val avgRating = if (newCount > 0) {
            val rawAvg = allReviews.map { it.rating }.average()
            // Round to 1 decimal place (e.g., 4.67 -> 4.7)
            (rawAvg * 10).roundToInt() / 10.0
        } else {
            5.0
        }

        // Update accommodation record in Room DB with new average rating & count
        accommodations.updateRatingAndCount(review.accommodationId, avgRating, newCount)
        return newId
    }

    /** Retrieves the current min and max price bounds in the database. */
    suspend fun getPriceRange(): Pair<Int, Int> {
        val min = accommodations.getMinPrice() ?: 1000
        val max = accommodations.getMaxPrice() ?: 12000
        return min to max
    }

    /** Toggles or sets saved bookmark status for an accommodation. */
    suspend fun setSaved(id: Long, saved: Boolean) = accommodations.setSaved(id, saved)

    /** Inserts a new user-added accommodation into local Room DB and syncs to Firebase Firestore cloud. */
    suspend fun add(accommodation: Accommodation): Long {
        // Generate a cross-device ID instead of relying on per-device SQLite row numbers.
        val stableId = if (accommodation.id != 0L) accommodation.id else System.currentTimeMillis() * 1000 + (0..999).random()
        val listing = accommodation.copy(id = stableId, isUserAdded = true, syncState = 1)
        accommodations.upsert(listing)
        if (cloudRepo.publishToCloud(listing) != null) {
            accommodations.upsert(listing.copy(syncState = 2))
        }
        return stableId
    }

    /** Deletes an accommodation listing from the database. */
    suspend fun delete(id: Long) {
        val listing = accommodations.getById(id) ?: return
        if (!listing.isUserAdded) {
            accommodations.delete(id)
            return
        }
        accommodations.upsert(listing.copy(syncState = 3))
        if (cloudRepo.deleteFromCloud(id)) accommodations.delete(id)
    }

    /** Merge cloud listings into Room, preserving per-device saved state and local photo references. */
    suspend fun syncFromCloud() {
        // Start with a complete server snapshot so an empty offline cache cannot
        // accidentally be interpreted as a deletion of all local listings.
        cloudRepo.observeCloudAccommodations().collect { (remote, isServerSnapshot) ->
            for (listing in remote) {
                // Built-in sample hostels already exist in Room with local drawable IDs.
                // Do not duplicate legacy Firestore sample copies with timestamp IDs.
                if (listing.id <= 0L || !listing.isUserAdded) continue
                val local = accommodations.getById(listing.id)
                if (local?.syncState == 1 || local?.syncState == 3) continue
                accommodations.upsert(listing.copy(
                    isSaved = local?.isSaved ?: false,
                    imageRes = local?.imageRes ?: 0,
                    syncState = 2,
                ))
            }
            if (isServerSnapshot) {
                val remoteIds = remote.filter { it.isUserAdded }.map { it.id }.toSet()
                for (id in accommodations.getSyncedIds()) {
                    if (id !in remoteIds) accommodations.delete(id)
                }
                retryPending()
            }
        }
    }

    /** Retry queued writes after reconnect, using deterministic Firestore IDs. */
    suspend fun retryPending() {
        for (item in accommodations.getPending()) {
            if (item.syncState == 3) {
                if (cloudRepo.deleteFromCloud(item.id)) accommodations.delete(item.id)
            } else if (item.syncState == 1) {
                if (cloudRepo.publishToCloud(item) != null) {
                    accommodations.upsert(item.copy(syncState = 2))
                }
            }
        }
    }

    /** Fetches the active student profile synchronously from Room DB. */
    suspend fun getProfile(): UserProfile? = profiles.get()

    /** Persists updated student profile details to the database. */
    suspend fun saveProfile(profile: UserProfile) = profiles.upsert(profile)

    /** Resets the saved bookmarks, signs out of Firebase, and clears the profile onboarding status. */
    suspend fun logOut() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
        accommodations.clearSaved()
        profiles.upsert(UserProfile(id = 1, isOnboarded = false))
    }

    /** Populates sample data into Room DB & Firebase Firestore on first application startup. */
    suspend fun seedIfEmpty() {
        if (accommodations.count() == 0) accommodations.insertAll(SeedData.accommodations)
        // Refresh built-in photo mappings on existing installs without touching student listings.
        SeedData.accommodations.forEach { accommodations.updateSeedImage(it.name, it.imageRes) }
        if (profiles.get() == null) profiles.upsert(UserProfile(isOnboarded = false))
        // MODIFICATION/ADDITION: Seed sample reviews if table is empty
        if (reviews.count() == 0) reviews.insertAll(SeedData.reviews)
        // Sample accommodation records are seeded locally only. Cloud listings
        // are published when a student explicitly adds a listing.
    }
}