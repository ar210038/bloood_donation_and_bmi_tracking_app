package com.example.bloood.data

/**
 * Represents a blood bank loaded from assets/blood_banks.json.
 * Parsed once on app start and cached in memory — no network needed.
 */
data class BloodBank(
    val id: Int = 0,
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val openHours: String = "",     // e.g. "24 hours" or "8AM–8PM"
    val type: String = ""           // "Government" | "Private" | "Red Crescent"
)