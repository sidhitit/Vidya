package com.cf.vidya.shared.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class PlayTargetTest {

    /** Episodes 1..n, 100 s each, none watched. */
    private fun series(n: Int) = (1..n).map { Episode(it, Video("$it", "Ep $it", "", 100, isFree = false, creatorName = null)) }

    /** Episode [number] watched up to [position] s, last at minute [minute] of the day. */
    private fun List<Episode>.watched(number: Int, position: Int, minute: Int, completed: Boolean = false) = map {
        if (it.number != number) it
        else it.copy(progress = WatchProgress(position, completed, Instant.parse("2026-12-02T13:${minute.toString().padStart(2, '0')}:00Z")))
    }

    private fun List<Episode>.finished(number: Int, minute: Int) = watched(number, 100, minute, completed = true)

    @Test
    fun nothingWatchedPlaysEpisodeOne() {
        assertEquals(PlayTarget(series(3)[0], PlayAction.Play), series(3).playTarget())
    }

    @Test
    fun noEpisodesNoButton() {
        assertNull(emptyList<Episode>().playTarget())
    }

    @Test
    fun resumesTheMostRecentlyWatchedEvenIfAnEarlierOneIsUnfinished() {
        // Ep 2 half watched at 13:00, then Ep 5 started at 13:05: continue Ep 5, not Ep 2.
        val episodes = series(6).watched(2, 50, minute = 0).watched(5, 10, minute = 5)
        assertEquals(PlayTarget(episodes[4], PlayAction.Resume), episodes.playTarget())
    }

    @Test
    fun finishedTheLastWatchedMovesToTheNextOne() {
        val episodes = series(3).finished(1, minute = 0)
        assertEquals(PlayTarget(episodes[1], PlayAction.Play), episodes.playTarget())
    }

    @Test
    fun skipsEpisodesAlreadyFinishedAfterIt() {
        // Ep 3 was finished earlier; having just finished Ep 2, the next unfinished is Ep 4.
        val episodes = series(4).finished(3, minute = 0).finished(2, minute = 5)
        assertEquals(PlayTarget(episodes[3], PlayAction.Play), episodes.playTarget())
    }

    @Test
    fun nextOnePartlyWatchedIsAResume() {
        val episodes = series(3).watched(2, 30, minute = 0).finished(1, minute = 5)
        assertEquals(PlayTarget(episodes[1], PlayAction.Resume), episodes.playTarget())
    }

    @Test
    fun finishedTheFinalEpisodeGoesBackToTheFirstUnfinished() {
        val episodes = series(3).finished(1, minute = 0).watched(2, 40, minute = 1).finished(3, minute = 5)
        assertEquals(PlayTarget(episodes[1], PlayAction.Resume), episodes.playTarget())
    }

    @Test
    fun everythingFinishedWatchesAgainFromEpisodeOne() {
        val episodes = series(2).finished(1, minute = 0).finished(2, minute = 5)
        assertEquals(PlayTarget(episodes[0], PlayAction.WatchAgain), episodes.playTarget())
    }
}
