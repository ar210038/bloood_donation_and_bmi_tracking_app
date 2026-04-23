package com.example.bloood.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Written to Firestore /donors/{uid} when a user activates the donor toggle.
 */
data class Donor(
    @DocumentId
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val city: String = "",
    
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    
    @ServerTimestamp
    val lastActive: Date? = null
)
