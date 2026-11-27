package com.cf.vidya.shared.presentation.home

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.model.ContinueWatching
import com.cf.vidya.shared.domain.model.HomeFeed
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.repository.SeriesRepository
import com.cf.vidya.shared.domain.usecase.GetHomeFeedUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val video = Video("v1", "Stock Market Basics", "", 420, isFree = true, creatorName = null)
    private val feed = HomeFeed(
        newSeries = listOf(SeriesPoster("1", "Business Starter", "")),
        continueWatching = listOf(ContinueWatching(video, positionSeconds = 120)),
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val pendingSaves = PendingProgressSaves()
    private lateinit var repository: QueueRepository

    private fun viewModel(vararg results: AppResult<HomeFeed>): HomeViewModel {
        repository = QueueRepository(results.toMutableList())
        return HomeViewModel(GetHomeFeedUseCase(repository), pendingSaves)
    }

    /** After watching: the video moved on to 300 s. */
    private val laterFeed = feed.copy(continueWatching = listOf(ContinueWatching(video, positionSeconds = 300)))

    @Test
    fun loadsFeedOnStart() = runTest {
        val vm = viewModel(AppResult.Success(feed))
        assertTrue(vm.state.value.isLoading)

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(feed.newSeries, state.newSeries)
        assertEquals(feed.continueWatching, state.continueWatching)
    }

    @Test
    fun showsErrorThenRecoversOnRetry() = runTest {
        val vm = viewModel(AppResult.Failure(AppError.Network), AppResult.Success(feed))
        advanceUntilIdle()
        assertEquals(AppError.Network, vm.state.value.error)

        vm.onEvent(HomeEvent.RetryClicked)
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertEquals(feed.newSeries, vm.state.value.newSeries)
    }

    @Test
    fun seriesClickOpensSeries() = runTest {
        val vm = viewModel(AppResult.Success(feed))

        vm.effects.test {
            vm.onEvent(HomeEvent.SeriesClicked("s1"))
            assertEquals(HomeEffect.OpenSeries("s1"), awaitItem())
        }
    }

    @Test
    fun videoClickOpensVideo() = runTest {
        val vm = viewModel(AppResult.Success(feed))

        vm.effects.test {
            vm.onEvent(HomeEvent.VideoClicked("v1"))
            assertEquals(HomeEffect.OpenVideo("v1"), awaitItem())
        }
    }

    @Test
    fun firstResumeDoesNotLoadAgain() = runTest {
        val vm = viewModel(AppResult.Success(feed))
        vm.onEvent(HomeEvent.ScreenResumed) // the screen opening
        advanceUntilIdle()

        assertEquals(1, repository.calls)
    }

    @Test
    fun returningRefreshesProgressWithoutSkeleton() = runTest {
        val vm = viewModel(AppResult.Success(feed), AppResult.Success(laterFeed))
        vm.onEvent(HomeEvent.ScreenResumed)
        advanceUntilIdle()

        vm.state.test {
            assertEquals(feed.continueWatching, awaitItem().continueWatching)
            vm.onEvent(HomeEvent.ScreenResumed) // back from the player
            val refreshed = awaitItem()
            assertFalse(refreshed.isLoading)
            assertEquals(laterFeed.continueWatching, refreshed.continueWatching)
        }
    }

    @Test
    fun refreshWaitsForThePlayersLastSave() = runTest {
        val vm = viewModel(AppResult.Success(feed), AppResult.Success(laterFeed))
        vm.onEvent(HomeEvent.ScreenResumed)
        advanceUntilIdle()

        val saveDone = CompletableDeferred<Unit>()
        launch { pendingSaves.track { saveDone.await() } }
        advanceUntilIdle()

        vm.onEvent(HomeEvent.ScreenResumed)
        advanceTimeBy(1_000)
        assertEquals(1, repository.calls) // still waiting for the save

        saveDone.complete(Unit)
        runCurrent()
        assertEquals(2, repository.calls)
        assertEquals(laterFeed.continueWatching, vm.state.value.continueWatching)
    }

    @Test
    fun aStuckSaveDoesNotBlockTheRefreshForever() = runTest {
        val vm = viewModel(AppResult.Success(feed), AppResult.Success(laterFeed))
        vm.onEvent(HomeEvent.ScreenResumed)
        advanceUntilIdle()
        val stuck = launch { pendingSaves.track { CompletableDeferred<Unit>().await() } }
        runCurrent()

        vm.onEvent(HomeEvent.ScreenResumed)
        advanceTimeBy(5_001)

        assertEquals(2, repository.calls)
        assertEquals(laterFeed.continueWatching, vm.state.value.continueWatching)
        stuck.cancel()
    }

    @Test
    fun failedRefreshKeepsWhatIsOnScreen() = runTest {
        val vm = viewModel(AppResult.Success(feed), AppResult.Failure(AppError.Network))
        vm.onEvent(HomeEvent.ScreenResumed)
        advanceUntilIdle()

        vm.onEvent(HomeEvent.ScreenResumed)
        advanceUntilIdle()

        assertEquals(2, repository.calls)
        assertNull(vm.state.value.error)
        assertEquals(feed.continueWatching, vm.state.value.continueWatching)
    }

    /** Returns the given results in order, one per call. */
    private class QueueRepository(private val results: MutableList<AppResult<HomeFeed>>) : SeriesRepository {
        var calls = 0
        override suspend fun getHomeFeed(): AppResult<HomeFeed> {
            calls++
            return results.removeAt(0)
        }
        override suspend fun getContinueWatching(): AppResult<List<ContinueWatching>> = error("Not used")
    }
}
