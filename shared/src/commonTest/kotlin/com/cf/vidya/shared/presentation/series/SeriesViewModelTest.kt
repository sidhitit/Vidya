package com.cf.vidya.shared.presentation.series

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import com.cf.vidya.shared.domain.usecase.GetSeriesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SeriesViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val series = SeriesDetail("1", "Business Starter", null, "", "Seekho Academy", episodes = emptyList())
    private fun episode(number: Int, videoId: String) =
        Episode(number, Video(videoId, "Ep $number", "", 600, isFree = false, creatorName = null))

    private class FakeRepository(
        val series: AppResult<SeriesDetail>,
        val episodes: MutableList<AppResult<List<Episode>>>,
    ) : SeriesDetailRepository {
        override suspend fun getSeries(id: String) = series
        override suspend fun getEpisodes(seriesId: String) = episodes.removeFirst()
    }

    private fun viewModel(repository: SeriesDetailRepository) =
        SeriesViewModel(seriesId = "1", getSeries = GetSeriesUseCase(repository))

    @Test
    fun loadsTheSeriesWithItsEpisodes() = runTest {
        val episodes = listOf(episode(1, "11"), episode(2, "8"))
        val vm = viewModel(FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(episodes))))
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(series.copy(episodes = episodes), vm.state.value.series)
    }

    @Test
    fun episodesFailingShowsTheErrorThenRetryWorks() = runTest {
        val vm = viewModel(
            FakeRepository(
                AppResult.Success(series),
                mutableListOf(AppResult.Failure(AppError.Network), AppResult.Success(listOf(episode(1, "11")))),
            ),
        )
        advanceUntilIdle()
        assertEquals(AppError.Network, vm.state.value.error)

        vm.onEvent(SeriesEvent.RetryClicked)
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(1, vm.state.value.series?.episodes?.size)
    }

    @Test
    fun playFirstOpensEpisodeOneAndAnEpisodeOpensItself() = runTest {
        val vm = viewModel(
            FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(listOf(episode(1, "11"), episode(2, "8"))))),
        )
        advanceUntilIdle()

        vm.effects.test {
            vm.onEvent(SeriesEvent.PlayFirstClicked)
            assertEquals(SeriesEffect.OpenVideo("11"), awaitItem())
            vm.onEvent(SeriesEvent.EpisodeClicked("8"))
            assertEquals(SeriesEffect.OpenVideo("8"), awaitItem())
        }
    }

    @Test
    fun playFirstDoesNothingWithoutEpisodes() = runTest {
        val vm = viewModel(FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(emptyList()))))
        advanceUntilIdle()

        vm.effects.test {
            vm.onEvent(SeriesEvent.PlayFirstClicked)
            vm.onEvent(SeriesEvent.BackClicked)
            assertEquals(SeriesEffect.GoBack, awaitItem()) // and nothing before it
        }
    }
}
