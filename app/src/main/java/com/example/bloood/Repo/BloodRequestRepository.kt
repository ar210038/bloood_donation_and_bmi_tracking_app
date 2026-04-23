package com.example.bloood.Repo

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.example.bloood.data.BloodRequest
import com.example.bloood.Constants
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BloodRequestRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val col get() = firestore.collection(Constants.COLLECTION_REQUESTS)

    // ── Real-time feed ────────────────────────────────────────────────────

    /**
     * Returns a Flow of all active blood requests ordered by postedAt desc.
     * Firestore snapshot listener keeps this live — new posts appear instantly.
     */
    fun getActiveRequestsFlow(): Flow<List<BloodRequest>> = callbackFlow {
        val listener = col
            .whereEqualTo("isActive", true)
            .orderBy("postedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Timber.e(error, "getActiveRequestsFlow error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                if (snapshot == null || snapshot.isEmpty) {
                    Timber.d("getActiveRequestsFlow: Snapshot is empty")
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val requests = snapshot.documents
                    .mapNotNull { doc ->
                        try {
                            doc.toObject(BloodRequest::class.java)
                        } catch (e: Exception) {
                            Timber.e(e, "Error parsing BloodRequest doc: ${doc.id}")
                            null
                        }
                    }
                
                Timber.d("getActiveRequestsFlow: Received ${requests.size} requests")
                trySend(requests)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Returns a single request by ID as a real-time Flow.
     * Used by the detail screen.
     */
    fun getRequestFlow(requestId: String): Flow<BloodRequest?> = callbackFlow {
        val listener = col.document(requestId)
            .addSnapshotListener { snap, error ->
                if (error != null) { trySend(null); return@addSnapshotListener }
                trySend(snap?.toObject(BloodRequest::class.java))
            }
        awaitClose { listener.remove() }
    }

    // ── Post a new request ────────────────────────────────────────────────

    suspend fun postRequest(request: BloodRequest): Result<String> {
        return try {
            // Using a Map for posting ensures exact field names and ServerTimestamp handling
            val requestData = hashMapOf(
                "bloodType" to request.bloodType,
                "urgencyLevel" to request.urgencyLevel,
                "description" to request.description,
                "contactNumber" to request.contactNumber,
                "location" to request.location,
                "city" to request.city,
                "bagsRequired" to request.bagsRequired,
                "isCritical" to request.isCritical,
                "postedBy" to request.postedBy,
                "postedByName" to request.postedByName,
                "postedAt" to FieldValue.serverTimestamp(), // Firestore generates the time
                "isActive" to true
            )
            
            val doc = col.add(requestData).await()
            Timber.d("postRequest success: ${doc.id}")
            Result.success(doc.id)
        } catch (e: Exception) {
            Timber.e(e, "postRequest failed")
            Result.failure(e)
        }
    }

    // ── Close / fulfil a request ──────────────────────────────────────────

    suspend fun closeRequest(requestId: String): Result<Unit> {
        return try {
            col.document(requestId).update("isActive", false).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "closeRequest failed")
            Result.failure(e)
        }
    }

    // ── Filter by blood type ──────────────────────────────────────────────

    fun getRequestsByBloodType(bloodType: String): Flow<List<BloodRequest>> = callbackFlow {
        val listener = col
            .whereEqualTo("isActive", true)
            .whereEqualTo("bloodType", bloodType)
            .orderBy("postedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { trySend(emptyList()); return@addSnapshotListener }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(BloodRequest::class.java) }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }
}