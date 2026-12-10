package com.campusstays.app.data

import androidx.room.withTransaction
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlin.math.roundToInt

/** State representation of account role resolution process. */
sealed class RoleResolutionState {
    object Unauthenticated : RoleResolutionState()
    data class Resolved(val role: String) : RoleResolutionState()
    object MissingRole : RoleResolutionState()
    data class TemporarilyUnavailable(val cause: Exception) : RoleResolutionState()
}


/**
 * Repository layer serving as the single source of truth for the application.
 * Encapsulates access to Room DAOs and Firebase Cloud Firestore, providing reactive Flows to ViewModels.
 */
class Repository(private val db: AppDatabase) {
    private val accommodations = db.accommodationDao()
    private val profiles = db.profileDao()
    // MODIFICATION/ADDITION: Added ReviewDao reference for review database operations
    private val reviews = db.reviewDao()
    val cloudRepo = CloudRepository(db)
    
    // Connect requests between matched roommates, and the private phone numbers they unlock.
    val connectCloud = ConnectRequestsCloud()

    // Roommate Finder: preferences database access
    private val roommates = db.roommateDao()
    private val accountRoles = db.accountRoleCacheDao()

    /** Reactive stream of the signed-in student's roommate preferences. */
    val roommatePreference: Flow<RoommatePreference?> = roommates.observe()

    /** Live directory of students who opted into roommate discovery. */
    val roommateProfiles: Flow<List<RoommateProfile>> = cloudRepo.observeRoommateProfiles()

    /** Saves locally and publishes/removes the student's opt-in profile in Firestore. */
    suspend fun saveRoommatePreference(preference: RoommatePreference) {
        roommates.upsert(preference)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val profile = profiles.get() ?: UserProfile()
        cloudRepo.publishRoommateProfile(uid, preference, profile)
    }

    private suspend fun restoreRoommatePreference(uid: String) {
        try {
            val remote = cloudRepo.getRoommatePreference(uid)
            // An absent/uncached remote document must not erase locally saved preferences.
            if (remote != null) roommates.upsert(remote)
        } catch (_: Exception) {
            // Keep local preferences if the device is temporarily offline.
        }
    }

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
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeReviews(accommodationId: Long): Flow<List<Review>> =
        cloudRepo.observeCloudReviews(accommodationId)
            .onEach { remote -> if (remote.isNotEmpty()) reviews.upsertAllReviews(remote) }
            .flatMapLatest { reviews.observeReviewsForAccommodation(accommodationId) }

