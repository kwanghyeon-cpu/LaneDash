package com.khcompany.lanedash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Same cases as the "daily goals" tests in web/test/highway.test.mjs. */
class DailyGoalsTest {
    private val day = 20_437L // 2025-12-15
    private fun run(score: Int = 0, seconds: Int = 0, nearMisses: Int = 0, fuel: Int = 0, plays: Int = 1) =
        RunStats(score, seconds, nearMisses, fuel, plays)

    @Test
    fun goalsTakeTurnsByDay() {
        assertEquals(DailyGoal(GoalKind.SCORE, 600), DailyGoals.goalFor(0))
        assertEquals(DailyGoal(GoalKind.PLAYS, 3), DailyGoals.goalFor(4))
        assertEquals(DailyGoals.goalFor(day), DailyGoals.goalFor(day + DailyGoals.GOALS.size))
        assertEquals(DailyGoals.goalFor(-1), DailyGoals.goalFor(4))
    }

    @Test
    fun bestRunCountsAndCompletesOnce() {
        val scoreDay = 0L // SCORE 600
        var (state, justDone) = DailyGoals.record(DailyState(), scoreDay, run(score = 400))
        assertFalse(justDone)
        assertEquals(400, DailyGoals.view(state, scoreDay).progress)
        DailyGoals.record(state, scoreDay, run(score = 200)).let { (s, done) -> state = s; justDone = done }
        assertEquals(400, state.best)
        DailyGoals.record(state, scoreDay, run(score = 650)).let { (s, done) -> state = s; justDone = done }
        assertTrue(justDone)
        assertTrue(DailyGoals.view(state, scoreDay).done)
        DailyGoals.record(state, scoreDay, run(score = 900)).let { (s, done) -> state = s; justDone = done }
        assertFalse(justDone)
    }

    @Test
    fun playsGoalUsesRunsToday() {
        val playsDay = 4L
        val (state, justDone) = DailyGoals.record(DailyState(), playsDay, run(plays = 3))
        assertTrue(justDone)
        assertEquals(3, state.best)
    }

    @Test
    fun progressResetsOnANewDay() {
        val (state, _) = DailyGoals.record(DailyState(), day, run(score = 5000, seconds = 99, nearMisses = 9, fuel = 9, plays = 9))
        val tomorrow = DailyGoals.view(state, day + 1)
        assertEquals(0, tomorrow.progress)
        assertFalse(tomorrow.done)
    }

    @Test
    fun streakCountsDaysInARow() {
        var state = DailyGoals.record(DailyState(), day, run()).first
        assertEquals(1, DailyGoals.view(state, day).streak)
        state = DailyGoals.record(state, day, run()).first
        assertEquals(1, state.streak)
        state = DailyGoals.record(state, day + 1, run()).first
        assertEquals(2, state.streak)
        assertEquals(2, DailyGoals.view(state, day + 2).streak) // still alive until today ends
        assertEquals(0, DailyGoals.view(state, day + 3).streak)
        state = DailyGoals.record(state, day + 3, run()).first
        assertEquals(1, state.streak)
    }
}
