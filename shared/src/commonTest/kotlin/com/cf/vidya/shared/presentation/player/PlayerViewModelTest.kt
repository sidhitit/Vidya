package com.cf.vidya.shared.presentation.player

import app.cash.turbine.test
import com.cf.vidya.shared.core.AppError
import com.cf.vidya.shared.core.AppResult
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.domain.model.Episode
import com.cf.vidya.shared.domain.model.PlaybackSession
import com.cf.vidya.shared.domain.model.SeriesDetail
import com.cf.vidya.shared.domain.model.Video
import com.cf.vidya.shared.domain.model.VideoDetail
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import com.cf.vidya.shared.domain.repository.VideoRepository
import com.cf.vidya.shared.domain.usecase.GetPlaybackUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesEpisodesUseCase
import com.cf.vidya.shared.domain.usecase.OpenVideoUseCase
import com.cf.vidya.shared.domain.usecase.SaveWatchProgressUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class PlayerViewModelTest {

    private val video = Video("11", "wednesday", "", durationSeconds = 180, isFree = false, creatorName = null)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeVideoRepository(
        var canPlay: Boolean = true,
        val playbacks: MutableList<AppResult<PlaybackSession>> = mutableListOf(),
        val video: Video,
    ) : VideoRepository {
        val saved = mutableListOf<Pair<Int, Int?>>()
        var playbackCalls = 0

        override suspend fun getVideo(id: String): AppResult<VideoDetail> =
            AppResult.Success(VideoDetail(video, null, canPlay, lockReason = if (canPlay) null else "premium_required"))

        override suspend fun getPlayback(id: String): AppResult<PlaybackSession> {
            playbackCalls++
            return playbacks.removeFirst()
        }

        override suspend fun saveProgress(id: String, positionSeconds: Int, durationSeconds: Int?): AppResult<Unit> {
            saved += positionSeconds to durationSeconds
            return AppResult.Success(Unit)
        }
    }

    /** Series "7": episode 1 is the video under test ("11"), episode 2 is "12". */
    private class FakeSeriesRepository(
        val episodes: AppResult<List<Episode>>,
    ) : SeriesDetailRepository {
        override suspend fun getSeries(id: String): AppResult<SeriesDetail> = error("not used by the player")
        override suspend fun getEpisodes(seriesId: String): AppResult<List<Episode>> = episodes
    }

    private val episode1 = Episode(1, video)
    private val episode2 = Episode(2, video.copy(id = "12", title = "next one"))

    private fun link(name: String, resumeSeconds: Int = 0) =
        AppResult.Success(PlaybackSession("https://cdn/$name.m3u8", resumeSeconds))

    private fun viewModel(
        repository: VideoRepository,
        scope: CoroutineScope,
        seriesId: String? = null,
        episodes: AppResult<List<Episode>> = AppResult.Success(emptyList()),
    ): PlayerViewModel {
        val getPlayback = GetPlaybackUseCase(repository)
        return PlayerViewModel(
            videoId = "11",
            seriesId = seriesId,
            getEpisodes = GetSeriesEpisodesUseCase(FakeSeriesRepository(episodes)),
            openVideo = OpenVideoUseCase(repository, getPlayback),
            getPlayback = getPlayback,
            saveProgress = SaveWatchProgressUseCase(repository, PendingProgressSaves()),
            backgroundScope = scope,
        )
    }

    private fun TestScope.openedPlayer(repository: FakeVideoRepository): PlayerViewModel =
        // `this`, not backgroundScope: advanceUntilIdle() doesn't wait for background work.
        viewModel(repository, this).also { advanceUntilIdle() }

    /** Opened from series "7", whose episodes are [episodes]. */
    private fun TestScope.openedEpisode(
        episodes: AppResult<List<Episode>> = AppResult.Success(listOf(episode1, episode2)),
    ): PlayerViewModel {
        val repository = FakeVideoRepository(playbacks = mutableListOf(link("a")), video = video)
        return viewModel(repository, this, seriesId = "7", episodes = episodes).also { advanceUntilIdle() }
    }

    @Test
    fun endOfAnEpisodeCountsDownThenPlaysTheNextOne() = runTest {
        val vm = openedEpisode()

        vm.effects.test {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            runCurrent()
            assertEquals(UpNext(episode2, secondsLeft = 5), vm.state.value.upNext)

            advanceTimeBy(3_000)
            runCurrent()
            assertEquals(2, vm.state.value.upNext?.secondsLeft)
            expectNoEvents()

            advanceTimeBy(2_000)
            runCurrent()
            assertEquals(PlayerEffect.PlayEpisode("12"), awaitItem())
        }
    }

    @Test
    fun playOnTheCardSkipsTheCountdownAndOpensTheNextEpisodeOnce() = runTest {
        val vm = openedEpisode()

        vm.effects.test {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            runCurrent()
            vm.onEvent(PlayerEvent.UpNextPlayClicked)
            vm.onEvent(PlayerEvent.UpNextPlayClicked) // double tap
            assertEquals(PlayerEffect.PlayEpisode("12"), awaitItem())

            advanceTimeBy(10_000) // the countdown was stopped, so it doesn't open it again
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun cancelStaysOnThisEpisode() = runTest {
        val vm = openedEpisode()

        vm.effects.test {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            runCurrent()
            vm.onEvent(PlayerEvent.UpNextCancelled)
            advanceTimeBy(10_000)
            runCurrent()

            assertNull(vm.state.value.upNext)
            expectNoEvents()
        }
    }

    @Test
    fun replayingCancelsTheCountdown() = runTest {
        val vm = openedEpisode()

        vm.effects.test {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            runCurrent()
            vm.onEvent(PlayerEvent.PositionChanged(1_000, durationMs = 180_000)) // the user tapped Play again
            advanceTimeBy(10_000)
            runCurrent()

            assertNull(vm.state.value.upNext)
            expectNoEvents()
        }
    }

    @Test
    fun goingToTheBackgroundStopsTheCountdownUntilPlayIsTapped() = runTest {
        val vm = openedEpisode()

        vm.effects.test {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            advanceTimeBy(1_000)
            runCurrent()
            vm.onEvent(PlayerEvent.ScreenStopped)
            advanceTimeBy(10_000)
            runCurrent()

            assertEquals(UpNext(episode2, secondsLeft = null), vm.state.value.upNext)
            expectNoEvents()

            vm.onEvent(PlayerEvent.UpNextPlayClicked)
            assertEquals(PlayerEffect.PlayEpisode("12"), awaitItem())
        }
    }

    @Test
    fun noUpNextAfterTheLastEpisodeOrOutsideASeries() = runTest {
        val lastEpisode = openedEpisode(episodes = AppResult.Success(listOf(Episode(1, video.copy(id = "10")), episode1)))
        val single = openedPlayer(FakeVideoRepository(playbacks = mutableListOf(link("a")), video = video))
        val listFailed = openedEpisode(episodes = AppResult.Failure(AppError.Network))

        for (vm in listOf(lastEpisode, single, listFailed)) {
            vm.onEvent(PlayerEvent.Ended(durationMs = 180_000))
            advanceTimeBy(10_000)
            runCurrent()
            assertNull(vm.state.value.upNext)
        }
        assertFalse(listFailed.state.value.isLoading) // the video itself still opened
        assertNull(listFailed.state.value.error)
    }

    @Test
    fun opensWhereTheUserStopped() = runTest {
        val vm = openedPlayer(FakeVideoRepository(playbacks = mutableListOf(link("a", resumeSeconds = 42)), video = video))

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.isLocked)
        assertEquals(video, state.video)
        assertEquals(StreamSource("https://cdn/a.m3u8", startPositionMs = 42_000), state.stream)
    }

    @Test
    fun finishedVideoStartsAgainFromTheBeginning() = runTest {
        val vm = openedPlayer(FakeVideoRepository(playbacks = mutableListOf(link("a", resumeSeconds = 178)), video = video))

        assertEquals(0, vm.state.value.stream?.startPositionMs)
    }

    @Test
    fun lockedVideoOffersPremiumAndFetchesNoLink() = runTest {
        val repository = FakeVideoRepository(canPlay = false, video = video)
        val vm = openedPlayer(repository)

        assertTrue(vm.state.value.isLocked)
        assertNull(vm.state.value.stream)
        assertEquals(0, repository.playbackCalls)

        vm.effects.test {
            vm.onEvent(PlayerEvent.GetPremiumClicked)
            assertEquals(PlayerEffect.OpenPremium, awaitItem())
        }
    }

    @Test
    fun loadErrorThenRetry() = runTest {
        val repository = FakeVideoRepository(
            playbacks = mutableListOf(AppResult.Failure(AppError.Network), link("a")),
            video = video,
        )
        val vm = openedPlayer(repository)
        assertEquals(AppError.Network, vm.state.value.error)

        vm.onEvent(PlayerEvent.RetryClicked)
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertEquals("https://cdn/a.m3u8", vm.state.value.stream?.url)
    }

    @Test
    fun savesEvery15SecondsWhilePlayingAndOnPause() = runTest {
        val repository = FakeVideoRepository(playbacks = mutableListOf(link("a")), video = video)
        val vm = openedPlayer(repository)

        for (second in 0..30) vm.onEvent(PlayerEvent.PositionChanged(second * 1000L, durationMs = 180_000))
        vm.onEvent(PlayerEvent.Paused(31_500, durationMs = 180_000))
        vm.onEvent(PlayerEvent.Paused(31_900, durationMs = 180_000)) // same second: not saved again
        advanceUntilIdle()

        assertEquals(listOf<Pair<Int, Int?>>(14 to 180, 29 to 180, 31 to 180), repository.saved)
    }

    @Test
    fun endSavesTheFullLength() = runTest {
        val repository = FakeVideoRepository(playbacks = mutableListOf(link("a")), video = video)
        val vm = openedPlayer(repository)

        vm.onEvent(PlayerEvent.Ended(durationMs = 179_400))
        advanceUntilIdle()

        assertEquals(listOf<Pair<Int, Int?>>(180 to 180), repository.saved)
    }

    @Test
    fun usesTheApiLengthWhileThePlayerDoesNotKnowIt() = runTest {
        val repository = FakeVideoRepository(playbacks = mutableListOf(link("a")), video = video)
        val vm = openedPlayer(repository)

        vm.onEvent(PlayerEvent.Paused(5_000, durationMs = null))
        advanceUntilIdle()

        assertEquals(listOf<Pair<Int, Int?>>(5 to 180), repository.saved)
    }

    @Test
    fun streamErrorGetsAFreshLinkOnceThenShowsAnError() = runTest {
        val repository = FakeVideoRepository(
            playbacks = mutableListOf(link("a"), link("b"), link("c")),
            video = video,
        )
        val vm = openedPlayer(repository)

        // e.g. the signed link expired while the app was in the background
        vm.onEvent(PlayerEvent.StreamError(positionMs = 42_000))
        advanceUntilIdle()
        assertEquals(StreamSource("https://cdn/b.m3u8", startPositionMs = 42_000, attempt = 1), vm.state.value.stream)
        assertFalse(vm.state.value.streamFailed)

        // The fresh link fails too: stop retrying on our own and let the user decide.
        vm.onEvent(PlayerEvent.StreamError(positionMs = 42_000))
        advanceUntilIdle()
        assertTrue(vm.state.value.streamFailed)
        assertEquals(2, repository.playbackCalls)

        vm.onEvent(PlayerEvent.RetryClicked)
        advanceUntilIdle()
        assertFalse(vm.state.value.streamFailed)
        assertEquals(StreamSource("https://cdn/c.m3u8", startPositionMs = 42_000, attempt = 2), vm.state.value.stream)
    }

    @Test
    fun playingAgainAllowsALaterRefresh() = runTest {
        val repository = FakeVideoRepository(
            playbacks = mutableListOf(link("a"), link("b"), link("c")),
            video = video,
        )
        val vm = openedPlayer(repository)

        vm.onEvent(PlayerEvent.StreamError(positionMs = 10_000))
        advanceUntilIdle()
        vm.onEvent(PlayerEvent.PositionChanged(11_000, durationMs = 180_000)) // the new link works
        vm.onEvent(PlayerEvent.StreamError(positionMs = 90_000)) // much later it expires again
        advanceUntilIdle()

        assertFalse(vm.state.value.streamFailed)
        assertEquals("https://cdn/c.m3u8", vm.state.value.stream?.url)
    }
}
