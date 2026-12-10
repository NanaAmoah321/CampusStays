package com.campusstays.app.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Status values stored in each connect_requests document. */
object ConnectStatus {
    const val PENDING = "pending"
    const val ACCEPTED = "accepted"
    const val DECLINED = "declined"
}

/** One connect request between two students, stored at connect_requests/{senderUid_receiverUid}. */
data class ConnectRequest(
    val id: String,
    val senderUid: String,
    val receiverUid: String,
    val status: String,
    val createdAt: Long,
)

/** How the signed-in student is connected to another student, used to pick which button a card shows. */
sealed class ConnectionState {
    /** No request in either direction. */
    object None : ConnectionState()

    /** I sent a request. Shown the same way whether it is pending or was declined. */
    object RequestSent : ConnectionState()

    /** They sent me a request that I haven't accepted (pending, or declined earlier). */
    data class Incoming(val request: ConnectRequest) : ConnectionState()

    /** A request between us was accepted, so contact details are unlocked. */
    object Connected : ConnectionState()
}

/** A pending request together with the sender's public roommate profile (null if they've since opted out). */
data class RequestWithProfile(val request: ConnectRequest, val profile: RoommateProfile?)

/** An accepted connection together with the other student's public roommate profile, if available. */
data class Connection(val otherUid: String, val profile: RoommateProfile?)

/** Document ID for a request. Using both uids means one request per direction per pair, never duplicates. */
fun connectRequestId(senderUid: String, receiverUid: String): String = senderUid + "_" + receiverUid

/**
 * Firestore access for connect requests and the private phone numbers they unlock.
 *
 * Phone numbers live in private_contacts/{uid}, never in the public roommate_profiles collection.
 * The Firestore security rules only allow reading another student's private_contacts document when
 * an accepted connect request exists between the two students.
 */
class ConnectRequestsCloud {

    private val firestore = FirebaseFirestore.getInstance()
    private val requests = firestore.collection("connect_requests")
    private val contacts = firestore.collection("private_contacts")

    /** Emits the signed-in user's uid, and a new value whenever they sign in or out. */
    fun observeAuthUid(): Flow<String?> = callbackFlow {
        val auth = FirebaseAuth.getInstance()
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /** Requests where [field] equals [uid], plus whether the snapshot came from the server rather than the cache. */
    private fun observeWhere(field: String, uid: String): Flow<Pair<List<ConnectRequest>, Boolean>> = callbackFlow {
        val listener = requests.whereEqualTo(field, uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Connect request listener failed ($field)", error)
                    trySend(emptyList<ConnectRequest>() to false)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val list = snapshot.documents.mapNotNull { doc ->
                    val sender = doc.getString("senderUid") ?: return@mapNotNull null
                    val receiver = doc.getString("receiverUid") ?: return@mapNotNull null
                    ConnectRequest(
                        id = doc.id,
                        senderUid = sender,
                        receiverUid = receiver,
                        status = doc.getString("status") ?: ConnectStatus.PENDING,
                        createdAt = doc.getLong("createdAt") ?: 0L,
                    )
                }
                trySend(list to !snapshot.metadata.isFromCache)
            }
        awaitClose { listener.remove() }
    }

    /** Requests other students sent to me (same pattern roommateMatches uses to watch the cloud). */
    fun observeIncoming(uid: String): Flow<List<ConnectRequest>> =
        observeWhere("receiverUid", uid).map { it.first }.distinctUntilChanged()

    /** Requests I sent to other students. */
    fun observeOutgoing(uid: String): Flow<List<ConnectRequest>> =
        observeWhere("senderUid", uid).map { it.first }.distinctUntilChanged()

    /** Creates a pending request from [senderUid] to [receiverUid]. */
    suspend fun send(senderUid: String, receiverUid: String) {
        requests.document(connectRequestId(senderUid, receiverUid)).set(
            mapOf(
                "senderUid" to senderUid,
                "receiverUid" to receiverUid,
                "status" to ConnectStatus.PENDING,
                "createdAt" to System.currentTimeMillis(),
            )
        ).await()
    }

    /** Accepts or declines a request. Only the receiver is allowed to do this by the security rules. */
    suspend fun respond(requestId: String, accept: Boolean) {
        requests.document(requestId).update(
            mapOf(
                "status" to if (accept) ConnectStatus.ACCEPTED else ConnectStatus.DECLINED,
                "respondedAt" to System.currentTimeMillis(),
            )
        ).await()
    }

    /**
     * Reads another student's phone number. Returns "" when they have no number saved,
     * and null when it couldn't be read (offline, or the rules haven't seen the acceptance yet).
     */
    suspend fun fetchPhone(otherUid: String): String? = try {
        val doc = contacts.document(otherUid).get().await()
        doc.getString("phone").orEmpty()
    } catch (e: Exception) {
        Log.w(TAG, "Could not read contact for $otherUid", e)
        null
    }

    /**
     * Copies the phone number the student registered with into private_contacts/{uid}.
     * Skips caretakers and blank numbers, so a new device with no local number never erases the cloud copy.
     */
    suspend fun syncPrivateContact(profile: UserProfile) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (profile.accountUid != uid || profile.role != "student") return
        val phone = profile.phone.filter { it in '0'..'9' }
        if (phone.length != 10) return
        try {
            contacts.document(uid).set(
                mapOf("phone" to phone, "updatedAt" to System.currentTimeMillis())
            ).await()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save private contact", e)
        }
    }

    /**
     * Runs for the life of the app and calls [onNew] when a new pending request arrives for whoever is signed in.
     * Requests that already existed before the first server snapshot are not announced again.
     */
    suspend fun watchNewIncomingRequests(onNew: (ConnectRequest) -> Unit) {
        observeAuthUid().collectLatest { uid ->
            if (uid == null) return@collectLatest
            val seen = mutableSetOf<String>()
            var initialized = false
            observeWhere("receiverUid", uid).collect { (list, fromServer) ->
                val pending = list.filter { it.status == ConnectStatus.PENDING }
                if (initialized) pending.filter { it.id !in seen }.forEach(onNew)
                seen.addAll(pending.map { it.id })
                if (fromServer) initialized = true
            }
        }
    }

    companion object {
        private const val TAG = "ConnectRequests"
    }
}
