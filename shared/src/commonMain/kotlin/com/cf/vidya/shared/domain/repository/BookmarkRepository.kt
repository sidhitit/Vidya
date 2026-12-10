package com.cf.vidya.shared.domain.repository

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.SavedVideo

/** Videos the user saved to My Library. Needs a login. */
interface BookmarkRepository {
    suspend fun getBookmarks(): AppResult<List<SavedVideo>>
    suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit>
}