    /**
     * MODIFICATION/ADDITION: Saves a new student review into Room DB and automatically
     * recalculates and updates the accommodation's average rating score and total review count.
     */
    suspend fun addReview(review: Review): Long {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Sign in to submit a review")
        val documentId = uid + "_" + review.createdAt
        val sharedReview = review.copy(id = stableReviewLocalId(documentId))
        reviews.upsertReview(sharedReview)
        val listingBeforeReview = accommodations.getById(review.accommodationId)
        cloudRepo.publishReview(
            sharedReview,
            documentId,
            listingBeforeReview?.rating ?: 0.0,
            listingBeforeReview?.reviewCount ?: 0,
        )
        val allReviews = reviews.getReviewsForAccommodation(review.accommodationId)
        val newCount = allReviews.size
        val avgRating = if (newCount > 0) {
            kotlin.math.round(allReviews.map { it.rating }.average() * 10.0) / 10.0
        } else 5.0
        accommodations.updateRatingAndCount(review.accommodationId, avgRating, newCount)
        return sharedReview.id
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
    suspend fun resolveRole(): RoleResolutionState {
        val authUser = FirebaseAuth.getInstance().currentUser
            ?: return RoleResolutionState.Unauthenticated
        val uid = authUser.uid
        val p = profiles.get()

        // First use a role previously verified for this exact Firebase UID.
        val cachedRole = accountRoles.get(uid)?.role
            ?.takeIf { it in listOf("student", "caretaker") }
            ?: p?.takeIf {
                it.accountUid == uid && it.role in listOf("student", "caretaker")
            }?.role

        if (cachedRole != null) {
            accountRoles.upsert(AccountRoleCache(uid = uid, role = cachedRole))
            val activeProfile = p?.takeIf { it.accountUid == uid } ?: UserProfile(
                id = 1,
                name = authUser.displayName?.takeIf { it.isNotBlank() }
                    ?: authUser.email?.substringBefore("@")?.replaceFirstChar { it.titlecase() }
                    ?: "Student",
                email = authUser.email.orEmpty(),
            )
            if (activeProfile.accountUid != uid || activeProfile.role != cachedRole) {
                profiles.upsert(
                    activeProfile.copy(
                        role = cachedRole,
                        accountUid = uid,
                        isOnboarded = true,
                        newListingAlerts = cachedRole == "student",
                    )
                )
            }
            return RoleResolutionState.Resolved(cachedRole)
        }

        // No trusted local role exists. Ask Firestore; a network/cache failure is not NotFound.
        return when (val result = cloudRepo.fetchAccountRole(uid)) {
            is AccountRoleResult.Found -> {
                val role = result.role
                accountRoles.upsert(AccountRoleCache(uid = uid, role = role))
                val baseProfile = p?.takeIf { it.accountUid == uid } ?: UserProfile(
                    id = 1,
                    name = authUser.displayName?.takeIf { it.isNotBlank() }
                        ?: authUser.email?.substringBefore("@")?.replaceFirstChar { it.titlecase() }
                        ?: "Student",
                    email = authUser.email.orEmpty(),
                )
                profiles.upsert(
                    baseProfile.copy(
                        role = role,
                        accountUid = uid,
                        isOnboarded = true,
                        newListingAlerts = role == "student",
                    )
                )
                RoleResolutionState.Resolved(role)
            }
            is AccountRoleResult.NotFound -> RoleResolutionState.MissingRole
            is AccountRoleResult.Error -> {
                val profileRole = p?.takeIf {
                    it.accountUid == uid && it.role in listOf("student", "caretaker")
                }?.role
                if (profileRole != null) {
                    accountRoles.upsert(AccountRoleCache(uid = uid, role = profileRole))
                    RoleResolutionState.Resolved(profileRole)
                } else {
                    RoleResolutionState.TemporarilyUnavailable(result.cause)
                }
            }
        }
    }

    /** Refresh authoritative role and non-critical account data after the dashboard is available. */
    suspend fun refreshSignedInAccountData() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // Verify a cached role in the background; never delay the initial offline dashboard.
        when (val remoteRole = cloudRepo.fetchAccountRole(uid)) {
            is AccountRoleResult.Found -> {
                accountRoles.upsert(AccountRoleCache(uid = uid, role = remoteRole.role))
                profiles.get()?.takeIf { it.accountUid == uid }?.let { current ->
                    if (current.role != remoteRole.role) {
                        profiles.upsert(
                            current.copy(
                                role = remoteRole.role,
                                newListingAlerts = remoteRole.role == "student"
                            )
                        )
                    }
                }
            }
            is AccountRoleResult.NotFound,
            is AccountRoleResult.Error -> Unit // Keep the previously verified local role.
        }

        restoreRoommatePreference(uid)
        val profile = profiles.get()?.takeIf { it.accountUid == uid } ?: return
        // Copy the registered phone number to private_contacts (readable only by accepted connections).
        connectCloud.syncPrivateContact(profile)
        if (profile.role == "caretaker") {
            reconcileOwnedContacts()
            retryPending()
        }
        syncRoommateProfileIfOptedIn(profile)
    }

