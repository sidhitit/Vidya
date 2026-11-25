package com.cf.vidya.shared.core.network

import kotlinx.serialization.Serializable

/** The wrapper around every API response: data on success, error on failure. */
@Serializable
data class ApiEnvelope<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiErrorBody? = null,
    val meta: PageMeta? = null,
)

@Serializable
data class ApiErrorBody(val code: String, val message: String)

/** Paging info on list endpoints. */
@Serializable
data class PageMeta(val nextCursor: String? = null, val hasMore: Boolean = false, val limit: Int? = null)
