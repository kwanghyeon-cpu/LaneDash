package com.khcompany.lanedash.game

/**
 * Today's goal and the play streak. Pure rules, no storage or screen: GameSessionViewModel
 * keeps the [DailyState] in preferences. Mirrors web/js/daily.js (same goals on the same day).
 *
 * Days are local calendar days counted from 1970-01-01 (LocalDate.toEpochDay()).
 */
enum class GoalKind { SCORE, SURVIVE, NEAR_MISS, FUEL, PLAYS }

data class DailyGoal(val kind: GoalKind, val target: Int)

/** What one finished run achieved, plus how many runs were finished today including it. */
data class RunStats(val score: Int, val seconds: Int, val nearMisses: Int, val fuel: Int, val playsToday: Int)

/**
 * Saved between launches: best progress toward [day]'s goal, the last day played + streak length, and the
 * longest streak ever ([bestStreak], which unlocks car paints, see StreakRewards).
 */
data class DailyState(val day: Long = -1, val best: Int = 0, val streakDay: Long = -1, val streak: Int = 0, val bestStreak: Int = 0)

/** What the screens show for [goal] today. [streak] counts days in a row with a finished run (0 if broken). */
data class DailyView(val goal: DailyGoal, val progress: Int, val done: Boolean, val streak: Int)

object DailyGoals {
    /** One per day in turn. Reachable for a casual player in a few runs (most runs last 10-30 s). */
    val GOALS = listOf(
        DailyGoal(GoalKind.SCORE, 600),
        DailyGoal(GoalKind.SURVIVE, 30),
        DailyGoal(GoalKind.NEAR_MISS, 3),
        DailyGoal(GoalKind.FUEL, 3),
        DailyGoal(GoalKind.PLAYS, 3),
    )

    fun goalFor(day: Long): DailyGoal = GOALS[Math.floorMod(day, GOALS.size.toLong()).toInt()]

    fun progressOf(goal: DailyGoal, run: RunStats): Int = when (goal.kind) {
        GoalKind.SCORE -> run.score
        GoalKind.SURVIVE -> run.seconds
        GoalKind.NEAR_MISS -> run.nearMisses
        GoalKind.FUEL -> run.fuel
        GoalKind.PLAYS -> run.playsToday
    }

    /** The longest streak so far (states saved before bestStreak existed still count their current streak). */
    fun bestStreak(state: DailyState): Int = maxOf(state.bestStreak, state.streak)

    fun view(state: DailyState, today: Long): DailyView {
        val goal = goalFor(today)
        val progress = if (state.day == today) state.best else 0
        val streak = if (state.streakDay == today || state.streakDay == today - 1) state.streak else 0
        return DailyView(goal, progress, progress >= goal.target, streak)
    }

    /** The state after a finished run today, and whether this run is the one that met today's goal. */
    fun record(state: DailyState, today: Long, run: RunStats): Pair<DailyState, Boolean> {
        val goal = goalFor(today)
        val before = if (state.day == today) state.best else 0
        val best = maxOf(before, progressOf(goal, run))
        val streak = when (state.streakDay) {
            today -> state.streak
            today - 1 -> state.streak + 1
            else -> 1
        }
        val justDone = before < goal.target && best >= goal.target
        val bestStreak = maxOf(bestStreak(state), streak)
        return DailyState(day = today, best = best, streakDay = today, streak = streak, bestStreak = bestStreak) to justDone
    }
}
