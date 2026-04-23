package com.example.bloood

object Constants {

    // ── Firestore collections (Phase 2+) ──────────────────────────────────
    const val COLLECTION_USERS    = "users"
    const val COLLECTION_REQUESTS = "bloodRequests"
    const val COLLECTION_DONORS   = "donors"

    // ── Shared preferences / DataStore keys ───────────────────────────────
    const val PREF_IS_GUEST          = "is_guest_mode"
    const val PREF_ONBOARDING_DONE   = "onboarding_completed"
    const val PREF_LAST_TIP_SEED_VER = "health_tip_seed_version"

    // ── Health tip categories ─────────────────────────────────────────────
    const val TIP_CAT_BEFORE    = "Before Donation"
    const val TIP_CAT_AFTER     = "After Donation"
    const val TIP_CAT_ELIGIBILITY = "Eligibility"
    const val TIP_CAT_GENERAL   = "General"

    // ── Donation eligibility ───────────────────────────────────────────────
    const val MIN_DONATION_GAP_DAYS = 90        // 3 months
    const val MIN_DONOR_AGE         = 18
    const val MAX_DONOR_AGE         = 65
    const val MIN_DONOR_WEIGHT_KG   = 50f

    // ── Blood groups ──────────────────────────────────────────────────────
    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    // ── BMI thresholds ────────────────────────────────────────────────────
    const val BMI_UNDERWEIGHT = 18.5f
    const val BMI_NORMAL_MAX  = 24.9f
    const val BMI_OVERWEIGHT_MAX = 29.9f

    // ── Navigation argument keys ──────────────────────────────────────────
    const val ARG_REQUEST_ID = "requestId"
    const val ARG_DONOR_UID  = "donorUid"

    // ── Intent extras ────────────────────────────────────────────────────
    const val EXTRA_NOTIFICATION_TYPE = "notification_type"
    const val NOTIF_TYPE_URGENT_REQUEST = "urgent_request"
}