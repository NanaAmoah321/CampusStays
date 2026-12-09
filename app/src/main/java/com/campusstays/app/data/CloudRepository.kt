package com.campusstays.app.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.math.round

/** Outcome of querying an account role from Firestore cloud database. */
sealed class AccountRoleResult {
    data class Found(val role: String) : AccountRoleResult()
    object NotFound : AccountRoleResult()
    data class Error(val cause: Exception) : AccountRoleResult()
}

/** Outcome of creating or preserving an account role document in Firestore. */
sealed class RoleCreationResult {
    data class Success(val role: String) : RoleCreationResult()
    data class AlreadyExists(val existingRole: String) : RoleCreationResult()
    data class Failure(val cause: Exception) : RoleCreationResult()
}

/**
 * Cloud Repository managing remote Firebase Firestore database operations.
 * Handles online listing uploads, real-time cloud data synchronization across devices,
 * and offline Room database caching.
 */
class CloudRepository(private val db: AppDatabase) {

    private val firestore = FirebaseFirestore.getInstance()
    private val accommodationsCollection = firestore.collection("accommodations")
    private val fcmTokensCollection = firestore.collection("fcm_tokens")

    /**
     * Fetches the authoritative account role for a Firebase user from Firestore.
     * Uses default Firestore source (with offline cache fallback) and a bounded 8-second timeout.
     * Distinguishes explicitly between a missing role document and a network/server failure.
     */
    suspend fun fetchAccountRole(uid: String): AccountRoleResult = try {
        withTimeout(8_000L) {
            val doc = firestore.collection("account_roles").document(uid).get().await()
            if (!doc.exists() && doc.metadata.isFromCache) {
                // An empty local cache while offline does not prove that the server document is absent.
                AccountRoleResult.Error(IllegalStateException("Account role is not available in the local Firestore cache"))
            } else if (doc.exists()) {
                val role = doc.getString("role")
                if (role in listOf("student", "caretaker")) {
                    AccountRoleResult.Found(role!!)
                } else {
                    AccountRoleResult.Error(IllegalStateException("Account role document contains an invalid role"))
                }
            } else {
                AccountRoleResult.NotFound
            }
        }
    } catch (e: Exception) {
        Log.e("CampusStaysAuth", "Failed to fetch account role from Firestore for $uid", e)
        AccountRoleResult.Error(e)
    }

    /**
     * Safely creates an account role if none exists, preserving any existing role document.
     * Uses a Firestore transaction so existing student or caretaker accounts are never overwritten.
     */
    suspend fun safeCreateAccountRole(uid: String, role: String): RoleCreationResult = try {
        withTimeout(8_000L) {
            val ref = firestore.collection("account_roles").document(uid)
            val actualRole = firestore.runTransaction { tx ->
                val snapshot = tx.get(ref)
                val existing = snapshot.getString("role")
                if (!existing.isNullOrBlank()) {
                    existing
                } else {
                    tx.set(ref, mapOf("role" to role))
                    role
                }
            }.await()

            if (actualRole != role) {
                RoleCreationResult.AlreadyExists(actualRole)
            } else {
                RoleCreationResult.Success(role)
            }
        }
    } catch (e: Exception) {
        Log.e("CampusStaysAuth", "Failed to create/assign account role for $uid", e)
        RoleCreationResult.Failure(e)
    }

