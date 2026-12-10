package com.cf.vidya.shared.domain.usecase

import com.cf.vidya.shared.domain.repository.BookmarkRepository

/** My Library: the episodes the user saved, most recent first. */
class GetSavedVideosUseCase(private val repository: BookmarkRepository) {
    suspend operator fun invoke() = repository.getBookmarks()
}
