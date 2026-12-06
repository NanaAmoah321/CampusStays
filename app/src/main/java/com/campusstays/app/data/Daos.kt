package com.campusstays.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for accommodation operations in Room DB.
 * Connects reactive Kotlin Flows directly to SQLite queries.
 */
@Dao
interface AccommodationDao {

    /** Observes all accommodations sorted by featured status, rating, and walking distance. */
    @Query("SELECT * FROM accommodations WHERE syncState != 4 ORDER BY isFeatured DESC, rating DESC, walkMinutes ASC")
    fun observeAll(): Flow<List<Accommodation>>

    /** Observes accommodations matching a specific university campus. */
    @Query("SELECT * FROM accommodations WHERE campus = :campus AND syncState != 4 ORDER BY isFeatured DESC, rating DESC, walkMinutes ASC")
    fun observeByCampus(campus: String): Flow<List<Accommodation>>

    /** Observes a single accommodation by its unique ID. */
    @Query("SELECT * FROM accommodations WHERE id = :id")
    fun observeById(id: Long): Flow<Accommodation?>

    /** Observes all saved (bookmarked) accommodations. */
    @Query("SELECT * FROM accommodations WHERE isSaved = 1 ORDER BY name")
    fun observeSaved(): Flow<List<Accommodation>>

    /** Gets the minimum annual price across all listings in the database. */
    @Query("SELECT MIN(pricePerYear) FROM accommodations WHERE syncState != 4")
    suspend fun getMinPrice(): Int?

    /** Gets the maximum annual price across all listings in the database. */
    @Query("SELECT MAX(pricePerYear) FROM accommodations WHERE syncState != 4")
    suspend fun getMaxPrice(): Int?

    /** Updates the bookmark/saved status for a specific accommodation. */
    @Query("UPDATE accommodations SET imageRes = :imageRes WHERE name = :name AND isUserAdded = 0 AND imageRes != :imageRes")
    suspend fun updateSeedImage(name: String, imageRes: Int)

    @Query("UPDATE accommodations SET isSaved = :saved WHERE id = :id")
    suspend fun setSaved(id: Long, saved: Boolean)

    /**
     * MODIFICATION/ADDITION: Updates accommodation's average rating score and review count
     * whenever a new student review is submitted.
     */
    @Query("UPDATE accommodations SET rating = :rating, reviewCount = :reviewCount WHERE id = :id")
    suspend fun updateRatingAndCount(id: Long, rating: Double, reviewCount: Int)

    /** Clears all saved bookmarks in the database. */
    @Query("UPDATE accommodations SET isSaved = 0")
    suspend fun clearSaved()

    /** Inserts a new accommodation listing and returns its auto-generated row ID. */
    @Insert
    suspend fun insert(accommodation: Accommodation): Long

    /** Inserts a batch list of accommodations (used for seeding). */
    @Insert
    suspend fun insertAll(list: List<Accommodation>)

    @Upsert
    suspend fun upsert(accommodation: Accommodation)

    @Query("SELECT * FROM accommodations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Accommodation?

    @Query("SELECT * FROM accommodations WHERE syncState IN (1, 3)")
    suspend fun getPending(): List<Accommodation>

    @Query("SELECT id FROM accommodations WHERE syncState = 2")
    suspend fun getSyncedIds(): List<Long>

    /** Deletes an accommodation listing by its ID. */
    @Query("DELETE FROM accommodations WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM accommodations WHERE isUserAdded = 0 ORDER BY id")
    suspend fun getBuiltIn(): List<Accommodation>

    @Query("UPDATE accommodations SET syncState = 4, imageRes = 0 WHERE id = :id AND isUserAdded = 0")
    suspend fun retireBuiltIn(id: Long)

    /** Counts the total number of accommodation entries in the database. */
    @Query("SELECT COUNT(*) FROM accommodations")
    suspend fun count(): Int
}

/**
 * Data Access Object (DAO) for managing the student profile in Room DB.
 */
@Dao
interface ProfileDao {

    /** Observes the single active student profile (ID = 1). */
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observe(): Flow<UserProfile?>

    /** Fetches the active student profile synchronously inside a coroutine. */
    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfile?

    /** Inserts or updates (upserts) the student profile. */
    @Upsert
    suspend fun upsert(profile: UserProfile)

    /** Clears the profile entry from the database. */
    @Query("DELETE FROM user_profile WHERE id = 1")
    suspend fun clear()
}

/**
 * MODIFICATION/ADDITION: Added ReviewDao for student reviews & feedback database queries.
 * Provides Room database operations for inserting and observing reviews.
 */
@Dao
interface ReviewDao {

    /**
     * MODIFICATION/ADDITION: Observes all customer reviews for a specific accommodation ID,
     * ordered by creation timestamp (newest reviews first).
     */
    @Query("SELECT * FROM reviews WHERE accommodationId = :accommodationId ORDER BY createdAt DESC")
    fun observeReviewsForAccommodation(accommodationId: Long): Flow<List<Review>>

    /**
     * MODIFICATION/ADDITION: Synchronously retrieves all reviews for an accommodation
     * to recalculate the updated average rating score.
     */
    @Query("SELECT * FROM reviews WHERE accommodationId = :accommodationId")
    suspend fun getReviewsForAccommodation(accommodationId: Long): List<Review>

    /**
     * MODIFICATION/ADDITION: Inserts a new student review record into Room DB and returns generated ID.
     */
    @Insert
    suspend fun insertReview(review: Review): Long

    /**
     * MODIFICATION/ADDITION: Inserts a batch list of seed reviews into Room DB.
     */
    @Insert
    suspend fun insertAll(reviews: List<Review>)

    /**
     * MODIFICATION/ADDITION: Counts total number of review entries in database.
     */
    @Query("SELECT COUNT(*) FROM reviews")
    suspend fun count(): Int
}

/**
 * Data Access Object (DAO) for recent search history queries in Room DB.
 */
@Dao
interface RecentSearchDao {

    /** Observes recent searches ordered by timestamp (newest first). */
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC")
    fun observeRecentSearches(): Flow<List<RecentSearch>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchEntity(search: RecentSearch)

    @Query("DELETE FROM recent_searches WHERE id = :id")
    suspend fun deleteSearch(id: Long)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteQuery(query: String)
}