    /**
     * Persists the device's Firebase Cloud Messaging registration token to Firestore.
     */
    suspend fun saveFcmToken(token: String, campus: String? = null): Boolean {
        return try {
            val payload = hashMapOf(
                "token" to token,
                "uid" to (FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"),
                "campus" to campus,
                "platform" to "android",
                "updatedAt" to System.currentTimeMillis(),
            )
            fcmTokensCollection.document(token).set(payload).await()
            Log.d("CloudRepository", "FCM token persisted to Firestore")
            true
        } catch (e: Exception) {
            Log.e("CloudRepository", "Failed to persist FCM token", e)
            false
        }
    }

    /**
     * Publishes a new accommodation listing to Firebase Firestore cloud database.
     */
    suspend fun publishToCloud(item: Accommodation): String? {
        return try {
            val docRef = accommodationsCollection.document(item.id.toString())
            val cloudItem = item
            
            val dataMap = hashMapOf(
                "id" to cloudItem.id,
                "name" to cloudItem.name,
                "type" to cloudItem.type,
                "campus" to cloudItem.campus,
                "location" to cloudItem.location,
                "walkMinutes" to cloudItem.walkMinutes,
                "pricePerYear" to cloudItem.pricePerYear,
                "occupancy" to cloudItem.occupancy,
                "description" to cloudItem.description,
                "rating" to cloudItem.rating,
                "reviewCount" to cloudItem.reviewCount,
                "hasWifi" to cloudItem.hasWifi,
                "hasWater" to cloudItem.hasWater,
                "hasPower" to cloudItem.hasPower,
                "hasSecurity" to cloudItem.hasSecurity,
                "hasOwnBathroom" to cloudItem.hasOwnBathroom,
                "hasKitchen" to cloudItem.hasKitchen,
                "isFurnished" to cloudItem.isFurnished,
                "caretakerName" to cloudItem.caretakerName,
                "caretakerPhone" to cloudItem.caretakerPhone,
                "isFeatured" to cloudItem.isFeatured,
                "imageColor" to cloudItem.imageColor,
                "photoCount" to cloudItem.photoCount,
                "photoData" to cloudItem.photoData,
                "createdAt" to cloudItem.createdAt,
                "isUserAdded" to cloudItem.isUserAdded,
                "ownerId" to cloudItem.ownerId,
                "isAvailable" to cloudItem.isAvailable,
            )

            docRef.set(dataMap).await()
            Log.d("CloudRepository", "Successfully published accommodation to Firestore: ${docRef.id}")
            docRef.id
        } catch (e: Exception) {
            Log.e("CloudRepository", "Error publishing listing to Firestore", e)
            null
        }
    }

    /**
     * Listens to real-time changes in Firebase Firestore and updates local Room database cache.
     */
    fun observeCloudAccommodations(): Flow<Pair<List<Accommodation>, Boolean>> = callbackFlow {
        val listener = accommodationsCollection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                Log.e("CloudRepository", "Firestore snapshot listener error (handled gracefully)", error)
                trySend(emptyList<Accommodation>() to false)
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val cloudListings = snapshot.documents.filter { !it.metadata.hasPendingWrites() }.mapNotNull { doc ->
                    try {
                        Accommodation(
                            id = doc.getLong("id") ?: 0L,
                            name = doc.getString("name") ?: "",
                            type = doc.getString("type") ?: "Hostel",
                            campus = doc.getString("campus") ?: "University of Ghana (Legon)",
                            location = doc.getString("location") ?: "",
                            walkMinutes = (doc.getLong("walkMinutes") ?: 5L).toInt(),
                            pricePerYear = (doc.getLong("pricePerYear") ?: 5000L).toInt(),
                            occupancy = doc.getString("occupancy") ?: "Single room",
                            description = doc.getString("description") ?: "",
                            rating = doc.getDouble("rating") ?: 4.5,
                            reviewCount = (doc.getLong("reviewCount") ?: 10L).toInt(),
                            hasWifi = doc.getBoolean("hasWifi") ?: false,
                            hasWater = doc.getBoolean("hasWater") ?: false,
                            hasPower = doc.getBoolean("hasPower") ?: false,
                            hasSecurity = doc.getBoolean("hasSecurity") ?: false,
                            hasOwnBathroom = doc.getBoolean("hasOwnBathroom") ?: false,
                            hasKitchen = doc.getBoolean("hasKitchen") ?: false,
                            isFurnished = doc.getBoolean("isFurnished") ?: false,
                            caretakerName = doc.getString("caretakerName") ?: "Caretaker",
                            caretakerPhone = doc.getString("caretakerPhone").orEmpty(),
                            isFeatured = doc.getBoolean("isFeatured") ?: false,
                            imageColor = doc.getLong("imageColor") ?: 0xFFA67C5B,
                            photoCount = (doc.getLong("photoCount") ?: 8L).toInt(),
                            photoData = doc.getString("photoData").orEmpty(),
                            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                            isUserAdded = doc.getBoolean("isUserAdded") ?: false,
                            ownerId = doc.getString("ownerId") ?: "",
                            isAvailable = doc.getBoolean("isAvailable") ?: true,
                        )
                    } catch (e: Exception) {
                        Log.e("CloudRepository", "Error parsing Firestore document", e)
                        null
                    }
                }
                trySend(cloudListings to (!snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()))
            }
        }

