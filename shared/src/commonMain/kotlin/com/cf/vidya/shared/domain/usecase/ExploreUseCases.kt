package com.cf.vidya.shared.domain.usecase

import com.cf.vidya.shared.domain.repository.BookmarkRepository
import com.cf.vidya.shared.domain.repository.ExploreRepository

/** One page of Explore clips; each already says whether its episode is saved. */
class GetExploreClipsUseCase(private val repository: ExploreRepository) {
    suspend operator fun invoke(cursor: String? = null) = repository.getClips(cursor)
}

class RefreshClipUrlUseCase(private val repository: ExploreRepository) {
    suspend operator fun invoke(clipId: String) = repository.refreshClipUrl(clipId)
}

/** Saves an episode to My Library, or removes it. */
class SetVideoSavedUseCase(private val repository: BookmarkRepository) {
    suspend operator fun invoke(videoId: String, saved: Boolean) = repository.setBookmarked(videoId, saved)
}
