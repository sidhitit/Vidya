package com.cf.vidya.shared.presentation.library

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.domain.model.SavedVideo
import com.cf.vidya.shared.domain.model.SeriesPoster
import com.cf.vidya.shared.domain.repository.BookmarkRepository
import com.cf.vidya.shared.domain.usecase.GetSavedVideosUseCase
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private val episode = SavedVideo("35", "Bhuvan Bam Controversy", "", SeriesPoster("7", "Professor Of How", ""), 1)
    /** A saved video that isn't part of any series. */
    private val standalone = SavedVideo("40", "CJP vs Delhi Police", "", series = null, episodeNumber = null)
    private val saved = listOf(episode)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(vararg results: AppResult<List<SavedVideo>>) =
        LibraryViewModel(GetSavedVideosUseCase(QueueRepository(results.toMutableList())))

    @Test
    fun loadsSavedVideos() = runTest {
        val vm = viewModel(AppResult.Success(saved))
        advanceUntilIdle()

        assertEquals(saved, vm.state.value.videos)
        assertFalse(vm.state.value.isEmpty)
    }

    @Test
    fun nothingSavedIsEmpty() = runTest {
        val vm = viewModel(AppResult.Success(emptyList()))
        assertFalse(vm.state.value.isEmpty) // still loading

        advanceUntilIdle()
        assertTrue(vm.state.value.isEmpty)
    }

    @Test
    fun retryAfterErrorLoadsAgain() = runTest {
        val vm = viewModel(AppResult.Failure(AppError.Network), AppResult.Success(saved))
        advanceUntilIdle()
        assertEquals(AppError.Network, vm.state.value.error)
        assertFalse(vm.state.value.isEmpty)

        vm.onEvent(LibraryEvent.RetryClicked)
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(saved, vm.state.value.videos)
    }

    @Test
    fun screenShownRefreshesWithoutSkeleton() = runTest {
        val updated = saved + standalone
        val vm = viewModel(AppResult.Success(saved), AppResult.Success(updated))
        vm.onEvent(LibraryEvent.ScreenShown) // ignored: first load still running
        advanceUntilIdle()

        vm.onEvent(LibraryEvent.ScreenShown)
        assertFalse(vm.state.value.isLoading)
        advanceUntilIdle()
        assertEquals(updated, vm.state.value.videos)
    }

    @Test
    fun anEpisodeOpensItsSeriesAndAStandaloneVideoPlays() = runTest {
        val vm = viewModel(AppResult.Success(listOf(episode, standalone)))
        advanceUntilIdle()

        vm.effects.test {
            vm.onEvent(LibraryEvent.VideoClicked("35"))
            assertEquals(LibraryEffect.OpenSeries("7"), awaitItem())
            vm.onEvent(LibraryEvent.VideoClicked("40"))
            assertEquals(LibraryEffect.OpenVideo("40"), awaitItem())
            vm.onEvent(LibraryEvent.ExploreClicked)
            assertEquals(LibraryEffect.OpenExplore, awaitItem())
        }
    }

    /** Returns the given results in order, one per call. */
    private class QueueRepository(private val results: MutableList<AppResult<List<SavedVideo>>>) : BookmarkRepository {
        override suspend fun getBookmarks(): AppResult<List<SavedVideo>> = results.removeAt(0)
        override suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit> = error("Not used")
    }
}
