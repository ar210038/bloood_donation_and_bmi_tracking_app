package com.example.bloood.Repo


import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.example.bloood.data.Donor
import com.example.bloood.data.User
import com.example.bloood.Constants
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    private val usersCol get() = firestore.collection(Constants.COLLECTION_USERS)
    private val donorsCol get() = firestore.collection(Constants.COLLECTION_DONORS)
    private val messaging get() = FirebaseMessaging.getInstance()

    // ── Read profile as real-time Flow ────────────────────────────────────

    fun getUserFlow(uid: String): Flow<User?> = callbackFlow {
        val listener = usersCol.document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Timber.e(error, "getUserFlow error")
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(User::class.java))
            }
        awaitClose { listener.remove() }
    }

    // ── Create / update profile ───────────────────────────────────────────

    suspend fun createProfile(uid: String, user: User): Result<Unit> {
        return try {
            usersCol.document(uid).set(user.toMap()).await()
            // Subscribe to blood group topic
            if (user.bloodGroup.isNotBlank()) {
                subscribeToBloodGroupTopic(user.bloodGroup)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "createProfile failed")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(uid: String, fields: Map<String, Any?>): Result<Unit> {
        return try {
            // If blood group is changing, handle topic subscription
            val newBloodGroup = fields["bloodGroup"] as? String
            if (newBloodGroup != null) {
                val oldUser = usersCol.document(uid).get().await().toObject(User::class.java)
                if (oldUser?.bloodGroup != newBloodGroup) {
                    oldUser?.bloodGroup?.let { unsubscribeFromBloodGroupTopic(it) }
                    subscribeToBloodGroupTopic(newBloodGroup)
                }
            }

            usersCol.document(uid).set(fields, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "updateProfile failed")
            Result.failure(e)
        }
    }

    // ── Topic Subscriptions ───────────────────────────────────────────────

    private fun subscribeToBloodGroupTopic(bloodGroup: String) {
        val topic = formatTopicName(bloodGroup)
        messaging.subscribeToTopic(topic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) Timber.d("Subscribed to topic: $topic")
                else Timber.e("Failed to subscribe to topic: $topic")
            }
    }

    private fun unsubscribeFromBloodGroupTopic(bloodGroup: String) {
        val topic = formatTopicName(bloodGroup)
        messaging.unsubscribeFromTopic(topic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) Timber.d("Unsubscribed from topic: $topic")
            }
    }

    private fun formatTopicName(bloodGroup: String): String {
        // FCM topics only allow [a-zA-Z0-9-_.~%]
        // Convert "A+" to "blood_group_A_pos", "O-" to "blood_group_O_neg"
        val sanitized = bloodGroup.replace("+", "_pos").replace("-", "_neg")
        return "blood_group_$sanitized"
    }

    // ── Profile picture upload ────────────────────────────────────────────

    /**
     * Uploads image to Firebase Storage at users/{uid}/profile.jpg
     * Returns the public download URL.
     */
    suspend fun uploadProfilePicture(uid: String, imageUri: Uri): Result<String> {
        return try {
            val ref = storage.reference.child("users/$uid/profile.jpg")
            ref.putFile(imageUri).await()
            val url = ref.downloadUrl.await().toString()

            // Save URL back to Firestore profile
            updateProfile(uid, mapOf("profilePicUrl" to url))
            Result.success(url)
        } catch (e: Exception) {
            Timber.e(e, "uploadProfilePicture failed")
            Result.failure(e)
        }
    }

    // ── Last donation date ────────────────────────────────────────────────

    suspend fun updateLastDonationDate(uid: String, dateMillis: Long): Result<Unit> {
        return updateProfile(uid, mapOf("lastDonationDate" to dateMillis))
    }

    // ── Donor toggle ──────────────────────────────────────────────────────

    /**
     * Activates donor status:
     * 1. Sets isActiveDonor = true on the user document
     * 2. Writes a lightweight Donor document to /donors/{uid} for search
     */
    suspend fun activateDonor(uid: String, user: User): Result<Unit> {
        return try {
            val batch = firestore.batch()

            // Update user doc
            batch.update(usersCol.document(uid), "isActiveDonor", true)

            // Write donor search index
            val donor = Donor(
                uid = uid,
                name = user.name,
                phone = user.phone,
                bloodGroup = user.bloodGroup,
                city = user.city,
                isActive = true
            )
            batch.set(donorsCol.document(uid), donor)

            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "activateDonor failed")
            Result.failure(e)
        }
    }

    /**
     * Deactivates donor status:
     * 1. Sets isActiveDonor = false on user document
     * 2. Removes the donor from the /donors collection (or sets isActive = false)
     */
    suspend fun deactivateDonor(uid: String): Result<Unit> {
        return try {
            val batch = firestore.batch()
            batch.update(usersCol.document(uid), "isActiveDonor", false)
            batch.update(donorsCol.document(uid), "isActive", false)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "deactivateDonor failed")
            Result.failure(e)
        }
    }

    // ── FCM token ─────────────────────────────────────────────────────────

    suspend fun updateFcmToken(uid: String, token: String) {
        try {
            usersCol.document(uid).update("fcmToken", token).await()
        } catch (e: Exception) {
            Timber.e(e, "updateFcmToken failed")
        }
    }
}