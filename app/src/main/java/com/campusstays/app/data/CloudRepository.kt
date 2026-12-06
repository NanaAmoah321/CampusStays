package com.campusstays.app.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Cloud Repository managing remote Firebase Firestore database operations.
 * Handles online listing uploads, real-time cloud data synchronization across devices,
 * and offline Room database caching.
 */
class CloudRepository(private val db: AppDatabase) {

    private val firestore = FirebaseFirestore.getInstance()
    private val accommodationsCollection = firestore.collection("accommodations")
    suspend fun accountRole(uid: String): String? =
        firestore.collection("account_roles").document(uid).get(com.google.firebase.firestore.Source.SERVER).await().getString("role")

    suspend fun createAccountRole(uid: String, role: String): String {
        val ref = firestore.collection("account_roles").document(uid)
        return firestore.runTransaction { tx ->
            val existing = tx.get(ref).getString("role")
            if (existing != null) existing else {
                tx.set(ref, mapOf("role" to role))
                role
            }
        }.await()
    }

    private val fcmTokensCollection = firestore.collection("fcm_tokens")

    /**
     * Persists the device's Firebase Cloud Messaging registration token to Firestore so the
     * backend can target this specific device (e.g. for per-student listing alerts).
     *
     * The document id is the token itself, which makes the write idempotent and lets the
     * backend de-duplicate devices automatically. Only the owning Firebase user (when signed in)
     * is recorded for auditability; the token itself is not tied to a campus topic.
     *
     * @param token Freshly issued FCM registration token reported by FirebaseMessagingService.
     * @param campus Optional campus name the student belongs to, used for server-side segmentation.
     * @return `true` when the token was successfully written to Firestore.
     */
    suspend fun saveFcmToken(token: String, campus: String? = null): Boolean {
        return try {
            val payload = hashMapOf(
                "token" to token,
                "uid" to (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"),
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
        val listener = accommodationsCollection.addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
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
                            caretakerPhone = doc.getString("caretakerPhone") ?: "024 000 0000",
                            isFeatured = doc.getBoolean("isFeatured") ?: false,
                            imageColor = doc.getLong("imageColor") ?: 0xFFA67C5B,
                            photoCount = (doc.getLong("photoCount") ?: 8L).toInt(),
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

    suspend fun deleteFromCloud(id: Long): Boolean = try {
        // Handle both deterministic documents and legacy random document IDs.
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
