package com.cf.vidya.shared.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ContinueWatchingTest {

    private fun item(position: Int, duration: Int?) =
        ContinueWatching(Video("v1", "Excel Mastery", "", duration, isFree = false, creatorName = null), position)

    @Test
    fun progressIsShareOfTheVideoWatched() {
        assertEquals(0.5f, item(position = 180, duration = 360).progress)
        assertEquals(0.25f, item(position = 30, duration = 120).progress)
    }

    @Test
    fun progressStaysBetweenZeroAndOne() {
        assertEquals(1f, item(position = 500, duration = 360).progress)
        assertEquals(0f, item(position = 30, duration = 0).progress)
        assertEquals(0f, item(position = 30, duration = null).progress) // length not known yet
    }

    @Test
    fun minutesLeftRoundsUp() {
        assertEquals(4, item(position = 120, duration = 360).minutesLeft) // exactly 4 min
        assertEquals(1, item(position = 350, duration = 360).minutesLeft) // 10 s left still reads "1 min"
        assertEquals(0, item(position = 400, duration = 360).minutesLeft)
        assertNull(item(position = 30, duration = null).minutesLeft)
    }
}
