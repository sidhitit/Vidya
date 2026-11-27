package com.cf.vidya.shared.data.fake

import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.HomeFeed
import com.cf.vidya.shared.domain.model.Series
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.repository.SeriesRepository
import kotlinx.coroutines.delay

/** Sample Home feed for the UI phase, for previews and tests (the app uses RemoteSeriesRepository). */
class FakeSeriesRepository : SeriesRepository {

    override suspend fun getHomeFeed(): AppResult<HomeFeed> {
        delay(800) // so loading states are visible
        return AppResult.Success(
            HomeFeed(newSeries = newSeries(), continueWatching = continueWatching()),
        )
    }

    override suspend fun getContinueWatching(): AppResult<List<ContinueWatching>> {
        delay(800)
        return AppResult.Success(continueWatching())
    }

    private fun newSeries() = SampleData.series.take(5).map { SeriesPoster(it.id, it.title, it.posterUrl) }

    private fun continueWatching() = SampleData.series.drop(2).mapIndexed { index, item ->
        ContinueWatching(item.toVideo(), positionSeconds = (index + 1) * 90)
    }

    private fun Series.toVideo() =
        Video(id, title, posterUrl, durationSeconds = 420, isFree = !isPremium, creatorName = null)
}
