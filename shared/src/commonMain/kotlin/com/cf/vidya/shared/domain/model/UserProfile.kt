package com.cf.vidya.shared.domain.model

data class UserProfile(
    /** Shown on the Profile card; users quote it to customer support. */
    val id: String,
    /** Has an active plan (bought pass or subscription); from GET /me → access.has_access. */
    val isPremium: Boolean,
)
