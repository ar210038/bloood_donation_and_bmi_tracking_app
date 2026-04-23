package com.example.bloood.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class BloodRequest(
    @DocumentId
    val id: String = "",
    val bloodType: String = "",         // "A+", "O-", etc.
    val urgencyLevel: String = "",      // "low" | "medium" | "high" | "critical"
    val description: String = "",
    val contactNumber: String = "",
    val location: String = "",          // human-readable address
    val city: String = "",              // for Firestore queries
    val bagsRequired: Int = 1,
    val isCritical: Boolean = false,
    val postedBy: String = "",          // uid of poster
    val postedByName: String = "",
    
    @ServerTimestamp
    @get:PropertyName("postedAt")
    var postedAt: Date? = null,
    
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true        // false = fulfilled / closed
) {
    /** Priority weight for sorting: critical > high > medium > low */
    val urgencyWeight: Int get() = when (urgencyLevel) {
        "critical" -> 4
        "high"     -> 3
        "medium"   -> 2
        else       -> 1
    }

    val urgencyLabel: String get() = when (urgencyLevel) {
        "critical" -> "Critical"
        "high"     -> "Urgent"
        "medium"   -> "Medium"
        else       -> "Low"
    }
}
