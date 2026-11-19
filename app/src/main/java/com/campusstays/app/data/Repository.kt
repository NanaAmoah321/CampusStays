package com.campusstays.app.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository layer serving as the single source of truth for the application.
 * Encapsulates access to Room DAOs and Firebase Cloud Firestore, providing reactive Flows to ViewModels.
 */
class Repository(db: AppDatabase) {
    private val accommodations = db.accommodationDao()
    private val profiles = db.profileDao()
    val cloudRepo = CloudRepository(db)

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
        val localId = accommodations.insert(accommodation)
        cloudRepo.publishToCloud(accommodation.copy(id = localId))
        return localId
    }

    /** Deletes an accommodation listing from the database. */
    suspend fun delete(id: Long) = accommodations.delete(id)

    /** Persists updated student profile details to the database. */
    suspend fun saveProfile(profile: UserProfile) = profiles.upsert(profile)

    /** Resets the saved bookmarks and clears the profile onboarding status. */
    suspend fun logOut() {
        accommodations.clearSaved()
        profiles.upsert(UserProfile(id = 1, isOnboarded = false))
    }

    /** Populates sample data into Room DB & Firebase Firestore on first application startup. */
    suspend fun seedIfEmpty() {
        if (accommodations.count() == 0) accommodations.insertAll(SeedData.accommodations)
        if (profiles.get() == null) profiles.upsert(UserProfile())
        cloudRepo.seedCloudIfEmpty()
    }
}
