package com.example.bloood.Repo


import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.example.bloood.data.BloodBank
import com.example.bloood.data.Donor
import com.example.bloood.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    @ApplicationContext private val context: Context
) {
    private val donorsCol get() = firestore.collection(Constants.COLLECTION_DONORS)

    // ── Donor search ──────────────────────────────────────────────────────

    /**
     * Returns a Flow of active donors filtered by blood group and optionally city.
     * Both filters together require a Firestore composite index:
     *   bloodGroup ASC, city ASC, isActive ASC
     */
    fun searchDonors(
        bloodGroup: String,
        city: String = ""
    ): Flow<List<Donor>> = callbackFlow {
        var query = donorsCol
            .whereEqualTo("isActive", true)
            .whereEqualTo("bloodGroup", bloodGroup)

        if (city.isNotBlank()) {
            query = query.whereEqualTo("city", city)
        }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Timber.e(error, "searchDonors error")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val donors = snapshot?.documents
                ?.mapNotNull { it.toObject(Donor::class.java) }
                ?: emptyList()
            trySend(donors)
        }
        awaitClose { listener.remove() }
    }

    // ── Blood banks (static JSON) ─────────────────────────────────────────

    /**
     * Loads blood_banks.json from assets. Parsed once and returned as a list.
     * No network needed — always available.
     */
    suspend fun loadBloodBanks(): List<BloodBank> = withContext(Dispatchers.IO) {
        try {
            val json = context.assets
                .open("blood_banks.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                BloodBank(
                    id        = obj.getInt("id"),
                    name      = obj.getString("name"),
                    address   = obj.getString("address"),
                    city      = obj.getString("city"),
                    phone     = obj.getString("phone"),
                    lat       = obj.getDouble("lat"),
                    lng       = obj.getDouble("lng"),
                    openHours = obj.getString("openHours"),
                    type      = obj.getString("type")
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "loadBloodBanks failed")
            emptyList()
        }
    }

    /** Filter blood banks by city name (case-insensitive) */
    suspend fun loadBloodBanksByCity(city: String): List<BloodBank> {
        return loadBloodBanks().filter {
            it.city.equals(city.trim(), ignoreCase = true)
        }
    }
}