    /** Publish an opted-in roommate card independently of local profile persistence. */
    suspend fun syncRoommateProfileIfOptedIn(profile: UserProfile) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (profile.accountUid != uid) return
        val preference = roommates.get() ?: return
        if (preference.lookingForRoommate) {
            cloudRepo.publishRoommateProfile(uid, preference, profile)
        }
    }

    suspend fun chooseRole(role: String): RoleCreationResult {
        require(role in listOf("student", "caretaker"))
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("User must be authenticated")
        val result = cloudRepo.safeCreateAccountRole(uid, role)
        when (result) {
            is RoleCreationResult.Success -> {
                accountRoles.upsert(AccountRoleCache(uid = uid, role = role))
                val p = profiles.get()?.takeIf { it.accountUid == uid } ?: UserProfile(id = 1)
                profiles.upsert(p.copy(role = role, accountUid = uid, isOnboarded = true, newListingAlerts = role == "student"))
            }
            is RoleCreationResult.AlreadyExists -> {
                accountRoles.upsert(AccountRoleCache(uid = uid, role = result.existingRole))
                val p = profiles.get()?.takeIf { it.accountUid == uid } ?: UserProfile(id = 1)
                profiles.upsert(p.copy(role = result.existingRole, accountUid = uid, isOnboarded = true, newListingAlerts = result.existingRole == "student"))
            }
            is RoleCreationResult.Failure -> {
                // Do not pretend success; return failure to UI for retry option
            }
        }
        return result
    }


    private suspend fun canManage(): Boolean {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return false
        val p = profiles.get() ?: return false
        return p.accountUid == uid && p.role == "caretaker"
    }

    suspend fun add(accommodation: Accommodation): Long {
        check(canManage()) { "Caretaker account required" }
        // Generate a cross-device ID instead of relying on per-device SQLite row numbers.
        val stableId = if (accommodation.id != 0L) accommodation.id else System.currentTimeMillis() * 1000 + (0..999).random()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Sign in to publish")
        val owner = profiles.get()?.takeIf { it.accountUid == uid && it.role == "caretaker" } ?: error("Caretaker profile required")
        val contact = owner.phone.filter { it in '0'..'9' }
        require(contact.length == 10 && owner.name.isNotBlank()) { "Set your profile name and phone first" }
        require(accommodation.photoData.length <= 400000) { "Photo is too large" }
        val listing = accommodation.copy(id = stableId, isUserAdded = true, syncState = 1, ownerId = uid, caretakerName = owner.name.trim(), caretakerPhone = contact)
        accommodations.upsert(listing)
        if (cloudRepo.publishToCloud(listing) != null) {
            accommodations.upsert(listing.copy(syncState = 2))
        }
        return stableId
    }

    suspend fun updateListing(id: Long, price: Int, description: String, phone: String, available: Boolean, photoData: String? = null) {
        if (!canManage()) return
        val listing = accommodations.getById(id) ?: return
        if (!listing.isUserAdded || listing.ownerId.isBlank() || listing.ownerId != FirebaseAuth.getInstance().currentUser?.uid) return
        val owner = profiles.get()?.takeIf { it.accountUid == listing.ownerId && it.role == "caretaker" } ?: return
        val contact = owner.phone.filter { it in '0'..'9' }
        val photo = photoData ?: listing.photoData
        require(photo.length <= 400000) { "Photo is too large" }
        val updated = listing.copy(pricePerYear = price, description = description,
            caretakerName = owner.name.trim().ifBlank { listing.caretakerName },
            caretakerPhone = contact.takeIf { it.length == 10 } ?: listing.caretakerPhone,
            photoData = photo, photoCount = 1, isAvailable = available, syncState = 1)
        accommodations.upsert(updated)
        if (cloudRepo.publishToCloud(updated) != null) accommodations.upsert(updated.copy(syncState = 2))
    }

    /** Deletes an accommodation listing from the database. */
    suspend fun delete(id: Long) {
        if (!canManage()) return
        val listing = accommodations.getById(id) ?: return
        if (!listing.isUserAdded || listing.ownerId.isBlank() || listing.ownerId != FirebaseAuth.getInstance().currentUser?.uid) return
        if (!listing.isUserAdded) {
            accommodations.delete(id)
            return
        }
        accommodations.upsert(listing.copy(syncState = 3))
        if (cloudRepo.deleteFromCloud(id)) accommodations.delete(id)
    }

    /** Merge cloud listings into Room, preserving per-device saved state and local photo references. */
    suspend fun syncFromCloud(onNewListing: (Accommodation) -> Unit = {}) {
        val seen = mutableSetOf<Long>()
        var initialized = false
        // Start with a complete server snapshot so an empty offline cache cannot
        // accidentally be interpreted as a deletion of all local listings.
        cloudRepo.observeCloudAccommodations().collect { (remote, isServerSnapshot) ->
            for (listing in remote) {
                if (listing.id <= 0L) continue
                val local = accommodations.getById(listing.id)
                // Review aggregate-only documents for bundled listings should update their rating
                // without replacing the locally bundled listing details and drawable references.
                if (!listing.isUserAdded) {
                    if (local != null && listing.reviewCount > 0) {
                        accommodations.updateRatingAndCount(listing.id, listing.rating, listing.reviewCount)
                    }
                    continue
                }
                // User-created listings are merged from Firestore while preserving device-local bookmarks/photos.
                if (local?.syncState == 1 || local?.syncState == 3) continue
                accommodations.upsert(listing.copy(
                    isSaved = local?.isSaved ?: false,
                    imageRes = local?.imageRes ?: 0,
                    syncState = 2,
                ))
            }
            if (isServerSnapshot) {
                val remoteIds = remote.filter { it.isUserAdded }.map { it.id }.toSet()
                val profile = profiles.get()
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (initialized && uid != null && profile?.newListingAlerts == true && profile.role == "student" && profile.accountUid == uid) {
                    remote.filter { it.id > 0 && it.id !in seen && it.isUserAdded &&
                        it.isAvailable && it.ownerId.isNotBlank() && it.ownerId != uid &&
                        it.campus.equals(profile.campus, ignoreCase = true) }
                        .forEach { onNewListing(it) }
                }
                seen.addAll(remoteIds)
                initialized = true
                for (id in accommodations.getSyncedIds()) {
                    if (id !in remoteIds) accommodations.delete(id)
                }
                reconcileOwnedContacts()
                retryPending()
            }
        }
    }

    /** Reconcile only listings belonging to the currently authenticated caretaker. */
    private suspend fun reconcileOwnedContacts() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val owner = profiles.get()?.takeIf { it.accountUid == uid && it.role == "caretaker" } ?: return
        val phone = owner.phone.filter { it in '0'..'9' }
        if (owner.name.isNotBlank() && phone.length == 10 && phone != "0240000000") {
            accommodations.updateOwnedContacts(uid, owner.name.trim(), phone)
        }
    }

    /** Retry queued writes after reconnect, using deterministic Firestore IDs. */
    suspend fun retryPending() {
        for (item in accommodations.getPending()) {
            if (item.ownerId.isBlank() || item.ownerId != FirebaseAuth.getInstance().currentUser?.uid) continue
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

    /** Persist profile details locally; cloud publication is deliberately a separate background operation. */
    suspend fun saveProfile(profile: UserProfile) {
        val user = FirebaseAuth.getInstance().currentUser
        val updated = if (user != null && profile.accountUid == user.uid) profile.copy(email = user.email ?: profile.email) else profile
        db.withTransaction {
            profiles.upsert(updated)
            if (user != null && updated.accountUid == user.uid && updated.role == "caretaker" && updated.phone.length == 10 && updated.phone.all { it in '0'..'9' }) {
                accommodations.updateOwnedContacts(user.uid, updated.name.trim(), updated.phone)
            }
        }
    }

    /** Resets the saved bookmarks, signs out of Firebase, and clears the profile onboarding status. */
    suspend fun logOut() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
        accommodations.clearSaved()
        profiles.upsert(UserProfile(id = 1, isOnboarded = false))
        roommates.upsert(RoommatePreference())
    }

    /** Reconcile bundled listings on every launch, keeping local identities and student data. */
    suspend fun seedIfEmpty() = db.withTransaction {
        val existing = accommodations.getBuiltIn()
        val freshInstall = accommodations.count() == 0
        val activeIds = mutableSetOf<Long>()
        val seedIds = mutableMapOf<String, Long>()
        for (seed in SeedData.accommodations) {
            val local = existing.firstOrNull {
                it.name.equals(seed.name, ignoreCase = true) && it.campus == seed.campus
            }
            val id = if (local == null) {
                accommodations.insert(seed)
            } else {
                accommodations.upsert(seed.copy(
                    id = local.id,
                    isSaved = local.isSaved,
                    rating = local.rating,
                    reviewCount = local.reviewCount,
                    createdAt = local.createdAt,
                    syncState = 0,
                ))
                local.id
            }
            activeIds.add(id)
            seedIds[seed.name] = id
        }
        // Retire obsolete samples from discovery, but retain their IDs, bookmarks and reviews.
        for (old in existing) {
            if (old.id !in activeIds) accommodations.retireBuiltIn(old.id)
        }
        if (profiles.get() == null) profiles.upsert(UserProfile(isOnboarded = false))
        // Seed reviews only on a fresh install; resolve IDs by hostel name, never row position.
        if (freshInstall && reviews.count() == 0) {
            val names = mapOf(
                1L to "Pentagon Hostels (Block A & B)",
                6L to "Gaza Hostel (Ayeduase)",
                8L to "Academic City Students Hostel",
            )
            reviews.insertAll(SeedData.reviews.mapNotNull { review ->
                seedIds[names[review.accommodationId]]?.let { review.copy(accommodationId = it) }
            })
        }
    }
}
