package com.campusstays.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campusstays.app.CampusStaysApp
import com.campusstays.app.data.Accommodation
import com.campusstays.app.data.Repository
import com.campusstays.app.data.UserProfile
import com.campusstays.app.data.RoleResolutionState
import com.campusstays.app.data.RoleCreationResult
import com.campusstays.app.data.AccountRoleResult

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.campusstays.app.data.Review
import com.campusstays.app.data.RoommatePreference
import com.campusstays.app.data.RoommateProfile
import com.campusstays.app.data.ConnectRequest
import com.campusstays.app.data.ConnectStatus
import com.campusstays.app.data.Connection
import com.campusstays.app.data.ConnectionState
import com.campusstays.app.data.RequestWithProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Enumeration of available housing facilities/amenities.
 */
enum class Facility(val label: String) {
    WIFI("Wi-Fi"), WATER("Running water"), BATHROOM("Own bathroom"),
    SECURITY("Security"), KITCHEN("Kitchen"), FURNISHED("Furnished");

    /** Helper method to check if an accommodation possesses this facility. */
    fun isIn(a: Accommodation): Boolean = when (this) {
        WIFI -> a.hasWifi
        WATER -> a.hasWater
        BATHROOM -> a.hasOwnBathroom
        SECURITY -> a.hasSecurity
        KITCHEN -> a.hasKitchen
        FURNISHED -> a.isFurnished
    }
}

/**
 * Sorting options for search and recommendation results.
 */
enum class SortOption(val label: String) {
    RECOMMENDED("Recommended"),
    RATING("Top Rated"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
    WALKING_DISTANCE("Closest Walk"),
}

const val PRICE_MIN = 1000
const val PRICE_MAX = 15000

/**
 * Data class representing current filter parameters.
 */
data class Filters(
    val query: String = "",
    val campus: String? = null,
    val types: Set<String> = emptySet(),
    val minPrice: Int = PRICE_MIN,
    val maxPrice: Int = PRICE_MAX,
    val maxWalkMinutes: Int? = null,
    val facilities: Set<Facility> = emptySet(),
    val amenityTags: Set<String> = emptySet(),
    val sortBy: SortOption = SortOption.RECOMMENDED,
) {
    /** Checks if a given accommodation satisfies the current filter constraints. */
    fun matches(a: Accommodation): Boolean {
        val q = query.trim()
        if (q.isNotEmpty() && !a.name.contains(q, true) && !a.location.contains(q, true) &&
            !a.type.contains(q, true) && !a.campus.contains(q, true)
        ) return false
        if (campus != null && !a.campus.equals(campus, ignoreCase = true)) return false
        if (types.isNotEmpty() && a.type !in types) return false
        if (a.pricePerYear !in minPrice..maxPrice) return false
        if (maxWalkMinutes != null && a.walkMinutes > maxWalkMinutes) return false
        if (!facilities.all { it.isIn(a) }) return false

        for (tag in amenityTags) {
            val matchesTag = when (tag) {
                "Wi-Fi" -> a.hasWifi
                "Self-Contained" -> a.hasOwnBathroom || a.occupancy.contains("own bath", true)
                "Generator / Power" -> a.hasPower
                "Under GH₵ 5,000" -> a.pricePerYear < 5000
                "Single Room" -> a.occupancy.contains("Single", true) || a.type.equals("Studio", true)
                else -> true
            }
            if (!matchesTag) return false
        }
        return true
    }

    /** Returns count of active filter parameters to display badge indicators. */
    val activeCount: Int
        get() = (if (campus != null) 1 else 0) +
            (if (types.isNotEmpty()) 1 else 0) +
            (if (minPrice != PRICE_MIN || maxPrice != PRICE_MAX) 1 else 0) +
            (if (maxWalkMinutes != null) 1 else 0) + facilities.size + amenityTags.size
}

/**
 * Central ViewModel managing application state, state flows, and business logic
 * for recommendations, filtering, sorting, bookmarks, and student profile updates.
 */
class AppViewModel(private val repo: Repository) : ViewModel() {

    /** All accommodations in database. */
    val all: StateFlow<List<Accommodation>> =
        repo.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bookmarked/saved accommodations. */
    val saved: StateFlow<List<Accommodation>> =
        repo.saved.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleAmenityTag(tag: String) {
        val current = _filters.value.amenityTags
        val updated = if (tag in current) current - tag else current + tag
        _filters.value = _filters.value.copy(amenityTags = updated)
    }

