package com.khcompany.lanedash.review

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPolicyTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000L * day

    @Test
    fun asksOnANewBestAfterEnoughGames() {
        assertTrue(ReviewPolicy.shouldAsk(ReviewPolicy.MIN_GAMES, newBest = true, lastAskedMs = 0L, nowMs = now))
    }

    @Test
    fun neverWithoutANewBestOrTooEarly() {
        assertFalse(ReviewPolicy.shouldAsk(50, newBest = false, lastAskedMs = 0L, nowMs = now))
        assertFalse(ReviewPolicy.shouldAsk(ReviewPolicy.MIN_GAMES - 1, newBest = true, lastAskedMs = 0L, nowMs = now))
    }

    @Test
    fun waitsBetweenAsks() {
        assertFalse(ReviewPolicy.shouldAsk(50, true, lastAskedMs = now - 10 * day, nowMs = now))
        assertTrue(ReviewPolicy.shouldAsk(50, true, lastAskedMs = now - ReviewPolicy.MIN_DAYS_BETWEEN * day, nowMs = now))
    }
}
