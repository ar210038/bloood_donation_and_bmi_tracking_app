package com.example.bloood.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Maps 1-to-1 with a Firestore /users/{uid} document.
 * All fields have defaults so Firestore deserialization never throws.
 */
data class User(
    @DocumentId
    val uid: String = "",
    val name: String = "",
    val phone: String = "",         // Primary contact key
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val bloodGroup: String = "",    // e.g. "A+", "O-"
    val gender: String = "",        // "Male" | "Female" | "Other"
    val age: Int = 0,
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val medicalNotes: String = "",  // diseases, habits, medications
    val profilePicUrl: String = "",
    
    @get:PropertyName("isActiveDonor")
    @set:PropertyName("isActiveDonor")
    var isActiveDonor: Boolean = false,

    val lastDonationDate: Long? = null,   // epoch millis, nullable = never donated
    @ServerTimestamp
    val createdAt: Date? = null,
    val fcmToken: String = ""
) {
    /** Convenience: days since last donation, null if never donated */
    fun daysSinceLastDonation(): Long? {
        val last = lastDonationDate ?: return null
        val diff = System.currentTimeMillis() - last
        return diff / (1000 * 60 * 60 * 24)
    }

    /** True if enough time has passed to donate again */
    fun isEligibleByDonationGap(): Boolean {
        val days = daysSinceLastDonation() ?: return true  // never donated = eligible
        return days >= 90
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "name"              to name,
        "phone"             to phone,
        "email"             to email,
        "address"           to address,
        "city"              to city,
        "bloodGroup"        to bloodGroup,
        "gender"            to gender,
        "age"               to age,
        "heightCm"          to heightCm,
        "weightKg"          to weightKg,
        "medicalNotes"      to medicalNotes,
        "profilePicUrl"     to profilePicUrl,
        "isActiveDonor"     to isActiveDonor,
        "lastDonationDate"  to lastDonationDate,
        "fcmToken"          to fcmToken
    )
}