    /** Active student profile. */
    val profile: StateFlow<UserProfile> =
        repo.profile.map { it ?: UserProfile() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UserProfile())
    
    /** Roommate Finder preferences. */
    val roommatePreference: StateFlow<RoommatePreference> =
        repo.roommatePreference.map { it ?: RoommatePreference() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, RoommatePreference())

    /** Students appear only when both sides' saved preferences accept one another. */
    val roommateMatches: StateFlow<List<RoommateProfile>> =
        combine(repo.roommateProfiles, roommatePreference, profile) { candidates, mine, me ->
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            candidates.filter { candidate ->
                candidate.uid != uid && mine.lookingForRoommate &&
                    candidate.campus.equals(me.campus, ignoreCase = true) &&
                    candidate.roomSize == mine.roomSize &&
                    acceptsGender(mine.roommateGender, candidate.myGender) &&
                    acceptsGender(candidate.roommateGender, mine.myGender) &&
                    (mine.studyTime == "Flexible" || candidate.studyTime == "Flexible" || mine.studyTime == candidate.studyTime) &&
                    mine.noiseLevel == candidate.noiseLevel &&
                    mine.budgetSplit == candidate.budgetSplit
            }.sortedByDescending { it.updatedAt }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Updates and saves roommate preferences. */
    fun updateRoommatePreference(change: (RoommatePreference) -> RoommatePreference) {
        viewModelScope.launch { repo.saveRoommatePreference(change(roommatePreference.value)) }
    }

        // ---------------- Connect requests ----------------

    private val connectCloud = repo.connectCloud

    /** The signed-in student's uid; updates on sign-in and sign-out. */
    private val myUid: StateFlow<String?> = connectCloud.observeAuthUid()
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)

