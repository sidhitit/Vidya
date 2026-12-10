package com.cf.vidya.shared.data.fake

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.SavedVideo
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.repository.BookmarkRepository
import kotlinx.coroutines.delay

/** Keeps saved videos in memory (lost when the app closes). Starts with four saved. */
class FakeBookmarkRepository : BookmarkRepository {

    private val saved = SampleData.series.take(4).mapIndexed { index, series ->
        SavedVideo(
            videoId = "v${index + 1}",
            title = "${series.title}: episode 1",
            thumbnailUrl = series.posterUrl,
            series = SeriesPoster(series.id, series.title, series.posterUrl),
            episodeNumber = 1,
        )
    }.toMutableList()

    override suspend fun getBookmarks(): AppResult<List<SavedVideo>> {
        delay(800)
        return AppResult.Success(saved.toList())
    }

    override suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit> {
        delay(300)
        if (!bookmarked) saved.removeAll { it.videoId == videoId }
        return AppResult.Success(Unit)
    }
}
