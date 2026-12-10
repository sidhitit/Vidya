package com.cf.vidya.shared.data.fake

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.domain.model.ExploreClip
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.repository.ExploreRepository
import kotlinx.coroutines.delay

/**
 * Six vertical sample clips from the Media3 (ExoPlayer) team's public test bucket,
 * each paired with a sample series, served [pageSize] at a time.
 */
class FakeExploreRepository(private val pageSize: Int = 4) : ExploreRepository {

    val clips = SampleData.series.drop(1).take(6).mapIndexed { index, series ->
        ExploreClip(
            id = "c${index + 1}",
            videoId = "v${index + 1}",
            episodeNumber = 1,
            series = SeriesPoster(series.id, series.title, series.posterUrl),
            clipUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_${index + 1}.mp4",
            thumbnailUrl = series.posterUrl,
        )
    }

    override suspend fun getClips(cursor: String?): AppResult<Page<ExploreClip>> {
        delay(800)
        val start = cursor?.toInt() ?: 0
        val end = (start + pageSize).coerceAtMost(clips.size)
        return AppResult.Success(Page(clips.subList(start, end), nextCursor = end.takeIf { it < clips.size }?.toString()))
    }

    override suspend fun refreshClipUrl(clipId: String): AppResult<String> =
        AppResult.Success(clips.first { it.id == clipId }.clipUrl)
}
