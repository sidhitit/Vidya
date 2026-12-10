package com.cf.vidya.shared.presentation.explore

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.Page
import com.cf.vidya.shared.data.fake.FakeExploreRepository
import com.cf.vidya.shared.domain.model.ExploreClip
import com.cf.vidya.shared.domain.repository.BookmarkRepository
import com.cf.vidya.shared.domain.repository.ExploreRepository
import com.cf.vidya.shared.domain.usecase.GetExploreClipsUseCase
import com.cf.vidya.shared.domain.usecase.RefreshClipUrlUseCase
import com.cf.vidya.shared.domain.usecase.SetVideoSavedUseCase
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
class ExploreViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeBookmarks(var result: AppResult<Unit> = AppResult.Success(Unit)) : BookmarkRepository {
        val calls = mutableListOf<Pair<String, Boolean>>()

        override suspend fun getBookmarks() = error("Not used")

        override suspend fun setBookmarked(videoId: String, bookmarked: Boolean): AppResult<Unit> {
            calls += videoId to bookmarked
            return result
        }
    }

    /** Serves 6 clips, 4 per page. */
    private fun viewModel(
        explore: ExploreRepository = FakeExploreRepository(pageSize = 4),
        bookmarks: BookmarkRepository = FakeBookmarks(),
    ) = ExploreViewModel(GetExploreClipsUseCase(explore), RefreshClipUrlUseCase(explore), SetVideoSavedUseCase(bookmarks))

    private fun ExploreViewModel.clip(id: String) = state.value.clips.first { it.id == id }

    @Test
    fun firstPageLoads() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("c1", "c2", "c3", "c4"), vm.state.value.clips.map { it.id })
        assertEquals("4", vm.state.value.nextCursor)
    }

    @Test
    fun nextPageLoadsNearTheEnd() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ExploreEvent.ClipShown(0)) // 3 still to go: not yet
        advanceUntilIdle()
        assertEquals(4, vm.state.value.clips.size)

        vm.onEvent(ExploreEvent.ClipShown(1))
        advanceUntilIdle()
        assertEquals(listOf("c1", "c2", "c3", "c4", "c5", "c6"), vm.state.value.clips.map { it.id })
        assertNull(vm.state.value.nextCursor) // that was the last page

        vm.onEvent(ExploreEvent.ClipShown(5))
        advanceUntilIdle()
        assertEquals(6, vm.state.value.clips.size)
    }

    @Test
    fun aFailedPageIsTriedAgainOnTheNextSwipe() = runTest {
        val fake = FakeExploreRepository(pageSize = 4)
        var failNext = false
        val flaky = object : ExploreRepository by fake {
            override suspend fun getClips(cursor: String?): AppResult<Page<ExploreClip>> =
                if (failNext) AppResult.Failure(AppError.Network) else fake.getClips(cursor)
        }
        val vm = viewModel(explore = flaky)
        advanceUntilIdle()

        failNext = true
        vm.onEvent(ExploreEvent.ClipShown(2))
        advanceUntilIdle()
        assertEquals(4, vm.state.value.clips.size)
        assertFalse(vm.state.value.isLoadingMore)

        failNext = false
        vm.onEvent(ExploreEvent.ClipShown(3))
        advanceUntilIdle()
        assertEquals(6, vm.state.value.clips.size)
    }

    @Test
    fun saveBookmarksTheEpisodeStraightAway() = runTest {
        val bookmarks = FakeBookmarks()
        val vm = viewModel(bookmarks = bookmarks)
        advanceUntilIdle()

        vm.onEvent(ExploreEvent.SaveClicked("c2"))
        assertTrue(vm.clip("c2").isSaved) // before the request finishes
        advanceUntilIdle()
        assertEquals(listOf("v2" to true), bookmarks.calls)

        vm.onEvent(ExploreEvent.SaveClicked("c2"))
        advanceUntilIdle()
        assertFalse(vm.clip("c2").isSaved)
        assertEquals("v2" to false, bookmarks.calls.last())
    }

    @Test
    fun saveIsUndoneIfTheRequestFails() = runTest {
        val vm = viewModel(bookmarks = FakeBookmarks(AppResult.Failure(AppError.Unauthorized)))
        advanceUntilIdle()

        vm.onEvent(ExploreEvent.SaveClicked("c1"))
        assertTrue(vm.clip("c1").isSaved)
        advanceUntilIdle()
        assertFalse(vm.clip("c1").isSaved)
    }

    @Test
    fun aFailedClipGetsOneFreshLink() = runTest {
        val fake = FakeExploreRepository(pageSize = 4)
        val requested = mutableListOf<String>()
        val explore = object : ExploreRepository by fake {
            override suspend fun refreshClipUrl(clipId: String): AppResult<String> {
                requested += clipId
                return AppResult.Success("https://cdn/fresh.m3u8")
            }
        }
        val vm = viewModel(explore = explore)
        advanceUntilIdle()

        vm.onEvent(ExploreEvent.ClipFailed("c3"))
        advanceUntilIdle()
        assertEquals("https://cdn/fresh.m3u8", vm.clip("c3").clipUrl)

        vm.onEvent(ExploreEvent.ClipFailed("c3")) // fails again: the link wasn't the problem
        advanceUntilIdle()
        assertEquals(listOf("c3"), requested)
    }

    @Test
    fun watchNowAndShareBecomeEffects() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val first = vm.state.value.clips.first()

        vm.effects.test {
            vm.onEvent(ExploreEvent.WatchNowClicked(first.id))
            assertEquals(ExploreEffect.OpenSeries(first.series.id), awaitItem())
            vm.onEvent(ExploreEvent.ShareClicked(first.id))
            assertEquals(ExploreEffect.ShareSeries(first.series.title), awaitItem())
        }
    }

    @Test
    fun errorThenRetry() = runTest {
        val fake = FakeExploreRepository()
        var fail = true
        val explore = object : ExploreRepository by fake {
            override suspend fun getClips(cursor: String?): AppResult<Page<ExploreClip>> =
                if (fail) AppResult.Failure(AppError.Network) else fake.getClips(cursor)
        }
        val vm = viewModel(explore = explore)
        advanceUntilIdle()
        assertEquals(AppError.Network, vm.state.value.error)

        fail = false
        vm.onEvent(ExploreEvent.RetryClicked)
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(4, vm.state.value.clips.size)
    }
}
