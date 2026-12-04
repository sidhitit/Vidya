package com.cf.vidya.shared.presentation.series

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.PlayAction
import com.cf.vidya.shared.domain.model.PlayTarget
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.model.WatchProgress
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import com.cf.vidya.shared.domain.usecase.GetSeriesEpisodesUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Instant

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
        var episodeCalls = 0
        override suspend fun getSeries(id: String) = series
        override suspend fun getEpisodes(seriesId: String): AppResult<List<Episode>> {
            episodeCalls++
            return episodes.removeFirst()
        }
    }

    private fun viewModel(repository: SeriesDetailRepository, pendingSaves: PendingProgressSaves = PendingProgressSaves()) =
        SeriesViewModel(
            seriesId = "1",
            getSeries = GetSeriesUseCase(repository),
            getEpisodes = GetSeriesEpisodesUseCase(repository),
            pendingSaves = pendingSaves,
        )

    private fun Episode.watched(position: Int, completed: Boolean = false) =
        copy(progress = WatchProgress(position, completed, Instant.parse("2026-12-02T13:00:00Z")))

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
    fun playOpensEpisodeOneAndAnEpisodeOpensItself() = runTest {
        val vm = viewModel(
            FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(listOf(episode(1, "11"), episode(2, "8"))))),
        )
        advanceUntilIdle()

        vm.effects.test {
            vm.onEvent(SeriesEvent.PlayClicked)
            assertEquals(SeriesEffect.OpenVideo("11"), awaitItem())
            vm.onEvent(SeriesEvent.EpisodeClicked("8"))
            assertEquals(SeriesEffect.OpenVideo("8"), awaitItem())
        }
    }

    @Test
    fun playDoesNothingWithoutEpisodes() = runTest {
        val vm = viewModel(FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(emptyList()))))
        advanceUntilIdle()

        vm.effects.test {
            vm.onEvent(SeriesEvent.PlayClicked)
            vm.onEvent(SeriesEvent.BackClicked)
            assertEquals(SeriesEffect.GoBack, awaitItem()) // and nothing before it
        }
    }

    @Test
    fun theButtonResumesWhereTheUserLeftOff() = runTest {
        val episodes = listOf(episode(1, "11").watched(600, completed = true), episode(2, "8").watched(120))
        val vm = viewModel(FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(episodes))))
        advanceUntilIdle()

        assertEquals(PlayTarget(episodes[1], PlayAction.Resume), vm.state.value.playTarget)
        vm.effects.test {
            vm.onEvent(SeriesEvent.PlayClicked)
            assertEquals(SeriesEffect.OpenVideo("8"), awaitItem())
        }
    }

    @Test
    fun comingBackFromThePlayerRefreshesTheProgressAfterTheLastSave() = runTest {
        val before = listOf(episode(1, "11"), episode(2, "8"))
        val after = listOf(episode(1, "11").watched(600, completed = true), episode(2, "8"))
        val repository = FakeRepository(AppResult.Success(series), mutableListOf(AppResult.Success(before), AppResult.Success(after)))
        val pendingSaves = PendingProgressSaves()
        val vm = viewModel(repository, pendingSaves)
        advanceUntilIdle()
        vm.onEvent(SeriesEvent.ScreenResumed) // the page opening: init already loaded
        runCurrent()
        assertEquals(1, repository.episodeCalls)

        // Back from the player while its last save is still on its way.
        val save = CompletableDeferred<Unit>()
        launch { pendingSaves.track { save.await() } }
        runCurrent()
        vm.onEvent(SeriesEvent.ScreenResumed)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(1, repository.episodeCalls) // still waiting for the save

        save.complete(Unit)
        advanceUntilIdle()
        assertEquals(2, repository.episodeCalls)
        assertFalse(vm.state.value.isLoading) // no spinner
        assertEquals(after, vm.state.value.series?.episodes)
        assertEquals(PlayTarget(after[1], PlayAction.Play), vm.state.value.playTarget)
    }
}
