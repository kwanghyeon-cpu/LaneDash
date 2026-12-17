package com.khcompany.lanedash.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors the streak-paint tests in web/test/highway.test.mjs (same pinned matrices). */
class StreakRewardsTest {
    @Test
    fun paintsUnlockWithTheBestStreak_andAStreakDayCanUnlockOne() {
        assertTrue(StreakRewards.isUnlocked(CarPaint.STOCK, 0))
        assertFalse(StreakRewards.isUnlocked(CarPaint.SHIFT, 2))
        assertTrue(StreakRewards.isUnlocked(CarPaint.SHIFT, 3))
        assertEquals(CarPaint.SHIFT, StreakRewards.nextReward(0))
        assertEquals(CarPaint.FLIP, StreakRewards.nextReward(3))
        assertNull(StreakRewards.nextReward(30))
        assertEquals(CarPaint.SHIFT, StreakRewards.justUnlocked(2, 3))
        assertNull(StreakRewards.justUnlocked(3, 4))
        assertNull(StreakRewards.justUnlocked(5, 5))
    }

    @Test
    fun aSavedPaintIsOnlyUsedOnceEarned() {
        assertEquals(CarPaint.FLIP, StreakRewards.usable("flip", 7))
        assertEquals(CarPaint.STOCK, StreakRewards.usable("flip", 6))
        assertEquals(CarPaint.STOCK, StreakRewards.usable("nope", 99))
        assertEquals(CarPaint.STOCK, StreakRewards.usable(null, 99))
    }

    @Test
    fun paintMatrices_matchTheWebBuild() {
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        assertArrayEquals(identity, StreakRewards.colorMatrix(CarPaint.STOCK), 1e-3f)
        val flip = StreakRewards.colorMatrix(CarPaint.FLIP)
        assertArrayEquals(floatArrayOf(-0.574f, 1.43f, 0.144f), flip.sliceArray(0..2), 1e-3f)
        assertArrayEquals(floatArrayOf(0.43f, 0.144f, 0.426f, 1.43f, -0.856f), floatArrayOf(flip[6], flip[7], flip[10], flip[11], flip[12]), 1e-3f)
        val chrome = StreakRewards.colorMatrix(CarPaint.CHROME)
        assertEquals(0.3443f, chrome[0], 1e-3f)
        assertEquals(0.2054f, chrome[12], 1e-3f)
        assertEquals(1f, chrome[18], 0f)
    }

    @Test
    fun theBestStreakOutlivesABrokenStreak() {
        var state = DailyState()
        for (d in 0L until 4L) state = DailyGoals.record(state, 100 + d, RunStats(0, 0, 0, 0, 1)).first
        assertEquals(4, state.bestStreak)
        state = DailyGoals.record(state, 110, RunStats(0, 0, 0, 0, 1)).first
        assertEquals(1, state.streak)
        assertEquals(4, DailyGoals.bestStreak(state))
        // Saved before bestStreak existed: the current streak still counts.
        assertEquals(5, DailyGoals.bestStreak(DailyState(streakDay = 1, streak = 5)))
    }
}
