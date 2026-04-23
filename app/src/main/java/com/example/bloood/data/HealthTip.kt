package com.example.bloood.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores blood donation tips locally via Room.
 * Pre-seeded from assets/health_tips.json on first launch.
 * Works fully offline.
 */
@Entity(tableName = "health_tips")
data class HealthTip(
    @PrimaryKey
    val id: Int,
    val category: String,   // "Before Donation" | "After Donation" | "Eligibility" | "General"
    val title: String,
    val description: String,
    val iconRes: String     // drawable resource name, e.g. "ic_tip_water"
)