        awaitClose { listener.remove() }
    }

    /** Publishes only opted-in roommate preferences; disabling discovery removes the public profile. */
    suspend fun publishRoommateProfile(uid: String, preference: RoommatePreference, profile: UserProfile): Boolean = try {
        val ref = firestore.collection("roommate_profiles").document(uid)
        if (!preference.lookingForRoommate) {
            ref.delete().await()
        } else {
            ref.set(mapOf(
                "uid" to uid, "name" to profile.name, "campus" to profile.campus,
                "academicYear" to profile.lookingFor, "lookingForRoommate" to true,
                "roomSize" to preference.roomSize, "myGender" to preference.myGender,
                "roommateGender" to preference.roommateGender, "studyTime" to preference.studyTime,
                "noiseLevel" to preference.noiseLevel, "budgetSplit" to preference.budgetSplit,
                "maxShare" to preference.maxShare, "updatedAt" to System.currentTimeMillis(),
            )).await()
        }
        true
    } catch (e: Exception) {
        Log.e("CloudRepository", "Failed to publish roommate profile", e)
        false
    }

    suspend fun getRoommatePreference(uid: String): RoommatePreference? {
        val doc = firestore.collection("roommate_profiles").document(uid).get().await()
        if (!doc.exists() || doc.getBoolean("lookingForRoommate") != true) return null
        return RoommatePreference(
            lookingForRoommate = true,
            roomSize = (doc.getLong("roomSize") ?: 2L).toInt(),
            myGender = doc.getString("myGender") ?: "Prefer not to say",
            roommateGender = doc.getString("roommateGender") ?: "No preference",
            studyTime = doc.getString("studyTime") ?: "Flexible",
            noiseLevel = doc.getString("noiseLevel") ?: "Quiet room",
            budgetSplit = doc.getString("budgetSplit") ?: "Split equally",
            maxShare = (doc.getLong("maxShare") ?: 0L).toInt(),
        )
    }

    /** Real-time directory containing only students who opted in. */
    fun observeRoommateProfiles(): Flow<List<RoommateProfile>> = callbackFlow {
        val listener = firestore.collection("roommate_profiles")
            .whereEqualTo("lookingForRoommate", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CloudRepository", "Roommate discovery listener failed", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val profiles = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val uid = doc.getString("uid") ?: doc.id
                    val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    RoommateProfile(
                        uid = uid, name = name, campus = doc.getString("campus") ?: "",
                        academicYear = doc.getString("academicYear") ?: "",
                        roomSize = (doc.getLong("roomSize") ?: 2L).toInt(),
                        myGender = doc.getString("myGender") ?: "Prefer not to say",
                        roommateGender = doc.getString("roommateGender") ?: "No preference",
                        studyTime = doc.getString("studyTime") ?: "Flexible",
                        noiseLevel = doc.getString("noiseLevel") ?: "Quiet room",
                        budgetSplit = doc.getString("budgetSplit") ?: "Split equally",
                        maxShare = (doc.getLong("maxShare") ?: 0L).toInt(),
                        updatedAt = doc.getLong("updatedAt") ?: 0L,
                    )
                }
                trySend(profiles)
            }
        awaitClose { listener.remove() }
    }

    /** Writes a review to the shared cloud collection and refreshes the listing's aggregate rating. */
    suspend fun publishReview(review: Review, documentId: String, initialRating: Double, initialCount: Int): Boolean = try {
        val parent = accommodationsCollection.document(review.accommodationId.toString())
        parent.collection("reviews").document(documentId).set(mapOf(
            "studentName" to review.studentName, "rating" to review.rating,
            "comment" to review.comment, "createdAt" to review.createdAt,
            "uid" to (FirebaseAuth.getInstance().currentUser?.uid ?: ""),
        )).await()
        val allReviews = parent.collection("reviews").get().await().documents
        val ratings = allReviews.mapNotNull { it.getDouble("rating") }
        if (ratings.isNotEmpty()) {
            val listing = parent.get().await()
            val baselineCount = listing.getLong("legacyReviewCount")
                ?: (listing.getLong("reviewCount") ?: initialCount.toLong())
            val baselineRating = listing.getDouble("legacyRating")
                ?: (listing.getDouble("rating") ?: initialRating)
            val totalCount = baselineCount + ratings.size
            val weightedAverage = if (totalCount > 0) {
                ((baselineRating * baselineCount) + ratings.sum()) / totalCount
            } else ratings.average()
            val average = round(weightedAverage * 10.0) / 10.0
            parent.set(mapOf(
                "id" to review.accommodationId,
                "legacyReviewCount" to baselineCount,
                "legacyRating" to baselineRating,
                "rating" to average,
                "reviewCount" to totalCount,
            ), SetOptions.merge()).await()
        }
        true
    } catch (e: Exception) {
        Log.e("CloudRepository", "Failed to publish review to Firestore", e)
        false
    }

    /** Streams reviews from Firestore so each device displays the same submitted feedback. */
    fun observeCloudReviews(accommodationId: Long): Flow<List<Review>> = callbackFlow {
        val listener = accommodationsCollection.document(accommodationId.toString())
            .collection("reviews").orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CloudRepository", "Review listener failed for " + accommodationId, error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val remote = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val name = doc.getString("studentName") ?: return@mapNotNull null
                    val rating = doc.getDouble("rating") ?: return@mapNotNull null
                    Review(
                        id = stableReviewLocalId(doc.id), accommodationId = accommodationId,
                        studentName = name, rating = rating, comment = doc.getString("comment") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                    )
                }
                trySend(remote)
            }
        awaitClose { listener.remove() }
    }

    suspend fun deleteFromCloud(id: Long): Boolean = try {
        val matches = accommodationsCollection.whereEqualTo("id", id).get().await()
        for (doc in matches.documents) doc.reference.delete().await()
        accommodationsCollection.document(id.toString()).delete().await()
        true
    } catch (e: Exception) {
        Log.e("CloudRepository", "Failed to delete cloud listing $id", e)
        false
    }

    /**
     * Seeds initial listings to Firestore cloud database if remote collection is empty.
     */
    suspend fun seedCloudIfEmpty() {
        try {
            val snapshot = accommodationsCollection.limit(1).get().await()
            if (snapshot.isEmpty) {
                Log.d("CloudRepository", "Seeding initial accommodations to Firestore...")
                SeedData.accommodations.forEach { item ->
                    publishToCloud(item)
                }
            }
        } catch (e: Exception) {
            Log.e("CloudRepository", "Error checking/seeding Firestore cloud database", e)
        }
    }
}

/** Stable local Room key derived from a Firestore review document ID. */
internal fun stableReviewLocalId(documentId: String): Long =
    UUID.nameUUIDFromBytes(documentId.toByteArray(Charsets.UTF_8)).mostSignificantBits and Long.MAX_VALUE
