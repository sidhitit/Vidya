package com.cf.vidya.shared.domain.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.domain.model.ExploreClip

interface ExploreRepository {
    /** The first page when [cursor] is null; otherwise the page after it. */
    suspend fun getClips(cursor: String? = null): AppResult<Page<ExploreClip>>

    /** A new link for a clip whose link has expired. */
    suspend fun refreshClipUrl(clipId: String): AppResult<String>
}