    /** Opted-in public roommate profiles, used to show who sent a request. */
    private val roommateDirectory: StateFlow<List<RoommateProfile>> =
        repo.roommateProfiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Requests other students sent me: watches the cloud for receiverUid == my uid. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val incomingRequests: StateFlow<List<ConnectRequest>> = myUid
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else connectCloud.observeIncoming(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Requests I sent: watches the cloud for senderUid == my uid. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val outgoingRequests: StateFlow<List<ConnectRequest>> = myUid
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else connectCloud.observeOutgoing(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** For each other student's uid, which connect button their card should show. */
    val connectionStates: StateFlow<Map<String, ConnectionState>> =
        combine(incomingRequests, outgoingRequests) { incoming, outgoing ->
            val states = mutableMapOf<String, ConnectionState>()
            outgoing.forEach { request ->
                states[request.receiverUid] =
                    if (request.status == ConnectStatus.ACCEPTED) ConnectionState.Connected
                    else ConnectionState.RequestSent // pending and declined look the same to the sender
            }
            incoming.forEach { request ->
                if (states[request.senderUid] == ConnectionState.Connected) return@forEach
                states[request.senderUid] =
                    if (request.status == ConnectStatus.ACCEPTED) ConnectionState.Connected
                    else ConnectionState.Incoming(request)
            }
            states.toMap()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Pending requests waiting for my answer, newest first, with the sender's public profile. */
    val pendingRequests: StateFlow<List<RequestWithProfile>> =
        combine(incomingRequests, roommateDirectory) { incoming, directory ->
            incoming.filter { it.status == ConnectStatus.PENDING }
                .sortedByDescending { it.createdAt }
                .map { request -> RequestWithProfile(request, directory.firstOrNull { it.uid == request.senderUid }) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Number shown on the Profile tab badge. */
    val pendingRequestCount: StateFlow<Int> =
        incomingRequests.map { list -> list.count { it.status == ConnectStatus.PENDING } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Students I'm connected with (an accepted request in either direction). */
    val connections: StateFlow<List<Connection>> =
        combine(incomingRequests, outgoingRequests, roommateDirectory) { incoming, outgoing, directory ->
            val uids = (outgoing.filter { it.status == ConnectStatus.ACCEPTED }.map { it.receiverUid } +
                incoming.filter { it.status == ConnectStatus.ACCEPTED }.map { it.senderUid }).distinct()
            uids.map { uid -> Connection(uid, directory.firstOrNull { it.uid == uid }) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _sendingTo = MutableStateFlow<Set<String>>(emptySet())
    /** uids with a request currently being sent, so the button can't be tapped twice. */
    val sendingTo: StateFlow<Set<String>> = _sendingTo.asStateFlow()

    private val _connectMessage = MutableStateFlow<String?>(null)
    /** One-off error message for the connect feature, shown as a Toast. */
    val connectMessage: StateFlow<String?> = _connectMessage.asStateFlow()
    fun clearConnectMessage() { _connectMessage.value = null }

    /** Sends a connect request. If they already sent me one, accepts theirs instead of creating a second. */
    fun sendConnectRequest(otherUid: String) {
        val uid = myUid.value ?: return
        if (otherUid == uid || otherUid in _sendingTo.value) return
        val state = connectionStates.value[otherUid] ?: ConnectionState.None
        _sendingTo.value = _sendingTo.value + otherUid
        viewModelScope.launch {
            try {
                when (state) {
                    is ConnectionState.Incoming -> connectCloud.respond(state.request.id, accept = true)
                    ConnectionState.None -> connectCloud.send(uid, otherUid)
                    else -> Unit
                }
            } catch (e: Exception) {
                Log.e("ConnectRequests", "Failed to send connect request", e)
                _connectMessage.value = "Couldn't send the request. Check your connection and try again."
            } finally {
                _sendingTo.value = _sendingTo.value - otherUid
            }
        }
    }

    /** Accepts or declines a request I received. */
    fun respondToRequest(request: ConnectRequest, accept: Boolean) {
        viewModelScope.launch {
            try {
                connectCloud.respond(request.id, accept)
            } catch (e: Exception) {
                Log.e("ConnectRequests", "Failed to respond to connect request", e)
                _connectMessage.value = "Couldn't update the request. Check your connection and try again."
            }
        }
    }

    /** Phone number of a connected student: "" if none saved, null if it couldn't be read. */
    suspend fun loadContactPhone(otherUid: String): String? = connectCloud.fetchPhone(otherUid)

    // ---------------- End of connect requests ----------------
    
    private val _filters = MutableStateFlow(Filters())
    val filters: StateFlow<Filters> = _filters.asStateFlow()

    private val _compareList = MutableStateFlow<List<Long>>(emptyList())
    /** List of accommodation IDs selected for side-by-side comparison (max 3 items). */
    val compareList: StateFlow<List<Long>> = _compareList.asStateFlow()

    /** Toggles accommodation selection for comparison. Enforces maximum of 3 selected items. */
    fun toggleCompare(id: Long) {
        val current = _compareList.value
        if (id in current) {
            _compareList.value = current - id
        } else if (current.size < 3) {
            _compareList.value = current + id
        }
    }

    /** Clears all selected accommodations from comparison list. */
    fun clearCompare() {
        _compareList.value = emptyList()
    }

    /**
     * Calculates a dynamic recommendation match score percentage (55% - 99%)
     * based on student profile preferences (campus, budget, walk distance, housing type).
     */
    fun calculateMatchScore(a: Accommodation, p: UserProfile): Int {
        var score = 45
        if (a.campus.equals(p.campus, ignoreCase = true)) score += 25
        if (a.type.equals(p.preferredType, ignoreCase = true)) score += 15
        if (a.pricePerYear <= p.maxBudget) score += 10
        if (a.walkMinutes <= p.maxWalkMinutes) score += 5
        return score.coerceIn(55, 99)
    }

    /**
     * Recommended accommodations ranked by match score for the active student profile.
     */
    val recommended: StateFlow<List<Pair<Accommodation, Int>>> =
        combine(repo.all, profile) { list, p ->
            list.filter { it.isAvailable && it.syncState != 3 }.map { a -> a to calculateMatchScore(a, p) }
                .sortedByDescending { it.second }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Filtered and sorted list of accommodations matching current search query and filters.
     */
    val results: StateFlow<List<Accommodation>> =
        combine(repo.all, _filters, profile) { list, f, p ->
            val filtered = list.filter { it.isAvailable && it.syncState != 3 }.filter(f::matches)
            when (f.sortBy) {
                SortOption.RECOMMENDED -> filtered.sortedByDescending { calculateMatchScore(it, p) }
                SortOption.RATING -> filtered.sortedByDescending { it.rating }
                SortOption.PRICE_LOW -> filtered.sortedBy { it.pricePerYear }
                SortOption.PRICE_HIGH -> filtered.sortedByDescending { it.pricePerYear }
                SortOption.WALKING_DISTANCE -> filtered.sortedBy { it.walkMinutes }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Retrieves an accommodation Flow by ID. */
    fun accommodation(id: Long): Flow<Accommodation?> = repo.byId(id)

    /** Updates active filter settings. */
    fun setFilters(filters: Filters) { _filters.value = filters }

    /** Updates search query. */
    fun setQuery(query: String) { _filters.value = _filters.value.copy(query = query) }

    /** Updates sorting order. */
    fun setSortBy(sortBy: SortOption) { _filters.value = _filters.value.copy(sortBy = sortBy) }

    /** Resets filters to default state. */
    fun resetFilters() { _filters.value = Filters() }

    /** Toggles bookmark status for an accommodation. */
    fun toggleSaved(a: Accommodation) {
        viewModelScope.launch { repo.setSaved(a.id, !a.isSaved) }
    }

    /** Updates student profile properties in Room DB. */
    fun updateProfile(change: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            val updated = change(profile.value)
            repo.saveProfile(updated)
            if (updated.role == "caretaker") runCatching { repo.retryPending() }
            runCatching { repo.syncRoommateProfileIfOptedIn(updated) }
                .onFailure { Log.e("CampusStaysAuth", "Background roommate profile sync failed", it) }
            // Keep the private phone copy (shared only with accepted connections) up to date.
            runCatching { repo.connectCloud.syncPrivateContact(updated) }
        }
    }

    /** Fetches the active student profile synchronously from Room DB off the main thread. */
    suspend fun getProfile(): UserProfile? = repo.getProfile()

    /** Directly persists user profile to Room DB off the main thread. */
    suspend fun saveProfile(userProfile: UserProfile) {
        repo.saveProfile(userProfile)
    }

    /** Adds a new accommodation listing to Room DB. */
    fun addListing(a: Accommodation) {
        viewModelScope.launch { repo.add(a) }
    }

    suspend fun resolveRole(): RoleResolutionState {
        val result = repo.resolveRole()
        if (result is RoleResolutionState.Resolved) {
            // Restore roommate data after the role has already allowed navigation.
            viewModelScope.launch {
                runCatching { repo.refreshSignedInAccountData() }
                    .onFailure { Log.e("CampusStaysAuth", "Background account data refresh failed", it) }
            }
        }
        return result
    }
    suspend fun chooseRole(role: String): RoleCreationResult = repo.chooseRole(role)


    fun ownsListing(a: Accommodation): Boolean = profile.value.role == "caretaker" && profile.value.accountUid == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid && a.isUserAdded && a.ownerId.isNotBlank() && a.ownerId == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid

    fun updateListing(a: Accommodation, price: Int, description: String, phone: String, available: Boolean, photoData: String? = null) {
        viewModelScope.launch { repo.updateListing(a.id, price, description, phone, available, photoData) }
    }

    /** Deletes an accommodation listing from Room DB. */
    fun deleteListing(id: Long) {
        viewModelScope.launch { repo.delete(id) }
    }

    /** Logs out and resets profile state. */
    fun logOut() {
        viewModelScope.launch { repo.logOut() }
    }

    companion object {
        /** ViewModel Factory using Application Repository. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampusStaysApp
                AppViewModel(app.repository)
            }
        }
    }
    /**
     * MODIFICATION/ADDITION: Observes student reviews Flow stream for a specified accommodation ID.
     */
    fun reviews(accommodationId: Long): Flow<List<Review>> =
        repo.observeReviews(accommodationId)

    /**
     * MODIFICATION/ADDITION: Saves a new student review to Room DB and updates accommodation rating.
     */
    fun addReview(accommodationId: Long, studentName: String, rating: Double, comment: String) {
        viewModelScope.launch {
            val review = Review(
                accommodationId = accommodationId,
                studentName = studentName.trim().ifEmpty { "Student" },
                rating = rating,
                comment = comment.trim(),
                createdAt = System.currentTimeMillis()
            )
            repo.addReview(review)
        }
    }
}




private fun acceptsGender(preference: String, otherGender: String): Boolean =
    preference == "No preference" || (otherGender != "Prefer not to say" && preference == otherGender)
